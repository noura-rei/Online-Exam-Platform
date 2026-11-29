// TrueFalseGrader.java
package grading_service.domain;

public class TrueFalseGrader implements Grader {

    @Override
    public double grade(String correctAnswer, String studentAnswer) {
        boolean correct = parse(correctAnswer);        // lève IllegalArgumentException si invalide
        if (studentAnswer == null) return 0.0;
        String s = studentAnswer.trim().toLowerCase();
        if (!s.equals("true") && !s.equals("false")) return 0.0;
        return Boolean.parseBoolean(s) == correct ? 1.0 : 0.0;
    }

    private boolean parse(String value) {
        String v = value == null ? "" : value.trim().toLowerCase();
        if (v.equals("true")) return true;
        if (v.equals("false")) return false;
        throw new IllegalArgumentException("Correct answer must be true or false: " + value);
    }
}