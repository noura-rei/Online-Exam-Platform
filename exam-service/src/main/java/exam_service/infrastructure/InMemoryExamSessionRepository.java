package exam_service.infrastructure;

import exam_service.application.ExamSessionRepository;
import exam_service.domain.ExamSession;
import exam_service.domain.SessionStatus;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;import org.springframework.context.annotation.Profile;

@Repository
@Profile("inmemory")
public class InMemoryExamSessionRepository implements ExamSessionRepository {
    private final Map<Long, ExamSession> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public ExamSession save(ExamSession session) {
        if (session.getId() == null) session.assignId(sequence.incrementAndGet());
        store.put(session.getId(), session);
        return session;
    }

    public Optional<ExamSession> findById(Long id) { return Optional.ofNullable(store.get(id)); }

    public Optional<ExamSession> findByExamIdAndStudentId(Long examId, long studentId) {
        return store.values().stream()
                .filter(s -> Objects.equals(s.getExamId(), examId) && s.getStudentId() == studentId)
                .findFirst();
    }

    public List<ExamSession> findInProgress() {
        return store.values().stream()
                .filter(s -> s.getStatus() == SessionStatus.IN_PROGRESS)
                .toList();
    }
}
