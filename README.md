# Online Exam Platform

A distributed, full-stack examination platform that enables teachers to create, schedule, and manage exams while allowing students to take timed assessments and receive automatically graded results.

The platform is built using a **Spring Boot microservices architecture**, asynchronous communication with **RabbitMQ**, containerization with **Docker**, and a desktop application developed with **JavaFX**.

---

## Table of Contents

1. [Overview](#overview)
2. [Key Features](#key-features)
3. [System Architecture](#system-architecture)
4. [Technology Stack](#technology-stack)
5. [Project Structure](#project-structure)
6. [Getting Started](#getting-started)
7. [Running the Application](#running-the-application)
8. [Application Workflow](#application-workflow)
9. [API Reference](#api-reference)
10. [Testing](#testing)
11. [Configuration](#configuration)
12. [Known Limitations](#known-limitations)

---

## 1. Overview

The Online Exam Platform is designed to simplify and automate the examination process within an educational environment.

The system follows a **microservices architecture**, where each service is responsible for a specific business capability. This separation improves modularity, maintainability, scalability, and independent deployment.

The platform supports three main user roles:

- **Students:** Authenticate, access available exams, answer questions, save their progress, submit examinations, and consult their results.
- **Teachers:** Manage question banks, create examinations, configure exam parameters, schedule assessments, and consult student results.
- **Administrators:** Manage user accounts and assign appropriate roles.

One of the main design objectives is to decouple examination submission from result calculation. Once a student submits an examination, the Exam Service publishes an event to RabbitMQ. The Grading Service processes this event asynchronously and generates the corresponding result.

This allows the examination workflow to remain independent of the grading process.

---

## 2. Key Features

### Student Features

- **Authentication:** Secure login using role-based authentication.
- **Timed Examinations:** Countdown timer with server-side deadline enforcement.
- **Automatic Answer Saving:** Student answers are periodically saved.
- **Session Management:** Start or resume an examination session.
- **Question Navigation:** Navigate between questions and track examination progress.
- **Exam Submission:** Submit completed examinations for automatic grading.
- **Result Consultation:** Retrieve the final score and detailed grading information.
- **Scheduled Examinations:** Display examinations according to their availability window.

### Teacher Features

- **Question Bank Management:** Create and manage questions.
- **Multiple Question Types:** Support for multiple-choice, true/false, and numerical questions.
- **Exam Creation:** Build examinations by selecting questions manually.
- **Random Exam Generation:** Generate examinations using difficulty-based question selection.
- **Exam Scheduling:** Configure examination start and end dates.
- **Results Dashboard:** Consult student scores and examination statistics.
- **CSV Export:** Export examination results for further analysis.

### Administrator Features

- **User Management:** Create student and teacher accounts.
- **Role Assignment:** Assign appropriate roles to users.
- **Access Control:** Restrict functionalities according to user permissions.

### Technical Features

- **Microservices Architecture:** Independent services with clearly defined responsibilities.
- **API Gateway:** Centralized entry point for client requests.
- **JWT Authentication:** Token-based authentication and authorization.
- **Asynchronous Communication:** RabbitMQ-based event-driven grading.
- **Database Separation:** Dedicated databases for individual services.
- **Containerization:** Docker and Docker Compose for deployment.
- **Automated Testing:** Unit and integration tests following a Test-Driven Development (TDD) approach.

---

## 3. System Architecture

The application follows a distributed microservices architecture.

The JavaFX desktop client communicates with the backend through a centralized API Gateway. The gateway routes incoming requests to the appropriate microservice.

### Architecture Diagram

```mermaid
flowchart TD
    Client["JavaFX Desktop Client"]

    Gateway["API Gateway<br/>Port 8080"]

    subgraph Services["Backend Microservices"]
        User["User Service<br/>PostgreSQL"]
        Question["Question Service<br/>PostgreSQL"]
        Exam["Exam Service<br/>MySQL"]
        Grading["Grading Service<br/>PostgreSQL"]
    end

    RabbitMQ["RabbitMQ<br/>Message Broker"]

    Client -->|"HTTP / JWT"| Gateway

    Gateway --> User
    Gateway --> Question
    Gateway --> Exam
    Gateway --> Grading

    Exam -.->|"Exam Submitted Event"| RabbitMQ
    RabbitMQ -.->|"Asynchronous Event"| Grading
```

### Microservices Responsibilities

| Service | Responsibility | Database |
|---|---|---|
| API Gateway | Request routing and JWT validation | None |
| User Service | Authentication and account management | PostgreSQL |
| Question Service | Question bank management | PostgreSQL |
| Exam Service | Exam creation, scheduling, sessions, and answers | MySQL |
| Grading Service | Automatic grading and result management | PostgreSQL |

### Communication Mechanisms

The platform uses two communication mechanisms:

**1. Synchronous Communication (REST)**

REST APIs are used for direct request-response interactions between the client, gateway, and backend services.

**2. Asynchronous Communication (RabbitMQ)**

RabbitMQ handles examination submission events.

When a student submits an examination:

1. The Exam Service receives the submission.
2. The submission is published as an event to RabbitMQ.
3. The Grading Service consumes the event.
4. The submitted answers are evaluated.
5. The calculated result is stored in the grading database.
6. The client can retrieve the result through the API.

This approach decouples examination submission from grading and prevents the student from having to wait for the grading process to finish before the submission is accepted.

---

## 4. Technology Stack

| Layer | Technologies |
|---|---|
| Programming Language | Java |
| Backend Framework | Spring Boot |
| API Gateway | Spring Cloud Gateway |
| Security | Spring Security, JWT |
| Inter-service Messaging | RabbitMQ |
| Databases | MySQL, PostgreSQL |
| Frontend | JavaFX |
| Build Tool | Maven |
| Containerization | Docker, Docker Compose |
| Testing | JUnit, Mockito |
| Architecture | Microservices |
| Development Methodology | Test-Driven Development (TDD) |
| Version Control | Git, GitHub |

---

## 5. Project Structure

The repository is organized into independent backend services and a JavaFX desktop client.

```text
Online-Exam-Platform/
│
├── api-gateway/
│   └── Spring Cloud Gateway configuration
│
├── user-service/
│   └── User management and authentication
│
├── question-service/
│   └── Question bank management
│
├── exam-service/
│   └── Exam creation and session management
│
├── grading-service/
│   └── Automatic grading and result management
│
├── client-fx/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── clientfx/
│   │   │   │       ├── api/
│   │   │   │       ├── model/
│   │   │   │       ├── logic/
│   │   │   │       └── ui/
│   │   │   │
│   │   │   └── resources/
│   │   │       └── style.css
│   │   │
│   │   └── test/
│   │
│   └── pom.xml
│
├── docker-compose.yml
│
└── README.md
```

### JavaFX Client Organization

The desktop application follows a modular organization:

- **api:** Handles HTTP communication with the backend.
- **model:** Contains the application's data models.
- **logic:** Implements client-side logic, including timers and answer buffering.
- **ui:** Contains the JavaFX interfaces and navigation between application screens.

---

## 6. Getting Started

### Prerequisites

Before running the application, make sure you have installed:

- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- Java 17 or later
- Git
- Maven (optional, since Maven Wrapper is provided)

Make sure Docker Desktop is running before starting the backend.

### Clone the Repository

```bash
git clone <YOUR_REPOSITORY_URL>
cd Online-Exam-Platform
```

### Configure the JWT Secret

The API Gateway requires a shared secret to validate signed JWT tokens.

The secret must contain at least 32 bytes and must match the secret used by the token issuer.

**Windows PowerShell:**

```powershell
$env:GATEWAY_JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes-long"
```

**Linux / macOS:**

```bash
export GATEWAY_JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes-long"
```

Do not commit production secrets or credentials to the repository.

---

## 7. Running the Application

### 7.1 Start the Backend Services

The backend services and their dependencies are configured through Docker Compose.

From the project root, execute:

```bash
docker compose up -d --build
```

This command builds the necessary images and starts the containers in detached mode.

To check the status of the containers:

```bash
docker compose ps
```

To inspect the logs:

```bash
docker compose logs -f
```

To stop the backend:

```bash
docker compose down
```

The API Gateway is exposed on:

```text
http://localhost:8080
```

Other backend services communicate through the internal Docker network.

### 7.2 Start the JavaFX Desktop Client

Open another terminal and navigate to the client directory:

```bash
cd client-fx
```

Run the application using Maven Wrapper.

**Windows:**

```powershell
.\mvnw.cmd javafx:run
```

**Linux / macOS:**

```bash
./mvnw javafx:run
```

The JavaFX desktop application should now launch and connect to the backend through the API Gateway.

---

## 8. Application Workflow

The platform supports the complete examination lifecycle.

### Teacher Workflow

1. Log in using a teacher account.
2. Access the question bank.
3. Create questions with their corresponding answers and difficulty levels.
4. Create a new examination.
5. Select questions manually or generate an examination using difficulty quotas.
6. Configure the examination duration and availability dates.
7. Publish the examination.
8. Consult student results after grading.
9. Export examination results as CSV.

### Student Workflow

1. Log in using a student account.
2. Access the list of available examinations.
3. Select an examination.
4. Start a new session or resume an existing one.
5. Answer the questions.
6. Observe the countdown timer and automatic answer saving.
7. Submit the examination.
8. Wait for asynchronous grading.
9. Retrieve the final result and score breakdown.

### Grading Workflow

The grading process is independent of the examination submission process.

After submission, the Exam Service communicates with RabbitMQ, which forwards the examination event to the Grading Service.

The Grading Service evaluates the submitted answers and stores the results.

The student can then retrieve the result using:

```http
GET /api/results/{sessionId}
```

If grading has not finished, the endpoint returns HTTP `404 Not Found`, indicating that the result is not available yet.

---

## 9. API Reference

All backend requests are routed through the API Gateway.

Base URL:

```text
http://localhost:8080
```

### Public Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/health` | Check gateway availability |
| POST | `/api/users/auth/login` | Authenticate a user |

### Authenticated Endpoints

Authenticated requests must include a valid JWT:

```http
Authorization: Bearer <token>
```

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users/register` | Register a new student or teacher |
| GET | `/api/questions` | Retrieve all questions |
| POST | `/api/questions` | Create a new question |
| GET | `/api/exams` | Retrieve available examinations |
| GET | `/api/exams/{id}` | Retrieve an examination |
| POST | `/api/exams` | Create a new examination |
| POST | `/api/exams/{id}/publish` | Publish an examination |
| POST | `/api/exams/sessions` | Start or resume an examination session |
| PUT | `/api/exams/sessions/{sessionId}/answers/{questionId}` | Save an answer |
| POST | `/api/exams/sessions/{sessionId}/submit` | Submit an examination |
| GET | `/api/results/{sessionId}` | Retrieve a graded result |
| GET | `/api/results?examId={id}` | Retrieve examination results |
| GET | `/api/results/exams/{id}/export.csv` | Export results as CSV |

### JWT Claims

The gateway validates JWT tokens using the following claims:

| Claim | Description |
|---|---|
| `sub` or `userId` | Authenticated user's identifier |
| `role` | User role: `STUDENT`, `TEACHER`, or `ADMIN` |
| `exp` | Token expiration timestamp |

---

## 10. Testing

The project follows a **Test-Driven Development (TDD)** approach.

The development process consists of writing tests before implementing the corresponding business logic.

The objective is to ensure that the application's critical business rules behave correctly and that modifications do not introduce regressions.

### Main Testing Areas

**1. Examination Management**

- Examination creation and configuration.
- Session initialization and resumption.
- Answer submission.
- Deadline enforcement.

**2. Grading**

- Multiple-choice answer evaluation.
- True/false answer evaluation.
- Numerical answer evaluation with tolerance.
- Partial-credit calculations.
- Result persistence and retrieval.

**3. Random Examination Generation**

- Question selection according to difficulty quotas.
- Deterministic selection using a seed.
- Validation of generated examinations.

**4. Result Management**

- Successful result retrieval.
- Handling unavailable results.
- Handling unknown session identifiers.
- CSV result export.

### Running Backend Tests

From an individual service directory:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```

### Running JavaFX Client Tests

```bash
cd client-fx
```

```bash
.\mvnw.cmd test
```

---

## 11. Configuration

The following configuration values are used by the application.

| Variable / Property | Purpose | Requirement |
|---|---|---|
| `GATEWAY_JWT_SECRET` | Shared JWT signing and validation secret | Required |
| `gateway.url` | Backend gateway URL used by the JavaFX client | Optional |
| `exam.url` | Exam Service URL override | Optional |
| `grading.url` | Grading Service URL override | Optional |
| `question.url` | Question Service URL override | Optional |

By default, the JavaFX client communicates with the API Gateway.

To configure a different gateway URL:

```bash
./mvnw javafx:run -Dgateway.url=http://my-server:8080
```

---

## 12. Known Limitations

The current version implements the main examination workflow and the core requirements of the project.

Some features and improvements remain possible:

- **Student Groups:** Group-based examination assignment and scheduling can be added in a future version.
- **Authentication Integration:** A fully integrated token-issuance flow between the User Service and API Gateway can be further developed.
- **Token Refresh:** Refresh-token support would improve the authentication experience for long examination sessions.
- **Client Availability:** The current frontend is a desktop application developed with JavaFX. Web and mobile clients are not included.
- **Advanced Monitoring:** Centralized logging, distributed tracing, and monitoring can be added to improve observability across microservices.

---

## Conclusion

The Online Exam Platform demonstrates the application of modern software engineering principles in the development of a distributed examination system.

By combining microservices, REST APIs, asynchronous messaging, relational databases, automated testing, and a JavaFX desktop interface, the project provides a modular solution for managing examinations from creation to automatic grading.

The architecture also demonstrates the importance of service separation, asynchronous processing, and independent business responsibilities when designing scalable distributed applications.

---

**Technologies:** Java · Spring Boot · RabbitMQ · MySQL · PostgreSQL · JavaFX · Docker · Maven