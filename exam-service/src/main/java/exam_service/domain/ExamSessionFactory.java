package exam_service.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

public class ExamSessionFactory {
    private final Clock clock;

    public ExamSessionFactory(Clock clock) { this.clock = clock; }

    public ExamSession create(Exam exam, long studentId) {
        Instant now = clock.instant();
        if (!exam.isOpenAt(now)) {
            throw new ExamNotOpenException("Exam " + exam.getId() + " is not open");
        }
        Instant byDuration = now.plus(Duration.ofMinutes(exam.getDurationMinutes()));
        Instant deadline = byDuration.isBefore(exam.getEndTime()) ? byDuration : exam.getEndTime();
        return new ExamSession(exam.getId(), studentId, deadline, clock);
    }
}
