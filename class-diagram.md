```mermaid


   classDiagram
    class GatewayServiceApplication {
        +main(String[] args)
    }
    class GatewayConfig {
        +gatewayClock() Clock
    }
    class GatewayHealthController {
        +health() String
    }
    class GatewayController {
        -GatewayHttpClient httpClient
        -String userServiceUrl
        -String questionServiceUrl
        -String examServiceUrl
        -String gradingServiceUrl
        -boolean stripApiPrefix
        +forward(HttpServletRequest request, byte[] body) ResponseEntity~byte[]~
        -route(String path) Route
        -forwardedHeaders(HttpServletRequest request) HttpHeaders
    }
    class GatewayHttpClient {
        <<interface>>
        +forward(URI destination, HttpMethod method, HttpHeaders headers, byte[] body) ResponseEntity~byte[]~
    }
    class RestClientGatewayHttpClient {
        -RestClient restClient
        +forward(URI destination, HttpMethod method, HttpHeaders headers, byte[] body) ResponseEntity~byte[]~
    }
    class GatewaySecurityConfiguration {
        -GatewayAuthInterceptor authInterceptor
        +addInterceptors(InterceptorRegistry registry)
    }
    class GatewayAuthInterceptor {
        -JwtTokenVerifier tokenVerifier
        +preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) boolean
        -studentMayAccess(String method, String path) boolean
    }
    class JwtTokenVerifier {
        -ObjectMapper objectMapper
        -byte[] secret
        -Clock clock
        +verify(String token) VerifiedIdentity
    }
    class VerifiedIdentity {
        <<record>>
        +String userId
        +String role
    }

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
    class Role {
        <<enumeration>>
        ADMIN
        TEACHER
        STUDENT
    }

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
    class QuestionType {
        <<enumeration>>
        MULTIPLE_CHOICE
        TRUE_FALSE
        SHORT_NUMERIC
        MULTI_SELECT
    }
    class QuestionDifficulty {
        <<enumeration>>
        EASY
        MEDIUM
        HARD
    }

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
    class SessionState {
        <<interface>>
        +submit()
        +forceSubmit()
    }
    class InProgressState
    class SubmittedState
    class GradedState
    class ExamStatus {
        <<enumeration>>
        DRAFT
        PUBLISHED
        ARCHIVED
    }
    class SessionStatus {
        <<enumeration>>
        IN_PROGRESS
        SUBMITTED
        GRADED
    }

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
    class Grader {
        <<interface>>
        +grade(studentAnswer, answerKey)
    }
    class MultipleChoiceGrader
    class TrueFalseGrader
    class NumericGrader
    class MultiSelectGrader

    GatewaySecurityConfiguration --> GatewayAuthInterceptor : registers
    GatewayAuthInterceptor --> JwtTokenVerifier : verifies JWT
    JwtTokenVerifier ..> VerifiedIdentity : produces
    GatewayController --> GatewayHttpClient : forwards via
    GatewayHttpClient <|.. RestClientGatewayHttpClient : implements
    GatewayController ..> VerifiedIdentity : reads identity
    GatewayController ..> User : routes /api/users
    GatewayController ..> Question : routes /api/questions
    GatewayController ..> Exam : routes /api/exams
    GatewayController ..> GradingResult : routes /api/results

    User "1" *-- "1" Role : has role
    UserGroup "*" *-- "*" User : contains members

    Question "1" *-- "1..*" Option : defines
    Question "1" -- "1" QuestionType : type
    Question "1" -- "1" QuestionDifficulty : difficulty

    Exam -- "*" Question : references questionIds
    Exam -- "1" ExamStatus : status

    ExamSession -- Exam : based on
    ExamSession -- User : studentId ref
    ExamSession -- SessionStatus : status
    ExamSession "1" *-- "1" SessionState : state
    SessionState <|-- InProgressState : implements
    SessionState <|-- SubmittedState : implements
    SessionState <|-- GradedState : implements

    GradingResult -- ExamSession : references
    GradingResult "1" *-- "*" QuestionResult : contains

    Grader <|-- MultipleChoiceGrader : implements
    Grader <|-- TrueFalseGrader : implements
    Grader <|-- NumericGrader : implements
    Grader <|-- MultiSelectGrader : implements
```
