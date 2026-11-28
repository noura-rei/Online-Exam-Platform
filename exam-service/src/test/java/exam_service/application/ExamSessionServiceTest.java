package exam_service.application;

import exam_service.domain.Exam;
import exam_service.domain.ExamSession;
import exam_service.domain.ExamSessionFactory;
import exam_service.domain.ExamSubmittedEvent;
import exam_service.domain.ExamNotFoundException;
import exam_service.infrastructure.InMemoryExamRepository;
import exam_service.infrastructure.InMemoryExamSessionRepository;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ExamSessionServiceTest {
    private final List<ExamSubmittedEvent> published = new ArrayList<>();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private final InMemoryExamRepository exams = new InMemoryExamRepository();
    private final InMemoryExamSessionRepository sessions = new InMemoryExamSessionRepository();
    private final ExamSessionService service =
            new ExamSessionService(exams, sessions, new ExamSessionFactory(clock), published::add);

    private Long savedPublishedExam() {
        Exam exam = Exam.builder().title("Algo")
                .startTime(Instant.parse("2026-12-01T09:00:00Z"))
                .endTime(Instant.parse("2026-12-01T18:00:00Z"))
                .durationMinutes(60).questionIds(List.of(1L, 2L)).build();
        exam.publish();
        return exams.save(exam).getId();
    }

    @Test
    void startingTwiceReturnsTheSameSession() {
        Long examId = savedPublishedExam();
        ExamSession first = service.start(examId, 7L);
        ExamSession second = service.start(examId, 7L);
        assertSame(first, second);
    }

    @Test
    void submitPublishesExactlyOneEvent() {
        Long examId = savedPublishedExam();
        Long sessionId = service.start(examId, 7L).getId();
        service.saveAnswer(sessionId, 1L, "B");

        service.submit(sessionId);
        service.submit(sessionId);          // deuxième appel : rien ne doit partir

        assertEquals(1, published.size());
        assertEquals(Map.of(1L, "B"), published.get(0).answers());
    }

    @Test
    void unknownExamIsRejected() {
        assertThrows(ExamNotFoundException.class, () -> service.start(999L, 7L));
    }
}