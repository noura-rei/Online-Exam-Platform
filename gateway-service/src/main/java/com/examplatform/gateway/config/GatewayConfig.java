package com.examplatform.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class GatewayConfig {
    @Bean
    Clock gatewayClock() {
        return Clock.systemUTC();
    }
}
