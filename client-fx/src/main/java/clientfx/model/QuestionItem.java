package clientfx.model;

import java.util.List;

public record QuestionItem(long id, String text, List<Choice> choices) {
}
