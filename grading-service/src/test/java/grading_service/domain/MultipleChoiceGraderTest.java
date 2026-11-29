package grading_service.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;
public class MultipleChoiceGraderTest {
    private final Grader grader = new MultipleChoiceGrader();
    @ParameterizedTest
    @CsvSource({
            "B,B,1.0",
            "B,b,1.0",
            "B,' B ',1.0",
            "B,C,0.0",
            "B,'',0.0"
    })
    void gradesSingleChoiceAnswers(String correct,String student,double expected){
        assertEquals(expected,grader.grade(correct,student));
    }
    @Test
    void nullAnswersScoresZero(){
        assertEquals(0.0,grader.grade("B",null));
    }
}
