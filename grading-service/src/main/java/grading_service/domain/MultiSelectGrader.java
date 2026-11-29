package grading_service.domain;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
public class MultiSelectGrader implements Grader{
    @Override
    public double grade(String correctAnswer,String studentAnswer){
        Set<String> correct = parse(correctAnswer);
        if(correct.isEmpty()){
            throw new IllegalArgumentException("Correct answer must contain at least one choice");
        }
        Set<String> selected = parse(studentAnswer);
        long right = selected.stream().filter(correct::contains).count();
        long wrong = selected.size()-right;
        return Math.max(0.0,(double)(right-wrong)/correct.size());

    }
    private Set<String> parse(String value) {
        if (value == null || value.isBlank()) return Set.of();
        return Arrays.stream(value.split(","))
                .map(String::trim)              // enlève les espaces autour
                .filter(s -> !s.isEmpty())
                .map(String::toLowerCase)       // ignore la casse
                .collect(Collectors.toSet());
    }
}
