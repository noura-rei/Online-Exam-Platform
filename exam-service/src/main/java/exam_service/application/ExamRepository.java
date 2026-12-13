package exam_service.application;

import exam_service.domain.Exam;
import java.util.List;
import java.util.Optional;

public interface ExamRepository {
    Exam save(Exam exam);
    Optional<Exam> findById(Long id);
    boolean existsAny();
    List<Exam> findAll();
}
