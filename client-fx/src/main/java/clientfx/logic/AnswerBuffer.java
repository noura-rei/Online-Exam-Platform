package clientfx.logic;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Remembers the current answers and which ones still have to be sent to the server. */
public class AnswerBuffer {
    private final Map<Long, String> current = new LinkedHashMap<>();
    private final Set<Long> dirty = new LinkedHashSet<>();

    public synchronized void load(Map<Long, String> saved) {
        current.putAll(saved);
        dirty.clear();
    }

    public synchronized void set(long questionId, String value) {
        String previous = current.put(questionId, value);
        if (!Objects.equals(previous, value)) {
            dirty.add(questionId);
        }
    }

    public synchronized String get(long questionId) {
        return current.get(questionId);
    }

    public synchronized Map<Long, String> pending() {
        Map<Long, String> result = new LinkedHashMap<>();
        for (Long id : dirty) {
            result.put(id, current.get(id));
        }
        return result;
    }

    public synchronized boolean hasPending() {
        return !dirty.isEmpty();
    }

    /** Called when the server confirmed {@code savedValue}. Ignored if the answer changed meanwhile. */
    public synchronized void markSaved(long questionId, String savedValue) {
        if (Objects.equals(current.get(questionId), savedValue)) {
            dirty.remove(questionId);
        }
    }
}