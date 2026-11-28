package exam_service.domain;

public class SessionClosedException extends RuntimeException {
    public SessionClosedException(String message) { super(message); }
}
