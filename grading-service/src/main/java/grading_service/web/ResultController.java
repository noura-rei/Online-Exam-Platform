// ResultController.java
package grading_service.web;

import grading_service.application.ResultRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/results")
public class ResultController {

    private final ResultRepository results;

    public ResultController(ResultRepository results) {
        this.results = results;
    }

    @GetMapping("/{sessionId}")
    public ResultResponse get(@PathVariable long sessionId) {
        return results.findBySessionId(sessionId)
                .map(ResultResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Result not available yet"));
    }
}