package grading_service.domain;

public interface Grader {
    double grade(String correctAnswer,String studentAnswer);
}
