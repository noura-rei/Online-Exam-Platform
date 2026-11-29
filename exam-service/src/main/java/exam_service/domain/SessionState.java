package exam_service.domain;

public interface SessionState {
    SessionStatus status();
    void saveAnswer(ExamSession session, long questionId, String value);
    boolean submit(ExamSession session);
    boolean markGraded(ExamSession session);
}
