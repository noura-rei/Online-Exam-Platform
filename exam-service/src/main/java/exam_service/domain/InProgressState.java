package exam_service.domain;

final class InProgressState implements SessionState {
    public SessionStatus status() { return SessionStatus.IN_PROGRESS; }

    public void saveAnswer(ExamSession session, long questionId, String value) {
        if (session.isExpired()) throw new DeadlinePassedException("The exam is closed");
        session.putAnswer(questionId, value);
    }

    public boolean submit(ExamSession session) {
        session.changeState(new SubmittedState());
        return true;
    }

    public boolean markGraded(ExamSession session) {
        throw new IllegalStateException("Cannot grade a session still in progress");
    }
}
