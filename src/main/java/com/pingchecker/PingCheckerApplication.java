package com.pingchecker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PingCheckerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PingCheckerApplication.class, args);
    }
}
