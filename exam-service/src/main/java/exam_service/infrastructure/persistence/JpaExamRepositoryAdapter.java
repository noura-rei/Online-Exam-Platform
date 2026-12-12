package exam_service.infrastructure.persistence;

import exam_service.application.ExamRepository;
import exam_service.domain.Exam;
import java.util.List;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Primary
@Profile("!inmemory")
public class JpaExamRepositoryAdapter implements ExamRepository {

    private final SpringDataExamJpaRepository jpaRepository;

    public JpaExamRepositoryAdapter(SpringDataExamJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    @Override
    @Transactional(readOnly = true)
    public boolean existsAny() {
        return jpaRepository.count() > 0;
    }

    @Override
    @Transactional
    public Exam save(Exam exam) {
        ExamEntity entity = new ExamEntity(
                exam.getId(),
                exam.getTitle(),
                exam.getStartTime(),
                exam.getEndTime(),
                exam.getDurationMinutes(),
                exam.getQuestionIds(),
                exam.getStatus()
        );
        ExamEntity saved = jpaRepository.save(entity);
        if (exam.getId() == null) {
            exam.assignId(saved.getId());
        }
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Exam> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    private Exam toDomain(ExamEntity entity) {
        return Exam.rehydrate(
                entity.getId(),
                entity.getTitle(),
                entity.getStartTime(),
                entity.getEndTime(),
                entity.getDurationMinutes(),
                entity.getQuestionIds(),
                entity.getStatus()
        );
    }
    @Override
    @Transactional(readOnly = true)
    public List<Exam> findAll() {
        return jpaRepository.findAll().stream()
                .map(this::toDomain)
                .toList();
    }
}