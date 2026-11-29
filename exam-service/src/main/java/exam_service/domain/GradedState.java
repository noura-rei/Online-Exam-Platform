package exam_service.domain;

final class GradedState implements SessionState {
    public SessionStatus status() { return SessionStatus.GRADED; }

    public void saveAnswer(ExamSession session, long questionId, String value) {
        throw new SessionClosedException("Session already graded");
    }

    public boolean submit(ExamSession session) { return false; }
    public boolean markGraded(ExamSession session) { return false; }
}