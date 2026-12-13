package clientfx.logic;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnswerBufferTest {

    private final AnswerBuffer buffer = new AnswerBuffer();

    @Test
    void aNewAnswerIsPending() {
        buffer.set(1L, "B");

        assertEquals(Map.of(1L, "B"), buffer.pending());
    }

    @Test
    void loadedAnswersAreNotPending() {
        buffer.load(Map.of(1L, "B"));

        assertFalse(buffer.hasPending());
        assertEquals("B", buffer.get(1L));
    }

    @Test
    void settingTheSameValueAgainIsNotAChange() {
        buffer.load(Map.of(1L, "B"));
        buffer.set(1L, "B");

        assertFalse(buffer.hasPending());
    }

    @Test
    void changingALoadedAnswerMakesItPending() {
        buffer.load(Map.of(1L, "B"));
        buffer.set(1L, "C");

        assertEquals(Map.of(1L, "C"), buffer.pending());
    }

    @Test
    void markSavedClearsThePendingAnswer() {
        buffer.set(1L, "B");
        buffer.markSaved(1L, "B");

        assertFalse(buffer.hasPending());
    }

    @Test
    void anAnswerChangedDuringASaveStaysPending() {
        buffer.set(1L, "B");
        buffer.set(1L, "C");          // the student changed their mind while "B" was being sent
        buffer.markSaved(1L, "B");    // the server confirms the old value

        assertEquals(Map.of(1L, "C"), buffer.pending());
    }

    @Test
    void onlyChangedAnswersArePending() {
        buffer.load(Map.of(1L, "B", 2L, "true"));
        buffer.set(2L, "false");

        assertEquals(Map.of(2L, "false"), buffer.pending());
    }
}