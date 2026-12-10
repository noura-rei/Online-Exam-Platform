package exam_service.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataExamJpaRepository extends JpaRepository<ExamEntity, Long> {
}