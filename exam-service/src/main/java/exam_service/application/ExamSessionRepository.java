package exam_service.application;
import exam_service.domain.ExamSession;

import java.util.Optional;
import java.util.List;

public interface ExamSessionRepository {
    ExamSession save(ExamSession session);
    Optional<ExamSession> findById(Long id);
    Optional<ExamSession> findByExamIdAndStudentId(Long examId, long studentId);
    List<ExamSession> findInProgress();
}