package exam_service.domain;

import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExamSessionFactoryTest {

    private Exam publishedExam(String start, String end, int minutes) {
        Exam exam = Exam.builder().title("Algo")
                .startTime(Instant.parse(start)).endTime(Instant.parse(end))
                .durationMinutes(minutes).questionIds(List.of(1L, 2L)).build();
        exam.assignId(1L);
        exam.publish();
        return exam;
    }

    private ExamSessionFactory factoryAt(String now) {
        return new ExamSessionFactory(Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    @Test
    void deadlineIsStartPlusDuration() {
        Exam exam = publishedExam("2026-12-01T09:00:00Z", "2026-12-01T18:00:00Z", 60);
        ExamSession session = factoryAt("2026-12-01T10:00:00Z").create(exam, 7L);
        assertEquals(Instant.parse("2026-12-01T11:00:00Z"), session.getDeadline());
    }

    @Test
    void deadlineIsCappedByExamEndTime() {
        Exam exam = publishedExam("2026-12-01T09:00:00Z", "2026-12-01T10:30:00Z", 60);
        ExamSession session = factoryAt("2026-12-01T10:00:00Z").create(exam, 7L);
        assertEquals(Instant.parse("2026-12-01T10:30:00Z"), session.getDeadline());
    }

    @Test
    void refusesWhenExamIsNotPublished() {
        Exam draft = Exam.builder().title("Algo")
                .startTime(Instant.parse("2026-12-01T09:00:00Z"))
                .endTime(Instant.parse("2026-12-01T18:00:00Z"))
                .durationMinutes(60).questionIds(List.of(1L)).build();
        draft.assignId(1L);
        assertThrows(ExamNotOpenException.class, () -> factoryAt("2026-12-01T10:00:00Z").create(draft, 7L));
    }

    @Test
    void refusesOutsideTheTimeWindow() {
        Exam exam = publishedExam("2026-12-01T09:00:00Z", "2026-12-01T18:00:00Z", 60);
        assertThrows(ExamNotOpenException.class, () -> factoryAt("2026-12-02T10:00:00Z").create(exam, 7L));
    }
}
