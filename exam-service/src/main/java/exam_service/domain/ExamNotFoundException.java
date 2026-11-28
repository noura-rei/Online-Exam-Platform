package exam_service.domain;

public class ExamNotFoundException extends RuntimeException {
    public ExamNotFoundException(String message) { super(message); }
}
