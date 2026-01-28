package com.pingchecker.service;

import com.pingchecker.domain.PingResult;
import com.pingchecker.domain.PingTarget;
import com.pingchecker.repository.PingResultRepository;
import com.pingchecker.repository.PingTargetRepository;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.timeout.ReadTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class PingService {

    private static final Logger log = LoggerFactory.getLogger(PingService.class);

    // 호스트명 유효성 검증 패턴 (Command Injection 방지)
    private static final String HOSTNAME_PATTERN = "^[a-zA-Z0-9][a-zA-Z0-9.-]*$";

    private final PingTargetRepository targetRepository;
    private final PingResultRepository resultRepository;
    private final EventLoopGroup eventLoopGroup;
    
    // JDK 21 Virtual Threads 기반 Executor (경량 스레드로 병렬 처리)
    private final ExecutorService virtualThreadExecutor;

    @Value("${ping.timeout:5000}")
    private int timeout;

    @Value("${ping.parallel.max-concurrent:100}")
    private int maxConcurrent;

    public PingService(PingTargetRepository targetRepository, PingResultRepository resultRepository) {
        this.targetRepository = targetRepository;
        this.resultRepository = resultRepository;
        this.eventLoopGroup = new NioEventLoopGroup(2);
        this.virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    @PreDestroy
    public void shutdown() {
        eventLoopGroup.shutdownGracefully();
        virtualThreadExecutor.shutdown();
        try {
            if (!virtualThreadExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                virtualThreadExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            virtualThreadExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 모든 활성화된 타겟에 대해 병렬 Ping 수행 (Non-blocking)
     */
    @Transactional
    public void pingAllTargets() {
        List<PingTarget> targets = targetRepository.findByEnabledTrue();
        
        if (targets.isEmpty()) {
            log.debug("No enabled targets to ping");
            return;
        }

        long startTime = System.currentTimeMillis();
        
        // 모든 타겟에 대해 병렬 Ping 실행 (Virtual Threads 사용)
        List<CompletableFuture<PingResult>> futures = targets.stream()
                .limit(maxConcurrent)
                .map(target -> CompletableFuture.supplyAsync(
                        () -> ping(target), virtualThreadExecutor))
                .toList();

        // 모든 결과 수집 (각 Future는 Virtual Thread에서 실행되므로 blocking 아님)
        List<PingResult> results = futures.stream()
                .map(future -> {
                    try {
                        return future.get(timeout + 2000, TimeUnit.MILLISECONDS);
                    } catch (Exception e) {
                        log.error("Failed to get ping result: {}", e.getMessage());
                        return null;
                    }
                })
                .filter(result -> result != null)
                .toList();

        // 일괄 저장
        resultRepository.saveAll(results);
        
        long elapsed = System.currentTimeMillis() - startTime;
        log.info("Completed parallel ping check for {} targets in {} ms", results.size(), elapsed);
    }

    /**
     * 단일 타겟에 대해 Ping 수행
     */
    public PingResult ping(PingTarget target) {
        PingResult result = new PingResult();
        result.setTarget(target);
        result.setCheckedAt(LocalDateTime.now());

        long startTime = System.currentTimeMillis();

        try {
            boolean success;
            if (target.getType() == PingTarget.PingType.ICMP) {
                success = pingIcmp(target.getHost());
            } else {
                success = pingTcp(target.getHost(), target.getPort());
            }

            long responseTime = System.currentTimeMillis() - startTime;
            result.setSuccess(success);
            result.setResponseTime(responseTime);

            if (!success) {
                result.setErrorMessage("Connection failed");
            }
        } catch (Exception e) {
            result.setSuccess(false);
            result.setResponseTime(System.currentTimeMillis() - startTime);
            result.setErrorMessage(e.getMessage());
            log.error("Ping error for {}: {}", target.getHost(), e.getMessage());
        }

        return result;
    }

    /**
     * ICMP Ping - 외부 프로세스 호출 (권한 문제 해결, 타임아웃 보장)
     */
    private boolean pingIcmp(String host) {
        // 입력 검증 (Command Injection 방지)
        if (!isValidHostname(host)) {
            log.warn("Invalid hostname rejected: {}", host);
            return false;
        }

        try {
            String os = System.getProperty("os.name").toLowerCase();
            ProcessBuilder pb;

            if (os.contains("win")) {
                // Windows: ping -n 1 -w <timeout_ms> <host>
                pb = new ProcessBuilder("ping", "-n", "1", "-w", 
                        String.valueOf(timeout), host);
            } else {
                // Linux/Mac: ping -c 1 -W <timeout_sec> <host>
                pb = new ProcessBuilder("ping", "-c", "1", "-W", 
                        String.valueOf(Math.max(1, timeout / 1000)), host);
            }

            pb.redirectErrorStream(true);
            Process process = pb.start();

            // 타임아웃 강제 적용 (프로세스 hang 방지)
            boolean completed = process.waitFor(timeout + 1000, TimeUnit.MILLISECONDS);
            if (!completed) {
                process.destroyForcibly();
                log.debug("ICMP ping timeout for {}", host);
                return false;
            }

            return process.exitValue() == 0;
        } catch (Exception e) {
            log.debug("ICMP ping failed for {}: {}", host, e.getMessage());
            return false;
        }
    }

    /**
     * 호스트명 유효성 검증 (보안)
     */
    private boolean isValidHostname(String host) {
        if (host == null || host.isEmpty() || host.length() > 253) {
            return false;
        }
        return host.matches(HOSTNAME_PATTERN);
    }

    /**
     * Netty 기반 TCP 연결 체크 (비동기)
     */
    private boolean pingTcp(String host, int port) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();

        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(eventLoopGroup)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, timeout)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline().addLast(new ReadTimeoutHandler(timeout, TimeUnit.MILLISECONDS));
                        ch.pipeline().addLast(new SimpleChannelInboundHandler<Object>() {
                            @Override
                            public void channelActive(ChannelHandlerContext ctx) {
                                future.complete(true);
                                ctx.close();
                            }

                            @Override
                            protected void channelRead0(ChannelHandlerContext ctx, Object msg) {
                                // Not expecting any data
                            }

                            @Override
                            public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
                                future.complete(false);
                                ctx.close();
                            }
                        });
                    }
                });

        try {
            ChannelFuture channelFuture = bootstrap.connect(host, port);
            channelFuture.addListener((ChannelFutureListener) f -> {
                if (!f.isSuccess()) {
                    future.complete(false);
                }
            });

            return future.get(timeout + 1000, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            log.debug("TCP ping failed for {}:{} - {}", host, port, e.getMessage());
            return false;
        }
    }

    /**
     * 수동 Ping 실행 및 저장
     */
    @Transactional
    public PingResult pingAndSave(Long targetId) {
        Optional<PingTarget> targetOpt = targetRepository.findById(targetId);
        if (targetOpt.isEmpty()) {
            throw new IllegalArgumentException("Target not found: " + targetId);
        }

        PingResult result = ping(targetOpt.get());
        return resultRepository.save(result);
    }

    /**
     * 타겟의 최근 Ping 결과 조회
     */
    public Optional<PingResult> getLatestResult(Long targetId) {
        return resultRepository.findLatestByTargetId(targetId);
    }
}
