package com.pingchecker.service;

import com.pingchecker.domain.PingResult;
import com.pingchecker.domain.PingTarget;
import com.pingchecker.repository.PingResultRepository;
import com.pingchecker.repository.PingTargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class PingServiceTest {

    @Autowired
    private PingService pingService;

    @Autowired
    private PingTargetRepository targetRepository;

    @Autowired
    private PingResultRepository resultRepository;

    private PingTarget testTarget;

    @BeforeEach
    void setUp() {
        testTarget = new PingTarget();
        testTarget.setName("Google DNS");
        testTarget.setHost("8.8.8.8");
        testTarget.setPort(53);
        testTarget.setType(PingTarget.PingType.TCP);
        testTarget.setEnabled(true);
        testTarget = targetRepository.save(testTarget);
    }

    @Test
    @DisplayName("TCP Ping should return a result")
    void testTcpPing() {
        PingResult result = pingService.ping(testTarget);

        assertThat(result).isNotNull();
        assertThat(result.getTarget()).isEqualTo(testTarget);
        assertThat(result.getResponseTime()).isNotNull();
        assertThat(result.getCheckedAt()).isNotNull();
    }

    @Test
    @DisplayName("Ping and save should persist the result")
    void testPingAndSave() {
        PingResult result = pingService.pingAndSave(testTarget.getId());

        assertThat(result.getId()).isNotNull();
        assertThat(resultRepository.findById(result.getId())).isPresent();
    }

    @Test
    @DisplayName("Ping unreachable host should fail")
    void testPingUnreachableHost() {
        PingTarget unreachable = new PingTarget();
        unreachable.setName("Unreachable");
        unreachable.setHost("192.168.255.255");
        unreachable.setPort(12345);
        unreachable.setType(PingTarget.PingType.TCP);
        unreachable.setEnabled(true);
        unreachable = targetRepository.save(unreachable);

        PingResult result = pingService.ping(unreachable);

        assertThat(result.getSuccess()).isFalse();
    }
}
