package exam_service.infrastructure.persistence;

import exam_service.application.ExamSessionRepository;
import exam_service.domain.ExamSession;
import exam_service.domain.SessionStatus;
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
public class JpaExamSessionRepositoryAdapter implements ExamSessionRepository {

    private final SpringDataExamSessionJpaRepository jpaRepository;
    private final Clock clock;

    public JpaExamSessionRepositoryAdapter(SpringDataExamSessionJpaRepository jpaRepository, Clock clock) {
        this.jpaRepository = jpaRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ExamSession save(ExamSession session) {
        ExamSessionEntity entity;
        if (session.getId() != null) {
            entity = jpaRepository.findById(session.getId())
                    .orElseGet(() -> new ExamSessionEntity(
                            session.getId(),
                            session.getExamId(),
                            session.getStudentId(),
                            session.getDeadline(),
                            session.getStatus(),
                            session.getAnswers()));
            entity.setDeadline(session.getDeadline());
            entity.setStatus(session.getStatus());
            entity.replaceAnswers(session.getAnswers());
        } else {
            entity = new ExamSessionEntity(
                    null,
                    session.getExamId(),
                    session.getStudentId(),
                    session.getDeadline(),
                    session.getStatus(),
                    session.getAnswers());
        }

        ExamSessionEntity saved = jpaRepository.save(entity);
        if (session.getId() == null) {
            session.assignId(saved.getId());
        }
        return toDomain(saved);
    }
    @Override
    @Transactional(readOnly = true)
    public Optional<ExamSession> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ExamSession> findByExamIdAndStudentId(Long examId, long studentId) {
        return jpaRepository.findByExamIdAndStudentId(examId, studentId).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamSession> findInProgress() {
        return jpaRepository.findByStatus(SessionStatus.IN_PROGRESS).stream()
                .map(this::toDomain)
                .toList();
    }

    private ExamSession toDomain(ExamSessionEntity entity) {
        return ExamSession.rehydrate(
                entity.getId(),
                entity.getExamId(),
                entity.getStudentId(),
                entity.getDeadline(),
                clock,
                entity.getStatus(),
                entity.getAnswers()
        );
    }
}