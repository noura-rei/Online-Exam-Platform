package exam_service.infrastructure;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessagingConfig {

    public static final String EXAM_SUBMITTED_QUEUE = "exam-submitted";

    @Bean
    public Queue examSubmittedQueue() {
        return new Queue(EXAM_SUBMITTED_QUEUE, true);
    }

    @Bean
    public MessageConverter jacksonJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}