package exam_service.web;

import exam_service.application.ExamSessionService;
import exam_service.domain.ExamSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/sessions")
public class SessionController {
    private final ExamSessionService service;

    public SessionController(ExamSessionService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Dtos.SessionResponse> start(
            @RequestBody Dtos.StartSessionRequest req,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role) {
        requireKnownRole(role);
        long studentId = "STUDENT".equals(role) ? parseStudentId(userId) : req.studentId();
        var session = service.start(req.examId(), studentId);
        return ResponseEntity.status(HttpStatus.CREATED).body(Dtos.SessionResponse.from(session));
    }

    @GetMapping("/{id}")
    public Dtos.SessionResponse get(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role) {
        ExamSession session = service.get(id);
        requireOwner(session, userId, role);
        return Dtos.SessionResponse.from(session);
    }

    @PutMapping("/{id}/answers/{questionId}")
    public ResponseEntity<Void> saveAnswer(
            @PathVariable Long id,
            @PathVariable long questionId,
            @RequestBody Dtos.AnswerRequest req,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role) {
        requireOwner(service.get(id), userId, role);
        service.saveAnswer(id, questionId, req.value());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Void> submit(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role) {
        requireOwner(service.get(id), userId, role);
        service.submit(id);
        return ResponseEntity.accepted().build();
    }

    private static void requireOwner(ExamSession session, String userId, String role) {
        requireKnownRole(role);
        if ("STUDENT".equals(role)
                && !Long.toString(session.getStudentId()).equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
        }
    }

    private static void requireKnownRole(String role) {
        if (!"STUDENT".equals(role) && !"TEACHER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported role");
        }
    }

    private static long parseStudentId(String userId) {
        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid student identity");
        }
    }
}