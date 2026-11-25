```mermaid
classDiagram
    namespace Entity {
        class Exam {
            -Long id
            -String title
            -Instant deadline
            -List~Question~ questions
            +isExpired(Instant now) boolean
        }

        class Question {
            -Long id
            -String text
            -int points
            -Exam exam
        }

        class Answer {
            -Long id
            -String studentId
            -String content
            -Instant submittedAt
            -Question question
        }
    }

    namespace DTO {
        class AnswerRequest {
            -String studentId
            -String content
        }
    }

    namespace Repository {
        class ExamRepository {
            <<interface>>
            +findById(Long id) Optional~Exam~
        }
        class AnswerRepository {
            <<interface>>
            +save(Answer answer) Answer
        }
    }

    namespace Service {
        class QuestionService {
            -ExamRepository examRepository
            -AnswerRepository answerRepository
            -Clock clock
            +submitAnswer(Long examId, Long questionId, AnswerRequest request) Answer
        }
    }

    namespace Controller {
        class QuestionController {
            -QuestionService questionService
            +submitAnswer(Long examId, Long questionId, AnswerRequest request) ResponseEntity
        }
    }

    %% Relationships must be outside the namespaces!
    Exam "1" *-- "*" Question : contains
    Question "1" *-- "*" Answer : receives
    
    QuestionService --> ExamRepository : uses
    QuestionService --> AnswerRepository : uses
    QuestionController --> QuestionService : uses
    
    QuestionService ..> Exam : validates deadline
    QuestionService ..> Answer : creates
    QuestionController ..> AnswerRequest : receives
