package exam_service.domain;

import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.*;

class SessionStateTest {
    private final Instant deadline = Instant.parse("2026-12-01T10:00:00Z");

    private ExamSession sessionAt(String now) {
        return new ExamSession(deadline, Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    @Test
    void submitStopsFurtherAnswers() {
        ExamSession session = sessionAt("2026-12-01T09:00:00Z");
        session.saveAnswer(1L, "A");

        assertTrue(session.submit());

        assertThrows(SessionClosedException.class, () -> session.saveAnswer(1L, "B"));
        assertEquals("A", session.getAnswers().get(1L));
        assertEquals(SessionStatus.SUBMITTED, session.getStatus());
    }

    @Test
    void submitIsIdempotent() {
        ExamSession session = sessionAt("2026-12-01T09:00:00Z");
        assertTrue(session.submit());
        assertFalse(session.submit());
    }

    @Test
    void submitIfExpiredSubmitsOnlyAfterDeadline() {
        assertFalse(sessionAt("2026-12-01T09:59:59Z").submitIfExpired());

        ExamSession late = sessionAt("2026-12-01T10:00:01Z");
        assertTrue(late.submitIfExpired());
        assertEquals(SessionStatus.SUBMITTED, late.getStatus());
    }

    @Test
    void gradedOnlyAfterSubmitted() {
        ExamSession session = sessionAt("2026-12-01T09:00:00Z");
        assertThrows(IllegalStateException.class, session::markGraded);
        session.submit();
        assertTrue(session.markGraded());
        assertEquals(SessionStatus.GRADED, session.getStatus());
    }
}