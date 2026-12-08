package clientfx.model;

import java.util.List;

/** Where the questions of an exam come from. Replaced later by a call to the question service. */
public interface QuestionSource {
    List<QuestionItem> questionsFor(long examId);
}