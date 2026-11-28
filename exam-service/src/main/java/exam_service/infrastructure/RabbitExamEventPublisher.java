package exam_service;

import exam_service.application.ExamEventPublisher;
import exam_service.domain.ExamSubmittedEvent;

public class RabbitExamEventPublisher implements ExamEventPublisher {
    @Override
    public void publish(ExamSubmittedEvent e){
         // PUBLISH THE EVENT USING RABBITMQ
    }
}
