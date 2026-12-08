package clientfx.model;

import java.util.List;

/** Temporary source: the two questions known by the grading service (answers B and true). */
public class FixedQuestionSource implements QuestionSource {

    @Override
    public List<QuestionItem> questionsFor(long examId) {
        return List.of(
                new QuestionItem(1L, "What is the time complexity of a binary search on a sorted array?", List.of(
                        new Choice("A", "O(n)"),
                        new Choice("B", "O(log n)"),
                        new Choice("C", "O(n log n)"),
                        new Choice("D", "O(1)"))),
                new QuestionItem(2L, "A stack follows the Last-In First-Out (LIFO) principle.", List.of(
                        new Choice("true", "True"),
                        new Choice("false", "False"))));
    }
}