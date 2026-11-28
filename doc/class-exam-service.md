```mermaid
classDiagram
    direction LR

    class ExamController {
        +startSession(examId, studentId)
        +saveAnswer(sessionId, questionId, value)
        +submit(sessionId)
    }

    class ExamSessionService {
        -Clock clock
        +start(examId, studentId) ExamSession
        +saveAnswer(sessionId, questionId, value)
        +submit(sessionId)
    }

    class Exam {
        -Long id
        -String title
        -Instant startTime
        -Instant endTime
        -int durationMinutes
        -ExamStatus status
    }

    class ExamSession {
        -Long id
        -Long examId
        -Long studentId
        -Instant deadline
        -Clock clock
        -Map~Long, String~ answers
        -SessionStatus status
        +saveAnswer(questionId, value)
        +getAnswers() Map
    }

    class ExamStatus {
        <<enumeration>>
        DRAFT
        PUBLISHED
        OPEN
        CLOSED
    }

    class SessionStatus {
        <<enumeration>>
        IN_PROGRESS
        SUBMITTED
        GRADED
    }

    class DeadlinePassedException

    class ExamSessionRepository {
        <<interface>>
        +save(session)
        +findById(id)
    }

    class ExamEventPublisher {
        <<interface>>
        +publish(ExamSubmittedEvent)
    }

    class RabbitExamEventPublisher

    class ExamSubmittedEvent {
        +Long sessionId
        +Long examId
        +Long studentId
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
