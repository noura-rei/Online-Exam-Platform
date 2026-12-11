package grading_service.web;

import grading_service.application.ResultRepository;
import grading_service.domain.GradingResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/results")
public class ResultController {

    private final ResultRepository results;

    public ResultController(ResultRepository results) {
        this.results = results;
    }

    @GetMapping("/{sessionId}")
    public ResultResponse get(
            @PathVariable long sessionId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role) {
        GradingResult result = results.findBySessionId(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Result not available yet"));
        if ("STUDENT".equals(role) && !Long.toString(result.studentId()).equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Result not found");
        }
        if (!"STUDENT".equals(role) && !"TEACHER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported role");
        }
        return ResultResponse.from(result);
    }

    @GetMapping
    public List<ResultResponse> listByExam(
            @RequestParam long examId,
            @RequestHeader("X-User-Role") String role) {
        requireTeacher(role);
        return results.findAllByExamId(examId).stream()
                .map(ResultResponse::from)
                .toList();
    }

    @GetMapping(value = "/exams/{examId}/export.csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv(
            @PathVariable long examId,
            @RequestHeader("X-User-Role") String role) {
        requireTeacher(role);
        List<GradingResult> examResults = results.findAllByExamId(examId);
        StringBuilder csv = new StringBuilder("session_id,exam_id,student_id,total_score,max_score,percentage\n");
        for (GradingResult r : examResults) {
            double pct = r.maxScore() > 0 ? (100.0 * r.totalScore() / r.maxScore()) : 0.0;
            csv.append(String.format(Locale.ROOT, "%d,%d,%d,%.2f,%.2f,%.2f%n",
                    r.sessionId(), r.examId(), r.studentId(), r.totalScore(), r.maxScore(), pct));
        }
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"exam-" + examId + "-results.csv\"")
                .body(csv.toString());
    }

    private void requireTeacher(String role) {
        if (!"TEACHER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Teacher role required");
        }
    }
}