package exam_service.domain;



import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class ExamSession {
    private Long id;
    private final Long examId;
    private final long studentId;
    private final Instant deadline;
    private final Clock clock;
    private final Map<Long, String> answers = new LinkedHashMap<>();
    private SessionState state = new InProgressState();

    public ExamSession(Instant deadline, Clock clock) {          // gardé pour tes tests existants
        this(null, 0L, deadline, clock);
    }

    public ExamSession(Long examId, long studentId, Instant deadline, Clock clock) {
        this.examId = examId;
        this.studentId = studentId;
        this.deadline = deadline;
        this.clock = clock;
    }

    public synchronized void saveAnswer(long questionId, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("answer must not be empty");
        }
        state.saveAnswer(this, questionId, value);
    }

    public synchronized boolean submit() { return state.submit(this); }

    public synchronized boolean submitIfExpired() { return isExpired() && submit(); }

    public synchronized boolean markGraded() { return state.markGraded(this); }

    public boolean isExpired() { return clock.instant().isAfter(deadline); }

    public synchronized Map<Long, String> getAnswers() { return Map.copyOf(answers); }

    public SessionStatus getStatus() { return state.status(); }

    public void assignId(Long id) {
        if (this.id != null) throw new IllegalStateException("Id already assigned");
        this.id = id;
    }

    public Long getId() { return id; }
    public Long getExamId() { return examId; }
    public long getStudentId() { return studentId; }
    public Instant getDeadline() { return deadline; }

    public static ExamSession rehydrate(Long id, Long examId, long studentId, Instant deadline,
                                        Clock clock, SessionStatus status, Map<Long, String> savedAnswers) {
        ExamSession session = new ExamSession(examId, studentId, deadline, clock);
        if (id != null) {
            session.assignId(id);
        }
        if (savedAnswers != null) {
            session.answers.putAll(savedAnswers);
        }
        session.state = switch (status) {
            case IN_PROGRESS -> new InProgressState();
            case SUBMITTED -> new SubmittedState();
            case GRADED -> new GradedState();
        };
        return session;
    }
    // réservées aux états (même package)
    void putAnswer(long questionId, String value) { answers.put(questionId, value); }
    void changeState(SessionState newState) { this.state = newState; }
}