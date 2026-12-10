// ResultRepository.java
package grading_service.application;

import grading_service.domain.GradingResult;
import java.util.Optional;
import java.util.List;

public interface ResultRepository {
    void save(GradingResult result);
    Optional<GradingResult> findBySessionId(long sessionId);
    List<GradingResult> findAllByExamId(long examId);
}