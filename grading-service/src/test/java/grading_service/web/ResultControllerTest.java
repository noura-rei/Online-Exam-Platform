package grading_service.web;

import grading_service.domain.GradingResult;
import grading_service.domain.QuestionResult;
import grading_service.infrastructure.InMemoryResultRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ResultControllerTest {

    private static final double DELTA = 1e-9;
    private final InMemoryResultRepository repo = new InMemoryResultRepository();
    private final ResultController controller = new ResultController(repo);

    @Test
    void returnsTheStoredResultWithItsScore() {
        repo.save(new GradingResult(10L, 1L, 7L,
                List.of(new QuestionResult(1L, 2.0, 2.0), new QuestionResult(2L, 0.0, 1.0))));

        ResultResponse response = controller.get(10L, "7", "STUDENT");

        assertEquals(2.0, response.totalScore(), DELTA);
        assertEquals(3.0, response.maxScore(), DELTA);
        assertEquals(2, response.questions().size());
    }

    @Test
    void unknownSessionIsNotFound() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> controller.get(99L, "7", "STUDENT"));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void studentCannotReadAnotherStudentsResult() {
        repo.save(new GradingResult(10L, 1L, 7L, List.of()));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> controller.get(10L, "8", "STUDENT"));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void teacherCanReadAnyStudentsResult() {
        repo.save(new GradingResult(10L, 1L, 7L, List.of()));

        assertNotNull(controller.get(10L, "23", "TEACHER"));
    }

    @Test
    void studentCannotListClassResults() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> controller.listByExam(1L, "STUDENT"));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }
}