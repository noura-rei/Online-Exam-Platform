```mermaid
classDiagram
    %% Service Boundaries indicated conceptually
    namespace UserService {
        class User {
            +Long id
            +String email
            +String passwordHash
            +Role role
            +String firstName
            +String lastName
        }
        class UserGroup {
            +Long id
            +String name
            +Set~User~ members
        }
        class Role <<enumeration>> {
            ADMIN
            TEACHER
            STUDENT
        }
    }

    namespace QuestionService {
        class Question {
            +Long id
            +String content
            +QuestionType type
            +QuestionDifficulty difficulty
            +List~Option~ options
            +String answerKey
            +String tag
        }
        class Option {
            +Long id
            +String content
            +boolean isCorrect
            +int sequence
        }
        class QuestionType <<enumeration>> {
            MULTIPLE_CHOICE
            TRUE_FALSE
            SHORT_NUMERIC
            MULTI_SELECT
        }
        class QuestionDifficulty <<enumeration>> {
            EASY
            MEDIUM
            HARD
        }
    }

    namespace ExamService {
        class Exam {
            +Long id
            +String title
            +String description
            +Duration duration
            +LocalDateTime openingTime
            +LocalDateTime closingTime
            +ExamStatus status
            +List~Long~ questionIds
            +String constraintsText
        }

        class ExamSession {
            +Long id
            +Long examId
            +Long studentId
            +LocalDateTime startTime
            +LocalDateTime deadline
            +Map~Long, String~ autosavedAnswers
            +SessionStatus status
            -SessionState currentState
            +start()
            +saveAnswer(questionId, answer)
            +submit()
            +forceSubmit()
        }

        %% State Pattern implied by file structure
        class SessionState <<interface>> {
            +submit()
            +forceSubmit()
        }
        class InProgressState
        class SubmittedState
        class GradedState

        class ExamStatus <<enumeration>> {
            DRAFT
            PUBLISHED
            ARCHIVED
        }
        class SessionStatus <<enumeration>> {
            IN_PROGRESS
            SUBMITTED
            GRADED
        }
    }

    namespace GradingService {
        %% ConsumedEvent mapped conceptually
        class SubmittedExam {
            +Long examSessionId
            +Long examId
            +Long studentId
            +Map~Long, String~ answers
        }

        class GradingResult {
            +Long id
            +Long examSessionId
            +Long studentId
            +double totalScore
            +double maxPossibleScore
            +List~QuestionResult~ questionResults
        }
        class QuestionResult {
            +Long questionId
            +String selectedAnswer
            +double scoreAwarded
        }

        %% Grader Strategy pattern identified
        class Grader <<interface>> {
            +grade(studentAnswer, answerKey)
        }
        class MultipleChoiceGrader
        class TrueFalseGrader
        class NumericGrader
        class MultiSelectGrader
    }

    %% Cross-Service Concept Dependencies (runtime references, not strictly compile-time)
    User "1" *-- "1" Role : has
    UserGroup "*" *-- "*" User : contains

    Question "1" *-- "1..*" Option : defines
    Question "1" -- "1" QuestionType : categorized by
    Question "1" -- "1" QuestionDifficulty : categorized by

    Exam -- "*" Question : conceptually references via Ids
    Exam -- "1" ExamStatus : has

    ExamSession -- Exam : based on
    ExamSession -- User : conceptually references StudentId
    ExamSession -- SessionStatus : has
    ExamSession "1" *-- "1" SessionState : behaves according to
    SessionState <|-- InProgressState : implements
    SessionState <|-- SubmittedState : implements
    SessionState <|-- GradedState : implements

    GradingResult -- ExamSession : references
    GradingResult "1" *-- "*" QuestionResult : contains

    Grader <|-- MultipleChoiceGrader : implements
    Grader <|-- TrueFalseGrader : implements
    Grader <|-- NumericGrader : implements
    Grader <|-- MultiSelectGrader : implements
    GradingService.application.GradingService ..> Grader : uses via Factory
```
