package grading_service.domain;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public class GraderFactoryTest {
    @Test
    void returnsTheGraderMatchingTheQuestionType(){
        assertInstanceOf(TrueFalseGrader.class,GraderFactory.forType(QuestionType.TRUE_FALSE,0));
        assertInstanceOf(MultipleChoiceGrader.class,GraderFactory.forType(QuestionType.MULTIPLE_CHOICE,0));
        assertInstanceOf(NumericGrader.class,GraderFactory.forType(QuestionType.NUMERIC,0));
        assertInstanceOf(MultiSelectGrader.class, GraderFactory.forType(QuestionType.MULTI_SELECT, 0));
    }
}
