package exam_service.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

public class RandomExamSelector {

    /**
     * Selects unique question IDs deterministically using a fixed seed, matching the
     * requested difficulty quotas and optional topic tag filter.
     */
    public List<Long> select(
            List<QuestionCandidate> candidates,
            String requiredTag,
            Map<Difficulty, Integer> quotasByDifficulty,
            long seed
    ) {
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("No question candidates are available for selection.");
        }

        Map<Difficulty, Map<Long, QuestionCandidate>> buckets = new EnumMap<>(Difficulty.class);
        for (Difficulty difficulty : Difficulty.values()) {
            buckets.put(difficulty, new LinkedHashMap<>());
        }

        String normalizedTag = requiredTag == null ? "" : requiredTag.trim().toLowerCase(Locale.ROOT);
        boolean ignoreTag = normalizedTag.isEmpty()
                || "all".equals(normalizedTag)
                || "general".equals(normalizedTag);

        for (QuestionCandidate candidate : candidates) {
            if (candidate == null || candidate.questionId() <= 0 || candidate.difficulty() == null) {
                continue;
            }
            if (ignoreTag || candidate.hasTag(normalizedTag)) {
                buckets.get(candidate.difficulty()).putIfAbsent(candidate.questionId(), candidate);
            }
        }

        Map<Difficulty, Integer> normalizedQuotas = new EnumMap<>(Difficulty.class);
        int totalRequested = 0;
        if (quotasByDifficulty != null) {
            for (Map.Entry<Difficulty, Integer> entry : quotasByDifficulty.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                int count = entry.getValue() == null ? 0 : entry.getValue();
                if (count < 0) {
                    throw new IllegalArgumentException("Quota cannot be negative for " + entry.getKey());
                }
                normalizedQuotas.put(entry.getKey(), count);
                totalRequested += count;
            }
        }

        if (totalRequested <= 0) {
            throw new IllegalArgumentException("Total requested question quota must be greater than zero.");
        }

        List<Long> selected = new ArrayList<>();
        Set<Long> alreadyPicked = new LinkedHashSet<>();

        for (Difficulty difficulty : Difficulty.values()) {
            int requested = normalizedQuotas.getOrDefault(difficulty, 0);
            if (requested == 0) {
                continue;
            }

            List<QuestionCandidate> pool = new ArrayList<>(buckets.get(difficulty).values());
            if (pool.size() < requested) {
                throw new IllegalArgumentException(
                        "Not enough questions for difficulty " + difficulty
                                + ": requested " + requested + ", available " + pool.size()
                );
            }

            Random bucketRng = new Random(Objects.hash(seed, difficulty));
            Collections.shuffle(pool, bucketRng);

            int addedForDifficulty = 0;
            for (QuestionCandidate q : pool) {
                if (alreadyPicked.add(q.questionId())) {
                    selected.add(q.questionId());
                    addedForDifficulty++;
                    if (addedForDifficulty == requested) {
                        break;
                    }
                }
            }
        }

        Random finalOrderRng = new Random(seed);
        Collections.shuffle(selected, finalOrderRng);
        return List.copyOf(selected);
    }
}