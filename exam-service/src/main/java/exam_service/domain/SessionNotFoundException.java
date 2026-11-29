package exam_service.domain;

public class SessionNotFoundException extends RuntimeException {
    public SessionNotFoundException(String message) { super(message); }
}
