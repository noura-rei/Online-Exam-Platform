package grading_service.domain;

public class MultipleChoiceGrader implements Grader{
    @Override
    public double grade(String correctAnswer,String studentAnswer){
       if(studentAnswer==null||studentAnswer.isBlank()) return 0.0;
       return correctAnswer.trim().equalsIgnoreCase(studentAnswer.trim())?1.0:0.0;
    }
}
