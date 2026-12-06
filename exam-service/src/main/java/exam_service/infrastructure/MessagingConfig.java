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
        return new Queue(EXAM_SUBMITTED_QUEUE, true);      // durable : survit à un redémarrage de RabbitMQ
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();          // envoie les objets en JSON
    }
}