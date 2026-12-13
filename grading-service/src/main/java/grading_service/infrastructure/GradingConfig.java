package grading_service.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
public class GradingConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public RestClient examServiceRestClient(
            @Value("${services.exam-service.url:http://exam-service:8082}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).build();
    }

    @Bean
    public RestClient questionServiceRestClient(
            @Value("${services.question-service.url:http://question-service:8083}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).build();
    }
}