package com.hcl.j11.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Business dates ("today", "upcoming") are evaluated in Indian Standard Time. */
@Configuration
public class TimeConfig {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Bean
    public Clock clock() {
        return Clock.system(IST);
    }
}
