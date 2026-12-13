package clientfx.model;

import clientfx.api.ExamApi;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads the questions that really belong to the exam, through the gateway. */
public class ApiQuestionSource implements QuestionSource {

    private final ExamApi api;

    public ApiQuestionSource(ExamApi api) {
        this.api = api;
    }

    @Override
    public List<QuestionItem> questionsFor(long examId) {
        Map<Long, JsonNode> bank = new HashMap<>();
        for (JsonNode question : api.fetchQuestions()) {
            bank.put(question.path("id").asLong(), question);
        }

        List<QuestionItem> items = new ArrayList<>();
        for (JsonNode idNode : api.fetchExam(examId).path("questionIds")) {
            JsonNode question = bank.get(idNode.asLong());
            if (question == null) {
                continue; // the question was deleted from the bank
            }
            boolean trueFalse = "TRUE_FALSE".equals(question.path("type").asText());
            List<Choice> choices = new ArrayList<>();
            for (JsonNode option : question.path("options")) {
                String value = option.path("content").asText();
                String label = value;
                if (trueFalse) {
                    label = "true".equalsIgnoreCase(value) ? "True" : "False";
                }
                // Grading compares the answer with the option's text.
                choices.add(new Choice(value, label));
            }
            items.add(new QuestionItem(idNode.asLong(), question.path("content").asText(), choices));
        }
        return items;
    }
}