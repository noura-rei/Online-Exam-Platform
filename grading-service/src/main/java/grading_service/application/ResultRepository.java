// ResultRepository.java
package grading_service.application;

import grading_service.domain.GradingResult;
import java.util.Optional;

public interface ResultRepository {
    void save(GradingResult result);
    Optional<GradingResult> findBySessionId(long sessionId);
}