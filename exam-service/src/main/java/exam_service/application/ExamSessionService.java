package exam_service.application;

import exam_service.domain.Exam;
import exam_service.domain.ExamSession;
import exam_service.domain.ExamSessionFactory;
import exam_service.domain.ExamSubmittedEvent;
import exam_service.domain.SessionNotFoundException;
import exam_service.domain.ExamNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ExamSessionService {
    private final ExamRepository exams;
    private final ExamSessionRepository sessions;
    private final ExamSessionFactory factory;
    private final ExamEventPublisher publisher;

    public ExamSessionService(ExamRepository exams, ExamSessionRepository sessions,
                              ExamSessionFactory factory, ExamEventPublisher publisher) {
        this.exams = exams;
        this.sessions = sessions;
        this.factory = factory;
        this.publisher = publisher;
    }

    /** Démarre une session, ou renvoie celle qui existe déjà (reprise après fermeture du client). */
    public ExamSession start(Long examId, long studentId) {
        return sessions.findByExamIdAndStudentId(examId, studentId).orElseGet(() -> {
            Exam exam = exams.findById(examId)
                    .orElseThrow(() -> new ExamNotFoundException("Exam not found: " + examId));
            return sessions.save(factory.create(exam, studentId));
        });
    }

    public ExamSession get(Long sessionId) {
        return sessions.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }

    public void saveAnswer(Long sessionId, long questionId, String value) {
        ExamSession session = get(sessionId);
        session.saveAnswer(questionId, value);
        sessions.save(session);
    }

    public void submit(Long sessionId) {
        ExamSession session = get(sessionId);
        if (session.submit()) {                 // false si déjà soumise : pas de second événement
            sessions.save(session);
            publisher.publish(toEvent(session));
        }
    }

    /** Soumission automatique des sessions dont l'heure limite est passée. */
    public void submitExpired() {
        for (ExamSession session : sessions.findInProgress()) {
            if (session.submitIfExpired()) {
                sessions.save(session);
                publisher.publish(toEvent(session));
            }
        }
    }

    private ExamSubmittedEvent toEvent(ExamSession s) {
        return new ExamSubmittedEvent(s.getId(), s.getExamId(), s.getStudentId(), s.getAnswers());
    }
}