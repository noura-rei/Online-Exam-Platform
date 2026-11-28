package exam_service.web;

import exam_service.domain.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    public record CreateExamRequest(String title, Instant startTime, Instant endTime,
                                    int durationMinutes, List<Long> questionIds) {}
    public record StartSessionRequest(Long examId, long studentId) {}
    public record AnswerRequest(String value) {}

    public record ExamResponse(Long id, String title, Instant startTime, Instant endTime,
                               int durationMinutes, ExamStatus status, List<Long> questionIds) {
        static ExamResponse from(Exam e) {
            return new ExamResponse(e.getId(), e.getTitle(), e.getStartTime(), e.getEndTime(),
                    e.getDurationMinutes(), e.getStatus(), e.getQuestionIds());
        }
    }

    public record SessionResponse(Long sessionId, Long examId, long studentId, Instant deadline,
                                  SessionStatus status, Map<Long, String> answers) {
        static SessionResponse from(ExamSession s) {
            return new SessionResponse(s.getId(), s.getExamId(), s.getStudentId(),
                    s.getDeadline(), s.getStatus(), s.getAnswers());
        }
    }
}