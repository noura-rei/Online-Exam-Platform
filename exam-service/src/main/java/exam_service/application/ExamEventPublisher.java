package exam_service;

public interface ExamEventPublisher {
    public void publish(ExamSubmittedEvent event) ;
}
