package exam_service.infrastructure.persistence;

import exam_service.domain.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SpringDataExamSessionJpaRepository extends JpaRepository<ExamSessionEntity, Long> {
    Optional<ExamSessionEntity> findByExamIdAndStudentId(Long examId, long studentId);
    List<ExamSessionEntity> findByStatus(SessionStatus status);
}
