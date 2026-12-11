package exam_service.application;

import exam_service.domain.Exam;

import java.util.Optional;

public interface ExamRepository {
    Exam save(Exam exam);
    Optional<Exam> findById(Long id);
    boolean existsAny();
}
