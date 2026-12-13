# Class diagrams: exam-service

## 1. Domain layer

Business rules only: no Spring, no HTTP, no database. Time comes from an injected `Clock`.

```mermaid
classDiagram
    direction TB

    class Exam {
        -Long id
        -String title
        -Instant startTime
        -Instant endTime
        -int durationMinutes
        -List~Long~ questionIds
        -ExamStatus status
        +builder()$ ExamBuilder
        +publish() void
        +isOpenAt(now) boolean
        +assignId(id) void
    }

    class ExamBuilder {
        <<builder>>
        +title(title) ExamBuilder
        +startTime(start) ExamBuilder
        +endTime(end) ExamBuilder
        +durationMinutes(minutes) ExamBuilder
        +questionIds(ids) ExamBuilder
        +build() Exam
    }

    class ExamStatus {
        <<enumeration>>
        DRAFT
        PUBLISHED
    }

    class ExamSession {
        -Long id
        -Long examId
        -long studentId
        -Instant deadline
        -Clock clock
        -Map answers
        -SessionState state
        +saveAnswer(questionId, value) void
        +submit() boolean
        +submitIfExpired() boolean
        +markGraded() boolean
        +isExpired() boolean
        +getAnswers() Map
        +getStatus() SessionStatus
        ~putAnswer(questionId, value) void
        ~changeState(newState) void
    }

    class SessionStatus {
        <<enumeration>>
        IN_PROGRESS
        SUBMITTED
        GRADED
    }

    class SessionState {
        <<interface>>
        +status() SessionStatus
        +saveAnswer(session, questionId, value) void
        +submit(session) boolean
        +markGraded(session) boolean
    }

    class InProgressState
    class SubmittedState
    class GradedState

    class ExamSessionFactory {
        -Clock clock
        +create(exam, studentId) ExamSession
    }

    class Clock {
        <<java.time>>
    }

    class RuntimeException {
        <<java.lang>>
    }
    class DeadlinePassedException
    class SessionClosedException
    class ExamNotOpenException
    class ExamNotFoundException
    class SessionNotFoundException

    ExamBuilder ..> Exam : builds
    Exam --> ExamStatus
    ExamSession --> SessionStatus
    ExamSession --> SessionState : current state
    ExamSession --> Clock : reads the time
    ExamSessionFactory --> Clock
    ExamSessionFactory ..> Exam : checks isOpenAt
    ExamSessionFactory ..> ExamSession : creates

    SessionState <|.. InProgressState
    SessionState <|.. SubmittedState
    SessionState <|.. GradedState

    InProgressState ..> DeadlinePassedException : throws after deadline
    SubmittedState ..> SessionClosedException : throws on save
    GradedState ..> SessionClosedException : throws on save
    ExamSessionFactory ..> ExamNotOpenException : throws

    RuntimeException <|-- DeadlinePassedException
    RuntimeException <|-- SessionClosedException
    RuntimeException <|-- ExamNotOpenException
    RuntimeException <|-- ExamNotFoundException
    RuntimeException <|-- SessionNotFoundException
```

**Patterns:** Builder (`Exam`), Factory (`ExamSessionFactory`), State (`SessionState`).

## 2. Application, infrastructure and web layers

```mermaid
classDiagram
    direction LR

    %% ---------- web ----------
    class HealthController {
        +health() String
    }
    class ExamController {
        +create(request) ExamResponse
        +publish(id) ExamResponse
    }
    class SessionController {
        +start(request) SessionResponse
        +get(id) SessionResponse
        +saveAnswer(id, questionId, request) void
        +submit(id) void
    }
    class Dtos {
        <<records>>
        CreateExamRequest
        StartSessionRequest
        AnswerRequest
        ExamResponse
        SessionResponse
    }
    class ApiExceptionHandler {
        +conflict(e) 409
        +notFound(e) 404
        +badRequest(e) 400
    }

    %% ---------- application ----------
    class ExamService {
        +create(exam) Exam
        +publish(id) Exam
        +get(id) Exam
    }
    class ExamSessionService {
        +start(examId, studentId) ExamSession
        +get(sessionId) ExamSession
        +saveAnswer(sessionId, questionId, value) void
        +submit(sessionId) void
        +submitExpired() void
    }
    class ExpiredSessionSweeper {
        +run() void
    }
    class ExamRepository {
        <<interface>>
        +save(exam) Exam
        +findById(id) Optional
    }
    class ExamSessionRepository {
        <<interface>>
        +save(session) ExamSession
        +findById(id) Optional
        +findByExamIdAndStudentId(examId, studentId) Optional
        +findInProgress() List
    }
    class ExamEventPublisher {
        <<interface>>
        +publish(event) void
    }
    class ExamSubmittedEvent {
        <<record>>
        +Long sessionId
        +Long examId
        +long studentId
        +Map answers
    }

    %% ---------- infrastructure ----------
    class InMemoryExamRepository
    class InMemoryExamSessionRepository
    class LoggingExamEventPublisher {
        temporary
    }
    class RabbitExamEventPublisher {
        in progress
    }
    class AppConfig {
        +clock() Clock
        +examSessionFactory(clock) ExamSessionFactory
    }

    %% ---------- domain (see the domain diagram) ----------
    class Exam
    class ExamSession
    class ExamSessionFactory

    ExamController --> ExamService
    SessionController --> ExamSessionService
    ExamController ..> Dtos
    SessionController ..> Dtos
    ApiExceptionHandler ..> ExamController : translates domain exceptions

    ExamService --> ExamRepository
    ExamSessionService --> ExamRepository
    ExamSessionService --> ExamSessionRepository
    ExamSessionService --> ExamSessionFactory
    ExamSessionService --> ExamEventPublisher
    ExamSessionService ..> ExamSubmittedEvent : builds on first submit
    ExpiredSessionSweeper --> ExamSessionService : every 5 seconds

    ExamRepository ..> Exam
    ExamSessionRepository ..> ExamSession

    ExamRepository <|.. InMemoryExamRepository
    ExamSessionRepository <|.. InMemoryExamSessionRepository
    ExamEventPublisher <|.. LoggingExamEventPublisher
    ExamEventPublisher <|.. RabbitExamEventPublisher
    AppConfig ..> ExamSessionFactory : declares the bean
```

**Principles shown:** dependencies point inwards (controllers depend on services, services depend on interfaces); infrastructure implements the interfaces defined by the application layer (ports and adapters); the in-memory repositories will be replaced by MySQL repositories without changing `ExamSessionService`.
        +Map~Long, String~ answers
    }

    ExamController --> ExamSessionService
    ExamSessionService --> ExamSessionRepository
    ExamSessionService --> ExamEventPublisher
    ExamSessionService ..> ExamSession : creates
    ExamEventPublisher <|.. RabbitExamEventPublisher
    ExamSession ..> DeadlinePassedException : throws
    ExamSession --> SessionStatus
    Exam --> ExamStatus
    Exam "1" --> "*" ExamSession : examId
    ExamSessionService ..> ExamSubmittedEvent : builds
```
