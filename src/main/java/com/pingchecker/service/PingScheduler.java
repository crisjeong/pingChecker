package com.pingchecker.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PingScheduler {

    private static final Logger log = LoggerFactory.getLogger(PingScheduler.class);

    private final PingService pingService;

    @Value("${ping.schedule.enabled:true}")
    private boolean enabled;

    public PingScheduler(PingService pingService) {
        this.pingService = pingService;
    }

    @Scheduled(fixedRateString = "${ping.schedule.fixed-rate:60000}")
    public void scheduledPing() {
        if (!enabled) {
            return;
        }

        log.info("Starting scheduled ping check...");
        try {
            pingService.pingAllTargets();
            log.info("Scheduled ping check completed");
        } catch (Exception e) {
            log.error("Scheduled ping check failed: {}", e.getMessage());
        }
    }
}
