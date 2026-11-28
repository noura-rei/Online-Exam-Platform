package exam_service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sessions")
public class SessionController {
    private final ExamSessionService service;

    public SessionController(ExamSessionService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<SessionResponse> start(@RequestBody StartSessionRequest req) {
        var session = service.start(req.examId(), req.studentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(SessionResponse.from(session));
    }

    @GetMapping("/{id}")
    public SessionResponse get(@PathVariable Long id) {            // utile pour reprendre après fermeture
        return SessionResponse.from(service.get(id));
    }

    @PutMapping("/{id}/answers/{questionId}")
    public ResponseEntity<Void> saveAnswer(@PathVariable Long id, @PathVariable long questionId,
                                           @RequestBody AnswerRequest req) {
        service.saveAnswer(id, questionId, req.value());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Void> submit(@PathVariable Long id) {
        service.submit(id);
        return ResponseEntity.accepted().build();
    }
}