package exam_service.infrastructure;

import exam_service.domain.ExamSessionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Clock;

@Configuration
@EnableScheduling
public class AppConfig {
    @Bean
    public Clock clock() { return Clock.systemUTC(); }       // l'horloge du serveur décide

    @Bean
    public ExamSessionFactory examSessionFactory(Clock clock) { return new ExamSessionFactory(clock); }
}
