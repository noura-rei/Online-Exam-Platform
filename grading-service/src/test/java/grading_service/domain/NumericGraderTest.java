package grading_service.domain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
public class NumericGraderTest {
    private final Grader grader = new NumericGrader(0.01);
    @ParameterizedTest
    @CsvSource({
            "3.14,3.14,1.0",
            "3.14,3.15,1.0",
            "3.14,3.13,1.0",
            "3.14,3.16,0.0",
            "3.14,'3,14',1.0",
            "3.14,abc,0.0",
            "3.14,'',0.0",
            "-2.5,-2.5,1.0"
    })
    void gradesNumericAnswers(String correct,String student,double expected){
        assertEquals(expected,grader.grade(correct,student));
    }
    @Test
    void exactMatchWhenToleranceIsZero(){
        Grader strict = new NumericGrader(0.01);
        assertEquals(1.0,strict.grade("10", "10"));
        assertEquals(0.0,strict.grade("10", "10.1"));
    }
    @Test
    void rejectNegativeTolerance(){
        assertThrows(IllegalArgumentException.class,()->new NumericGrader(-1));
    }
}
