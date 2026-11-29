// NumericGrader.java
package grading_service.domain;

import java.math.BigDecimal;

public class NumericGrader implements Grader {
    private final BigDecimal tolerance;

    public NumericGrader(double tolerance) {
        if (tolerance < 0) throw new IllegalArgumentException("tolerance must not be negative");
        this.tolerance = BigDecimal.valueOf(tolerance);
    }

    @Override
    public double grade(String correctAnswer, String studentAnswer) {
        if (studentAnswer == null || studentAnswer.isBlank()) return 0.0;
        try {
            BigDecimal correct = new BigDecimal(correctAnswer.trim().replace(',', '.'));
            BigDecimal student = new BigDecimal(studentAnswer.trim().replace(',', '.'));
            return correct.subtract(student).abs().compareTo(tolerance) <= 0 ? 1.0 : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;                      // « abc » n'est pas un nombre : faux, pas une erreur
        }
    }
}