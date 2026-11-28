package exam_service.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiredSessionSweeper {
    private final ExamSessionService service;

    public ExpiredSessionSweeper(ExamSessionService service) { this.service = service; }

    @Scheduled(fixedDelay = 5000)          // toutes les 5 secondes
    public void run() { service.submitExpired(); }
}
