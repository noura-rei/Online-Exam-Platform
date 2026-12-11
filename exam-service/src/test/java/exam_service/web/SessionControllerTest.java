package exam_service.web;

import exam_service.application.ExamSessionService;
import exam_service.domain.ExamSession;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionControllerTest {
    private final ExamSessionService service = mock(ExamSessionService.class);
    private final SessionController controller = new SessionController(service);

    @Test
    void studentIdentityOverridesStudentIdInStartRequest() {
        ExamSession session = new ExamSession(3L, 7L, Instant.now(), Clock.systemUTC());
        when(service.start(3L, 7L)).thenReturn(session);

        controller.start(new Dtos.StartSessionRequest(3L, 8L), "7", "STUDENT");

        verify(service).start(3L, 7L);
    }

    @Test
    void studentCannotReadAnotherStudentsSession() {
        when(service.get(91L)).thenReturn(
                new ExamSession(3L, 7L, Instant.now(), Clock.systemUTC()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.get(91L, "8", "STUDENT"));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void studentCanReadTheirOwnSession() {
        when(service.get(91L)).thenReturn(
                new ExamSession(3L, 7L, Instant.now(), Clock.systemUTC()));

        Dtos.SessionResponse response = controller.get(91L, "7", "STUDENT");

        assertEquals(7L, response.studentId());
    }

    @Test
    void teacherCanReadAnyStudentsSession() {
        when(service.get(91L)).thenReturn(
                new ExamSession(3L, 7L, Instant.now(), Clock.systemUTC()));

        Dtos.SessionResponse response = controller.get(91L, "23", "TEACHER");

        assertEquals(7L, response.studentId());
    }
}
