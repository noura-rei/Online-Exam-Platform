package grading_service.domain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
public class MultiSelectGraderTest {
    private static final double DELTA = 1e-9;
    private final Grader grader = new MultiSelectGrader();

    @ParameterizedTest
    @CsvSource({
            "'A,C','A,C',1.0",
            "'A,C','C,A',1.0",
            "'A,C','a, c',1.0",
            "'A,C','A',0.5",
            "'A,C','A,B',0.0",
            "'A,C','B',0.0",
            "'A,C','A,B,D',0.0",
            "'A,C','A,C,B',0.5",
            "'A,C','A,A',0.5",
            "'A,C,D','A,C',0.6666666666666666",
            "'A,C','',0.0"
    })
    void gradeMultiSelectAnswers(String correct,String student,double expected){
        assertEquals(expected, grader.grade(correct, student), DELTA);

    }
    @Test
    void nullAnswerScoresZero(){
        assertEquals(0.0,grader.grade("A,C",null),DELTA);

    }
    @Test
    void rejectsAnEmptyCorrectAnswer(){
        assertThrows(IllegalArgumentException.class,()->grader.grade("","A"));
    }
}
