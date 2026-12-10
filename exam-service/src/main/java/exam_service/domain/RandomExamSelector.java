package exam_service.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class RandomExamSelector {

    /**
     * Selects questions deterministically using a fixed seed, matching the requested
     * difficulty quotas (and optional tag filter) so repeated runs with the same seed
     * and inputs produce the exact same question IDs and difficulty mix.
     */
    public List<Long> select(
            List<QuestionCandidate> candidates,
            String requiredTag,
            Map<Difficulty, Integer> quotasByDifficulty,
            long seed
    ) {
        Map<Difficulty, List<QuestionCandidate>> buckets = new EnumMap<>(Difficulty.class);
        for (Difficulty difficulty : Difficulty.values()) {
            buckets.put(difficulty, new ArrayList<>());
        }

        for (QuestionCandidate candidate : candidates) {
            if (candidate.hasTag(requiredTag)) {
                buckets.get(candidate.difficulty()).add(candidate);
            }
        }

        Map<Difficulty, Integer> normalizedQuotas = new EnumMap<>(Difficulty.class);
        if (quotasByDifficulty != null) {
            for (Map.Entry<Difficulty, Integer> entry : quotasByDifficulty.entrySet()) {
                int count = entry.getValue() == null ? 0 : entry.getValue();
                if (count < 0) {
                    throw new IllegalArgumentException("Quota cannot be negative for " + entry.getKey());
                }
                normalizedQuotas.put(entry.getKey(), count);
            }
        }

        List<Long> selected = new ArrayList<>();
        Map<Difficulty, List<QuestionCandidate>> shuffledBuckets = new LinkedHashMap<>();

        for (Difficulty difficulty : Difficulty.values()) {
            int requested = normalizedQuotas.getOrDefault(difficulty, 0);
            List<QuestionCandidate> pool = buckets.get(difficulty);
            if (pool.size() < requested) {
                throw new IllegalArgumentException(
                        "Not enough questions for difficulty " + difficulty
                                + ": requested " + requested + ", available " + pool.size()
                );
            }
            List<QuestionCandidate> copy = new ArrayList<>(pool);
            Random bucketRng = new Random(seed ^ difficulty.hashCode());
            Collections.shuffle(copy, bucketRng);
            shuffledBuckets.put(difficulty, copy.subList(0, requested));
        }

        for (Difficulty difficulty : Difficulty.values()) {
            for (QuestionCandidate q : shuffledBuckets.get(difficulty)) {
                selected.add(q.questionId());
            }
        }

        Random finalOrderRng = new Random(seed);
        Collections.shuffle(selected, finalOrderRng);
        return List.copyOf(selected);
    }
}
