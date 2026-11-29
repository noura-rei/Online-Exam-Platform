package exam_service.application;

import exam_service.domain.ExamSubmittedEvent;

public interface ExamEventPublisher {
    public void publish(ExamSubmittedEvent event) ;
}
