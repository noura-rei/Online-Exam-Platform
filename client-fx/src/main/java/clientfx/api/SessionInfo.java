package clientfx.api;

import java.time.Instant;
import java.util.Map;

public record SessionInfo(long sessionId, long examId, long studentId, Instant deadline,
                          String status, Map<Long, String> answers) {}