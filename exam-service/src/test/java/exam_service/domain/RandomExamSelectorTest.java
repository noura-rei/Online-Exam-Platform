package exam_service.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RandomExamSelectorTest {

    private final List<QuestionCandidate> pool = List.of(
            new QuestionCandidate(1L, Difficulty.EASY, Set.of("java")),
            new QuestionCandidate(2L, Difficulty.EASY, Set.of("java")),
            new QuestionCandidate(3L, Difficulty.EASY, Set.of("sql")),
            new QuestionCandidate(4L, Difficulty.MEDIUM, Set.of("java")),
            new QuestionCandidate(5L, Difficulty.MEDIUM, Set.of("java")),
            new QuestionCandidate(6L, Difficulty.MEDIUM, Set.of("java")),
            new QuestionCandidate(7L, Difficulty.HARD, Set.of("java")),
            new QuestionCandidate(8L, Difficulty.HARD, Set.of("java"))
    );

    @Test
    void sameSeedProducesExactSameQuestionsAndDifficultyMix() {
        RandomExamSelector selector = new RandomExamSelector();
        Map<Difficulty, Integer> quotas = Map.of(
                Difficulty.EASY, 2,
                Difficulty.MEDIUM, 1,
                Difficulty.HARD, 1
        );

        List<Long> first = selector.select(pool, "java", quotas, 12345L);
        List<Long> second = selector.select(pool, "java", quotas, 12345L);

        assertEquals(first, second);
        assertEquals(4, first.size());
    }

    @Test
    void differentSeedChangesSelectionOrOrderWhileKeepingDifficultyCounts() {
        RandomExamSelector selector = new RandomExamSelector();
        Map<Difficulty, Integer> quotas = Map.of(
                Difficulty.EASY, 1,
                Difficulty.MEDIUM, 2,
                Difficulty.HARD, 1
        );

        List<Long> runA = selector.select(pool, "java", quotas, 101L);
        List<Long> runB = selector.select(pool, "java", quotas, 202L);

        assertEquals(4, runA.size());
        assertEquals(4, runB.size());
        assertNotEquals(runA, runB);
    }

    @Test
    void throwsWhenInsufficientCandidatesForQuota() {
        RandomExamSelector selector = new RandomExamSelector();
        Map<Difficulty, Integer> quotas = Map.of(Difficulty.HARD, 5);

        assertThrows(IllegalArgumentException.class,
                () -> selector.select(pool, "java", quotas, 42L));
    }
}