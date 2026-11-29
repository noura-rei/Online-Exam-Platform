package grading_service.domain;

public final class GraderFactory {
    private GraderFactory(){}
    public static Grader forType(QuestionType type,double tolerance){
        return switch(type){
            case TRUE_FALSE -> new TrueFalseGrader();
            case MULTIPLE_CHOICE -> new MultipleChoiceGrader();
            case NUMERIC -> new NumericGrader(tolerance);
            case MULTI_SELECT -> new MultiSelectGrader();
        };
    }
}
