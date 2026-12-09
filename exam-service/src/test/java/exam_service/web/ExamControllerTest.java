package exam_service.web;

import exam_service.application.ExamService;
import exam_service.domain.Exam;
import exam_service.domain.ExamNotFoundException;
import exam_service.infrastructure.InMemoryExamRepository;
import exam_service.web.Dtos.ExamResponse;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExamControllerTest {

    private final InMemoryExamRepository repo = new InMemoryExamRepository();
    private final ExamController controller = new ExamController(new ExamService(repo));

    @Test
    void returnsTheExamWithItsQuestionIds() {
        Exam exam = Exam.builder().title("Algo")
                .startTime(Instant.parse("2026-12-01T09:00:00Z"))
                .endTime(Instant.parse("2026-12-01T18:00:00Z"))
                .durationMinutes(60).questionIds(List.of(1L, 2L)).build();
        Long id = repo.save(exam).getId();

        ExamResponse response = controller.get(id);

        assertEquals(List.of(1L, 2L), response.questionIds());
        assertEquals("Algo", response.title());
    }

    @Test
    void unknownExamIsNotFound() {
        assertThrows(ExamNotFoundException.class, () -> controller.get(999L));
    }
}