package grading_service.infrastructure.persistence;

import grading_service.application.ResultRepository;
import grading_service.domain.GradingResult;
import grading_service.domain.QuestionResult;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Repository
@Primary
@Profile("!inmemory")
public class JpaResultRepositoryAdapter implements ResultRepository {

    private final SpringDataGradingResultJpaRepository jpaRepository;
    private final Clock clock;

    public JpaResultRepositoryAdapter(SpringDataGradingResultJpaRepository jpaRepository, Clock clock) {
        this.jpaRepository = jpaRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void save(GradingResult result) {
        Long existingId = jpaRepository.findBySessionId(result.sessionId())
                .map(GradingResultEntity::getId)
                .orElse(null);

        GradingResultEntity entity = new GradingResultEntity(
                existingId,
                result.sessionId(),
                result.examId(),
                result.studentId(),
                result.totalScore(),
                result.maxScore(),
                clock.instant()
        );

        for (QuestionResult qr : result.questionResults()) {
            entity.addQuestionResult(new QuestionResultEntity(
                    qr.questionId(),
                    qr.earnedPoints(),
                    qr.maxPoints()
            ));
        }

        jpaRepository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GradingResult> findBySessionId(long sessionId) {
        return jpaRepository.findBySessionId(sessionId).map(this::toDomain);
    }

    @Transactional(readOnly = true)
    public List<GradingResult> findAllByExamId(long examId) {
        return jpaRepository.findAllByExamId(examId).stream()
                .map(this::toDomain)
                .toList();
    }

    private GradingResult toDomain(GradingResultEntity entity) {
        List<QuestionResult> items = entity.getQuestionResults().stream()
                .map(q -> new QuestionResult(q.getQuestionId(), q.getEarnedPoints(), q.getMaxPoints()))
                .toList();
        return new GradingResult(
                entity.getSessionId(),
                entity.getExamId(),
                entity.getStudentId(),
                items
        );
    }
}