package grading_service.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SpringDataGradingResultJpaRepository extends JpaRepository<GradingResultEntity, Long> {
    Optional<GradingResultEntity> findBySessionId(long sessionId);
    List<GradingResultEntity> findAllByExamId(long examId);
}