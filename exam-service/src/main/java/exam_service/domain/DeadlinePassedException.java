package exam_service.domain;

public class DeadlinePassedException extends RuntimeException{
    public DeadlinePassedException(String message){
        super(message);
    }
}
