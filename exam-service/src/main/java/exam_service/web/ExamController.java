package exam_service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/exams")
public class ExamController {
    private final ExamService service;

    public ExamController(ExamService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<ExamResponse> create(@RequestBody CreateExamRequest req) {
        Exam exam = Exam.builder()
                .title(req.title())
                .startTime(req.startTime())
                .endTime(req.endTime())
                .durationMinutes(req.durationMinutes())
                .questionIds(req.questionIds())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(ExamResponse.from(service.create(exam)));
    }

    @PostMapping("/{id}/publish")
    public ExamResponse publish(@PathVariable Long id) {
        return ExamResponse.from(service.publish(id));
    }
}