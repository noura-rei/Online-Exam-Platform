package exam_service.infrastructure;

import exam_service.application.ExamRepository;
import exam_service.domain.Exam;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.ArrayList;
import java.util.List;

@Repository
@Profile("inmemory")
public class InMemoryExamRepository implements ExamRepository {
    private final Map<Long, Exam> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Exam save(Exam exam) {
        if (exam.getId() == null) exam.assignId(sequence.incrementAndGet());
        store.put(exam.getId(), exam);
        return exam;
    }
    @Override
    public boolean existsAny() {
        return !store.isEmpty();
    }
    public Optional<Exam> findById(Long id) { return Optional.ofNullable(store.get(id)); }
    @Override
    public List<Exam> findAll() {
        return new ArrayList<>(store.values());
    }
}
