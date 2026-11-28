# User Service - Class Diagram

```mermaid
classDiagram
    namespace Entity {
        class User {
            -Long id
            -String firstName
            -String lastName
            -String email
            -String passwordHash
            -Role role
            -boolean enabled
            -LocalDateTime createdAt
            -LocalDateTime updatedAt
            +getId() Long
            +getEmail() String
            +getRole() Role
            +updateProfile(firstName, lastName) void
            +changePassword(passwordHash) void
            +enable() void
            +disable() void
        }
        class Role {
            <<enumeration>>
            STUDENT
            TEACHER
        }
    }

    namespace DTO {
        class RegisterRequest {
            -String firstName
            -String lastName
            -String email
            -String password
        }
        class LoginRequest {
            -String email
            -String password
        }
        class UserResponse {
            -Long id
            -String firstName
            -String lastName
            -String email
            -Role role
            -boolean enabled
        }
        class LoginResponse {
            -String accessToken
            -String tokenType
            -UserResponse user
        }
        class UpdateProfileRequest {
            -String firstName
            -String lastName
        }
    }

    namespace Repository {
        class UserRepository {
            <<interface>>
            +findByEmail(email) Optional~User~
            +existsByEmail(email) boolean
            +findById(id) Optional~User~
            +save(user) User
        }
    }

    namespace Service {
        class UserService {
            -UserRepository userRepository
            -PasswordEncoder passwordEncoder
            -JwtService jwtService
            +register(request) UserResponse
            +authenticate(request) LoginResponse
            +getUserById(id) UserResponse
            +getUserByEmail(email) UserResponse
            +updateProfile(id, request) UserResponse
        }
        class JwtService {
            +generateToken(user) String
            +validateToken(token) boolean
            +extractUserId(token) Long
            +extractRole(token) Role
        }
        class PasswordEncoder {
            <<interface>>
            +encode(rawPassword) String
            +matches(rawPassword, encodedPassword) boolean
        }
    }

    namespace Controller {
        class AuthController {
            -UserService userService
            +register(request) ResponseEntity
            +login(request) ResponseEntity
        }
        class UserController {
            -UserService userService
            +getCurrentUser() ResponseEntity
            +getUserById(id) ResponseEntity
            +updateProfile(request) ResponseEntity
        }
    }

    %% Relationships
    User --> Role : role
    UserRepository ..> User : manages
    UserService --> UserRepository : uses
    UserService --> PasswordEncoder : uses
    UserService --> JwtService : uses

    AuthController --> UserService : uses
    UserController --> UserService : uses

    AuthController ..> RegisterRequest
    AuthController ..> LoginRequest
    AuthController ..> LoginResponse

    UserController ..> UserResponse
    UserController ..> UpdateProfileRequest

    UserService ..> UserResponse
    UserService ..> LoginResponse

    %% Notes
    note for User "email must be unique\npasswordHash stores a BCrypt hash\nrole cannot be changed by the user"
    note for RegisterRequest "Public registration creates\nSTUDENT accounts only.\nNo role field in the request."
