// ExamSubmittedListener.java
package grading_service.infrastructure;

import grading_service.application.GradingService;
import grading_service.application.ResultRepository;
import grading_service.domain.GradingResult;
import grading_service.domain.SubmittedExam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ExamSubmittedListener {
    private static final Logger log = LoggerFactory.getLogger(ExamSubmittedListener.class);

    private final GradingService grading;
    private final ResultRepository results;

    public ExamSubmittedListener(GradingService grading, ResultRepository results) {
        this.grading = grading;
        this.results = results;
    }

    @RabbitListener(queues = MessagingConfig.EXAM_SUBMITTED_QUEUE)
    public void onMessage(SubmittedExam exam) {
        GradingResult result = grading.grade(exam);
        results.save(result);
        log.info("Graded session {}: {}/{}", exam.sessionId(), result.totalScore(), result.maxScore());
    }
}