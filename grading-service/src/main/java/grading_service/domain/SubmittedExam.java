package grading_service.domain;

import java.util.Map;

/** Ce que le service Grading reçoit. C'est SA propre classe, pas celle d'exam-service. */
public record SubmittedExam(long sessionId, long examId, long studentId, Map<Long, String> answers) {}
