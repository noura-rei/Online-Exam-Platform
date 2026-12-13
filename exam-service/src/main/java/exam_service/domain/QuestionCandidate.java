package exam_service.domain;

import java.util.Objects;
import java.util.Set;

public record QuestionCandidate(
        long questionId,
        Difficulty difficulty,
        Set<String> tags
) {
    public QuestionCandidate {
        Objects.requireNonNull(difficulty, "difficulty must not be null");
        tags = tags == null ? Set.of() : Set.copyOf(tags);
    }

    public boolean hasTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return true;
        }
        return tags.contains(tag);
    }
}