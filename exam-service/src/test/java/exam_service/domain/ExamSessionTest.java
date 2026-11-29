package exam_service.domain;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class ExamSessionTest {

    private final Instant deadline = Instant.parse("2026-12-01T10:00:00Z");

    private Clock clockAt(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    @Test
    void savesAnswerBeforeDeadline() {
        ExamSession session = new ExamSession(deadline, clockAt("2026-12-01T09:59:00Z"));

        session.saveAnswer(1L, "B");

        assertEquals("B", session.getAnswers().get(1L));
    }

    @Test
    void rejectsAnswerAfterDeadline() {
        ExamSession session = new ExamSession(deadline, clockAt("2026-12-01T10:00:01Z"));

        assertThrows(DeadlinePassedException.class, () -> session.saveAnswer(1L, "B"));
        assertTrue(session.getAnswers().isEmpty());
    }

    @Test
    void newAnswerReplacesPreviousOneForSameQuestion() {
        ExamSession session = new ExamSession(deadline, clockAt("2026-12-01T09:30:00Z"));

        session.saveAnswer(1L, "A");
        session.saveAnswer(1L, "C");

        assertEquals("C", session.getAnswers().get(1L));
        assertEquals(1, session.getAnswers().size());
    }

    // À écrire toi-même, test d'abord :
    // 1. acceptsAnswerExactlyAtDeadline  (horloge à 10:00:00Z)
    // 2. rejectsEmptyAnswer              (saveAnswer(1L, "") lève IllegalArgumentException)
}