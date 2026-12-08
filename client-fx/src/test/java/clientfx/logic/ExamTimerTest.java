package clientfx.logic;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class ExamTimerTest {

    private final Instant deadline = Instant.parse("2026-12-10T10:00:00Z");

    private ExamTimer timerAt(String now) {
        return new ExamTimer(deadline, Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    @Test
    void showsMinutesAndSecondsBelowOneHour() {
        assertEquals("01:30", timerAt("2026-12-10T09:58:30Z").format());
    }

    @Test
    void showsHoursWhenMoreThanOneHourRemains() {
        assertEquals("1:00:05", timerAt("2026-12-10T08:59:55Z").format());
    }

    @Test
    void isNotExpiredBeforeTheDeadline() {
        assertFalse(timerAt("2026-12-10T09:59:59Z").isExpired());
    }

    @Test
    void isExpiredAtAndAfterTheDeadline() {
        assertTrue(timerAt("2026-12-10T10:00:00Z").isExpired());
        assertTrue(timerAt("2026-12-10T10:00:05Z").isExpired());
    }

    @Test
    void remainingTimeNeverGoesNegative() {
        ExamTimer timer = timerAt("2026-12-10T10:05:00Z");

        assertEquals(Duration.ZERO, timer.remaining());
        assertEquals("00:00", timer.format());
    }

    @Test
    void warnsDuringTheLastMinuteOnly() {
        assertTrue(timerAt("2026-12-10T09:59:00Z").isLastMinute());
        assertFalse(timerAt("2026-12-10T09:58:59Z").isLastMinute());
        assertFalse(timerAt("2026-12-10T10:00:00Z").isLastMinute());
    }
}