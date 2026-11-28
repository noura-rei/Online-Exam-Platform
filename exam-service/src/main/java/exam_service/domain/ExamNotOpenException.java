package exam_service.domain;

public class ExamNotOpenException extends RuntimeException{
    public ExamNotOpenException(String message) { super(message); }
}
