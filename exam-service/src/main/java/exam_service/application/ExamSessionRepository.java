package exam_service;
import java.util.Optional;
import java.util.List;
import java.util.Optional;

public interface ExamSessionRepository {
    ExamSession save(ExamSession session);
    Optional<ExamSession> findById(Long id);
    Optional<ExamSession> findByExamIdAndStudentId(Long examId, long studentId);
    List<ExamSession> findInProgress();
}