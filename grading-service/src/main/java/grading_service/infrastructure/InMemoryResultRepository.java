// InMemoryResultRepository.java
package grading_service.infrastructure;

import grading_service.application.ResultRepository;
import grading_service.domain.GradingResult;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@Profile("inmemory")
public class InMemoryResultRepository implements ResultRepository {
    private final Map<Long, GradingResult> store = new ConcurrentHashMap<>();

    @Override
    public void save(GradingResult result) {
        store.put(result.sessionId(), result);       // même session : le résultat est remplacé, pas dupliqué
    }

    @Override
    public List<GradingResult> findAllByExamId(long examId) {
        return store.values().stream()
                .filter(r -> r.examId() == examId)
                .toList();
    }

    @Override
    public Optional<GradingResult> findBySessionId(long sessionId) {
        return Optional.ofNullable(store.get(sessionId));
    }
}