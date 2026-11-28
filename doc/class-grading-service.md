```mermaid
classDiagram
    direction LR

    class ExamSubmittedListener {
        +onMessage(ExamSubmittedEvent)
    }

    class GradingService {
        +grade(ExamSubmittedEvent) Result
    }

    class Grader {
        <<interface>>
        +grade(correctAnswer, studentAnswer) double
    }

    class TrueFalseGrader
    class MultipleChoiceGrader
    class NumericGrader {
        -double tolerance
    }

    class Result {
        -Long sessionId
        -double score
        -Instant gradedAt
    }

    class QuestionResult {
        -Long questionId
        -double points
    }

    class ResultRepository {
        <<interface>>
        +save(Result)
        +findBySessionId(id)
    }

    class ResultController {
        +getResult(sessionId)
    }

    ExamSubmittedListener --> GradingService
    GradingService --> Grader
    GradingService --> ResultRepository
    Grader <|.. TrueFalseGrader
    Grader <|.. MultipleChoiceGrader
    Grader <|.. NumericGrader
    Result "1" --> "*" QuestionResult
    ResultController --> ResultRepository
```
