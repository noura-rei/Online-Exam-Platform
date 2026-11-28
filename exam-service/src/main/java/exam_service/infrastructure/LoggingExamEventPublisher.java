package exam_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingExamEventPublisher implements ExamEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(LoggingExamEventPublisher.class);

    public void publish(ExamSubmittedEvent event) {
        log.info("Exam submitted: session={}, answers={}", event.sessionId(), event.answers());
    }
}