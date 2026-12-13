package clientfx.logic;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/** Countdown computed from the deadline given by the server. The clock is injected, so it is testable. */
public class ExamTimer {
    private final Instant deadline;
    private final Clock clock;

    public ExamTimer(Instant deadline, Clock clock) {
        this.deadline = deadline;
        this.clock = clock;
    }

    public Duration remaining() {
        Duration d = Duration.between(clock.instant(), deadline);
        return d.isNegative() ? Duration.ZERO : d;
    }

    public boolean isExpired() {
        return !clock.instant().isBefore(deadline);
    }

    public boolean isLastMinute() {
        return !isExpired() && remaining().compareTo(Duration.ofSeconds(60)) <= 0;
    }

    public String format() {
        long seconds = (remaining().toMillis() + 999) / 1000;      // round up: never show 00:00 before the end
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        return hours > 0
                ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs)
                : String.format(Locale.ROOT, "%02d:%02d", minutes, secs);
    }
}