package exam_service.infrastructure;

import exam_service.application.ExamService;
import exam_service.domain.Exam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Demo data: repositories are in memory, so exam #1 is recreated at every start. */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private final ExamService exams;
    private final boolean enabled;

    public DemoDataSeeder(ExamService exams, @Value("${demo.seed:true}") boolean enabled) {
        this.exams = exams;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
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
