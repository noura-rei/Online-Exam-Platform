package exam_service.infrastructure;

import exam_service.application.ExamService;
import exam_service.domain.Exam;
import exam_service.domain.ExamNotFoundException;
import exam_service.domain.ExamStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DemoDataSeederTest {

    @Test
    void seedsAPublishedExamWithIdOne() {
        InMemoryExamRepository repository = new InMemoryExamRepository();
        ExamService service = new ExamService(repository);

        new DemoDataSeeder(service, repository, true).run(null);

        Exam exam = service.get(1L);
        assertEquals(List.of(1L, 2L), exam.getQuestionIds());
        assertEquals(ExamStatus.PUBLISHED, exam.getStatus());
        assertTrue(exam.isOpenAt(Instant.now()));
    }

    @Test
    void doesNothingWhenDisabled() {
        InMemoryExamRepository repository = new InMemoryExamRepository();
        ExamService service = new ExamService(repository);

        new DemoDataSeeder(service, repository, false).run(null);

        assertThrows(ExamNotFoundException.class, () -> service.get(1L));
    }
}