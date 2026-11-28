package exam_service.domain;


final class SubmittedState implements SessionState {
    public SessionStatus status() { return SessionStatus.SUBMITTED; }

    public void saveAnswer(ExamSession session, long questionId, String value) {
        throw new SessionClosedException("Session already submitted");
    }

    public boolean submit(ExamSession session) { return false; }   // idempotent

    public boolean markGraded(ExamSession session) {
        session.changeState(new GradedState());
        return true;
    }
}
