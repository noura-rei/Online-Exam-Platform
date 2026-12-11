package grading_service.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class GradingConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}