package grading_service.domain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;
public class TrueFalseGraderTest {
    private final Grader grader = new TrueFalseGrader();
    @ParameterizedTest
    @CsvSource({
            "true,true,1.0",
            "true,TRUE,1.0",
            "true,' true ',1.0",
            "false,false,1.0",
            "true,false,0.0",
            "false,true,0.0",
            "true,'',0.0",
            "true,maybe,0.0"

    })
    void gradesTrueFalseAnswers(String correct,String student,double expected){
        assertEquals(expected,grader.grade(correct,student));
    }
    @Test
    void nullAnswerScoresZero(){
        assertEquals(0.0,grader.grade("true",null));
    }
    @Test void rejectsInvalidCorrectAnswer(){
        assertThrows(IllegalArgumentException.class,()->grader.grade("maybe","true"));
    }
}
