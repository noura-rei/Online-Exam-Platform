
---

### 2. Sequence Diagram (Validated)
Your sequence diagram was actually correct, but just in case, here is the clean version to ensure it renders smoothly:

```markdown
```mermaid
sequenceDiagram
    autonumber
    actor Client as JavaFX Client
    participant Controller as QuestionController
    participant Service as QuestionService
    participant ExamRepo as ExamRepository
    participant AnswerRepo as AnswerRepository
    participant DB as PostgreSQL

    Client->>Controller: POST /api/exams/{examId}/questions/{qId}/answers
    activate Controller
    
    Controller->>Service: submitAnswer(examId, qId, request)
    activate Service
    
    Service->>ExamRepo: findById(examId)
    activate ExamRepo
    ExamRepo->>DB: SELECT * FROM exam WHERE id = ?
    DB-->>ExamRepo: Exam Data
    ExamRepo-->>Service: Optional<Exam>
    deactivate ExamRepo

    Note over Service: Time Rule Check (JUnit Step 4)
    Service->>Service: now = Instant.now(clock)
    Service->>Service: exam.isExpired(now)
    
    alt Deadline Passed (Expired)
        Service-->>Controller: throw DeadlineExceededException
        Controller-->>Client: HTTP 400 Bad Request (Deadline Passed)
    else Before Deadline (Valid)
        Service->>Service: new Answer(request.studentId, request.content, now)
        Service->>AnswerRepo: save(answer)
        activate AnswerRepo
        AnswerRepo->>DB: INSERT INTO answer ...
        DB-->>AnswerRepo: Success
        AnswerRepo-->>Service: Saved Answer
        deactivate AnswerRepo
        
        Service-->>Controller: Answer object
        Controller-->>Client: HTTP 201 Created (Answer JSON)
    end
    
    deactivate Service
    deactivate Controller
