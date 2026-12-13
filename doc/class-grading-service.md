# Class diagram: grading-service

Graders follow the **Strategy** pattern. A **Factory** selects the right grader from the question type.
Elements marked `<<planned>>` are not implemented yet.

```mermaid
classDiagram
    direction TB

    class QuestionType {
        <<enumeration>>
        TRUE_FALSE
        MULTIPLE_CHOICE
        MULTI_SELECT
        NUMERIC
    }

    class Grader {
        <<interface>>
        +grade(correctAnswer, studentAnswer) double
    }

    class TrueFalseGrader
    class MultipleChoiceGrader
    class MultiSelectGrader {
        -parse(value) Set
    }
    class NumericGrader {
        -BigDecimal tolerance
    }

    class GraderFactory {
        +forType(type, tolerance)$ Grader
    }

    class GradableQuestion {
        <<record>>
        +long questionId
        +QuestionType type
        +String correctAnswer
        +double points
        +double tolerance
    }

    class SubmittedExam {
        <<record>>
        +long sessionId
        +long examId
        +long studentId
        +Map answers
    }

    class QuestionResult {
        <<record>>
        +long questionId
        +double earnedPoints
        +double maxPoints
    }

    class GradingResult {
        <<record>>
        +long sessionId
        +long examId
        +long studentId
        +List~QuestionResult~ questionResults
        +totalScore() double
        +maxScore() double
    }

    class AnswerKeyProvider {
        <<interface>>
        +questionsForExam(examId) List
    }

    class GradingService {
        -AnswerKeyProvider keys
        +grade(exam) GradingResult
        -gradeQuestion(question, studentAnswer) QuestionResult
    }

    class ExamSubmittedListener {
        <<planned>>
        +onMessage(event) void
    }
    class HttpAnswerKeyProvider {
        <<planned>>
    }
    class ResultRepository {
        <<planned>>
        +save(result) void
        +findBySessionId(id) Optional
    }
    class ResultController {
        <<planned>>
        +getResult(sessionId) GradingResult
    }

    Grader <|.. TrueFalseGrader
    Grader <|.. MultipleChoiceGrader
    Grader <|.. MultiSelectGrader
    Grader <|.. NumericGrader

    GraderFactory ..> Grader : creates
    GraderFactory ..> QuestionType : switches on

    GradableQuestion --> QuestionType
    GradingResult "1" --> "*" QuestionResult

    GradingService --> AnswerKeyProvider
    GradingService --> GraderFactory
    GradingService ..> SubmittedExam : reads
    GradingService ..> GradableQuestion : grades
    GradingService ..> GradingResult : returns

    AnswerKeyProvider <|.. HttpAnswerKeyProvider
    ExamSubmittedListener ..> GradingService : calls
    ExamSubmittedListener ..> SubmittedExam : builds from the event
    ResultController --> ResultRepository
    GradingService ..> ResultRepository : will store
```

**Why `SubmittedExam` exists here:** services exchange messages, not shared classes. `exam-service` publishes `ExamSubmittedEvent`; this service maps it to its own `SubmittedExam`.    ResultController --> ResultRepository
```
