package exam_service.infrastructure;
import exam_service.domain.ExamSubmittedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
public class RabbitExamEventPublisherTest {
    @Test
    void sendsTheEventToTheExamSubmittedQueue(){
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        RabbitExamEventPublisher publisher = new RabbitExamEventPublisher(rabbit);
        ExamSubmittedEvent event = new ExamSubmittedEvent(10L,1L,7L,Map.of(1L,"B"));

        publisher.publish(event);
        verify(rabbit).convertAndSend("exam-submitted",event);
    }
}
