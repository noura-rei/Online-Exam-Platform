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
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader) {
        long studentId = req.studentId();
        if (isStudent(roleHeader) && userIdHeader != null && !userIdHeader.isBlank()) {
            studentId = parseUserId(userIdHeader);
        }
        var session = service.start(req.examId(), studentId);
        return ResponseEntity.status(HttpStatus.CREATED).body(Dtos.SessionResponse.from(session));
    }

    @GetMapping("/{id}")
    public Dtos.SessionResponse get(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader) {
        ExamSession session = service.get(id);
        enforceOwnerIfStudent(session, userIdHeader, roleHeader);
        return Dtos.SessionResponse.from(session);
    }

    @PutMapping("/{id}/answers/{questionId}")
    public ResponseEntity<Void> saveAnswer(
            @PathVariable Long id,
            @PathVariable long questionId,
            @RequestBody Dtos.AnswerRequest req,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader) {
        ExamSession session = service.get(id);
        enforceOwnerIfStudent(session, userIdHeader, roleHeader);
        service.saveAnswer(id, questionId, req.value());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Void> submit(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader) {
        ExamSession session = service.get(id);
        enforceOwnerIfStudent(session, userIdHeader, roleHeader);
        service.submit(id);
        return ResponseEntity.accepted().build();
    }

    private boolean isStudent(String roleHeader) {
        return roleHeader != null && "STUDENT".equalsIgnoreCase(roleHeader.trim());
    }

    private long parseUserId(String userIdHeader) {
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid X-User-Id");
        }
    }

    private void enforceOwnerIfStudent(ExamSession session, String userIdHeader, String roleHeader) {
        if (isStudent(roleHeader) && userIdHeader != null && !userIdHeader.isBlank()) {
            long callerId = parseUserId(userIdHeader);
            if (session.getStudentId() != callerId) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Session belongs to another student");
            }
        }
    }
}