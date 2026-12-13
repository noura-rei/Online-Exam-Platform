package exam_service.web;

import exam_service.application.ExamService;
import exam_service.domain.Exam;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/exams")
public class ExamController {
    private final ExamService service;

    public ExamController(ExamService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Dtos.ExamResponse> create(@RequestBody Dtos.CreateExamRequest req) {
        Exam exam = Exam.builder()
                .title(req.title())
                .startTime(req.startTime())
                .endTime(req.endTime())
                .durationMinutes(req.durationMinutes())
                .questionIds(req.questionIds())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(Dtos.ExamResponse.from(service.create(exam)));
    }

    @PostMapping("/{id}/publish")
    public Dtos.ExamResponse publish(@PathVariable Long id) {
        return Dtos.ExamResponse.from(service.publish(id));
    }

    @GetMapping("/{id}")
    public Dtos.ExamResponse get(@PathVariable Long id) {
        return Dtos.ExamResponse.from(service.get(id));
    }
    @GetMapping
    public List<Dtos.ExamResponse> list() {
        return service.list().stream()
                .map(Dtos.ExamResponse::from)
                .toList();
    }
}