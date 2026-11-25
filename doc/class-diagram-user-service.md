# User Service - Class Diagram

Here is the architecture of the User Service:

```plantuml
@startuml
title User Service - Class Diagram
skinparam classAttributeIconSize 0
skinparam packageStyle rectangle
skinparam shadowing false

package "Entity" {
    class User {
        - Long id
        - String firstName
        - String lastName
        - String email
        - String passwordHash
        - Role role
        - boolean enabled
        - LocalDateTime createdAt
        - LocalDateTime updatedAt
        --
        + getId(): Long
        + getEmail(): String
        + getRole(): Role
        + updateProfile(firstName, lastName): void
        + changePassword(passwordHash): void
        + enable(): void
        + disable(): void
    }

    enum Role {
        STUDENT
        TEACHER
    }

    User --> Role : role
}

package "DTO" {
    class RegisterRequest {
        - String firstName
        - String lastName
        - String email
        - String password
    }

    class LoginRequest {
        - String email
        - String password
    }

    class UserResponse {
        - Long id
        - String firstName
        - String lastName
        - String email
        - Role role
        - boolean enabled
    }

    class LoginResponse {
        - String accessToken
        - String tokenType
        - UserResponse user
    }

    class UpdateProfileRequest {
        - String firstName
        - String lastName
    }
}

package "Repository" {
    interface UserRepository {
        + findByEmail(email): Optional<User>
        + existsByEmail(email): boolean
        + findById(id): Optional<User>
        + save(user): User
    }
}

package "Service" {
    class UserService {
        - UserRepository userRepository
        - PasswordEncoder passwordEncoder
        - JwtService jwtService
        --
        + register(request): UserResponse
        + authenticate(request): LoginResponse
        + getUserById(id): UserResponse
        + getUserByEmail(email): UserResponse
        + updateProfile(id, request): UserResponse
    }

    class JwtService {
        + generateToken(user): String
        + validateToken(token): boolean
        + extractUserId(token): Long
        + extractRole(token): Role
    }

    interface PasswordEncoder {
        + encode(rawPassword): String
        + matches(rawPassword, encodedPassword): boolean
    }
}

package "Controller" {
    class AuthController {
        - UserService userService
        --
        + register(request): ResponseEntity
        + login(request): ResponseEntity
    }

    class UserController {
        - UserService userService
        --
        + getCurrentUser(): ResponseEntity
        + getUserById(id): ResponseEntity
        + updateProfile(request): ResponseEntity
    }
}

' Relationships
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

note right of User
  email must be unique
  passwordHash stores a BCrypt hash
  role cannot be changed by the user
end note

note right of RegisterRequest
  Public registration creates
  STUDENT accounts only.
  No role field in the request.
end note
@enduml
