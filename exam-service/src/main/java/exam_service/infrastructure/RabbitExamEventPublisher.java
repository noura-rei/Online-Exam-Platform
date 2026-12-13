package exam_service.infrastructure;

import exam_service.application.ExamEventPublisher;
import exam_service.domain.ExamSubmittedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitExamEventPublisher implements ExamEventPublisher {

    private final RabbitTemplate rabbit;

    public RabbitExamEventPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public void publish(ExamSubmittedEvent event) {
        rabbit.convertAndSend(MessagingConfig.EXAM_SUBMITTED_QUEUE, event);
    }
}