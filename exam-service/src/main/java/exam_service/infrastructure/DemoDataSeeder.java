package exam_service.infrastructure;

import exam_service.application.ExamRepository;
import exam_service.application.ExamService;
import exam_service.domain.Exam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Seeds a default published demo exam only when no exams exist yet. */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private final ExamService exams;
    private final ExamRepository examRepository;
    private final boolean enabled;

    public DemoDataSeeder(
            ExamService exams,
            ExamRepository examRepository,
            @Value("${demo.seed:true}") boolean enabled) {
        this.exams = exams;
        this.examRepository = examRepository;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled || examRepository.existsAny()) {
            return;
        }
        Instant now = Instant.now();
        Exam exam = Exam.builder()
                .title("Demo exam")
                .startTime(now.minus(Duration.ofDays(1)))
                .endTime(now.plus(Duration.ofDays(365)))
                .durationMinutes(30)
                .questionIds(List.of(1L, 2L))
                .build();
        Exam saved = exams.create(exam);
        exams.publish(saved.getId());
    }
}