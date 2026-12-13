# Online Exam Platform

A distributed platform for online assessment, built with Java, Spring Boot microservices and a JavaFX desktop client. Teachers prepare and schedule exams; students take them within a time limit; answers are corrected automatically.

**Authors:** Noura Riahi El Idrissi, Amina Sidki  
**Supervisor:** Prof. Fahd Kalloubi, College of Computing


## Table of contents

- [Goals](#goals)
- [Features](#features)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Getting started](#getting-started)
- [API](#api)
- [Testing](#testing)
- [CI/CD](#cicd)
- [Design practices](#design-practices)
- [Project status](#project-status)

## Goals

- Separate business capabilities into independent services.
- Keep exam taking available even when grading or reporting is busy.
- Apply software engineering practices: test-driven development, SOLID principles, design patterns and continuous integration.

## Features

The list below describes the target system. See [Project status](#project-status) for what is finished.

**Teacher**

- Create questions and organize them by tag and difficulty
- Build exams with random question selection
- Schedule exams 
- View results, score distribution and per-question statistics
- Export results to CSV

**Student**

- View available exams
- Take a timed exam with a countdown and question navigation
- Automatic answer saving every 10 seconds and recovery after closing the client
- Automatic submission at time-out
- View results

**Question types:** true/false, single choice, numeric with tolerance, and multiple selection with partial credit.

## Architecture

```mermaid
flowchart LR
    C[JavaFX client] -->|HTTP| G[API Gateway]
    G --> U[User service]
    G --> Q[Question service]
    G --> E[Exam service]
    G --> GR[Grading service]
    U --> UDB[(PostgreSQL)]
    Q --> QDB[(PostgreSQL)]
    E --> EDB[(MySQL)]
    GR --> GDB[(PostgreSQL)]
    E -. exam submitted .-> MQ[[RabbitMQ]]
    MQ -.-> GR
```

| Service | Responsibility | Database |
|---|---|---|
| API Gateway | Routing and role-based token check | none |
| User service | Students, teachers | PostgreSQL |
| Question service | Question banks, tags, difficulty | PostgreSQL |
| Exam service | Exam definitions, schedules, sessions, autosaved answers | MySQL |
| Grading service | Consumes "exam submitted" events, grades, stores results | PostgreSQL |

Grading is asynchronous: the Exam service publishes an event to RabbitMQ, and the Grading service processes it independently of the student's submission.

## Technology stack

- **Client:** JavaFX
- **Backend:** Java, Spring Boot, REST
- **Build:** Maven
- **Databases:** PostgreSQL, MySQL
- **Messaging:** RabbitMQ
- **Containers:** Docker, Docker Compose
- **CI:** GitHub Actions

## Getting started

### Prerequisites

- JDK 
- Maven
- Docker Desktop
- Git

### 1. Clone the repository

```bash
git clone https://github.com/noura-rei/Online-Exam-Platform.git
cd Online-Exam-Platform
```

### 2. Start the infrastructure

```bash
docker compose up -d
```

| Component | Local port |
|---|---|
| Exam database (MySQL) | 3307 |
| Grading database (PostgreSQL) | 5435 |
| RabbitMQ | 5672 |
| RabbitMQ management console | 15672 |

### 3. Start the services

Run each command in a separate terminal, starting from the repository root.

```bash
cd exam-service
mvn spring-boot:run     # http://localhost:8082
```

```bash
cd grading-service
mvn spring-boot:run     # http://localhost:8084
```

**TODO:** add the start commands and ports for the gateway, user service and question service.

### 4. Start the client

```bash
cd client-fx
mvn javafx:run
```

## API

| Service | Method and path | Description |
|---|---|---|
| Exam | `GET /health` | Health check |
| Exam | `GET /exams/{id}` | Get one exam |
| Grading | `GET /health` | Health check |
| Grading | `GET /results/{sessionId}` | Get the result of an exam session |


## Testing

Run the tests from a service folder:

```bash
mvn test
```

Testing priorities:

- Grading rules for each question type, including numeric tolerance and partial credit
- Time rules with an injectable `Clock`: no answers accepted after the deadline
- Random exam generation with a fixed seed
- End-to-end scenario: start an exam, close and reopen the client, submit, get the grade

**TODO:** keep only the tests that exist, or mark the others as planned.

## CI/CD

GitHub Actions builds and tests the services automatically.

Planned extensions:

- Integration tests with Testcontainers
- End-to-end tests with Docker Compose
- Publishing images to GitHub Container Registry
- Deployment over SSH
- GitHub Release with JavaFX installers and the Compose file

## Design practices

- **Dependency injection:** `ExamSessionFactory` receives a `Clock`, so time rules can be tested.
- **Separation of concerns:** the Exam service is split into `web`, `application`, `domain` and `infrastructure`.
- **Factory:** `ExamSessionFactory` creates exam sessions.
- **Builder:** `Exam` is constructed through a builder.
- **State:** `SessionState` defines the behaviour of a session in each state.

## Project status

| Item | Status |
|---|---|
| Exam and grading services | Implemented |
| RabbitMQ link between them | Verified with Docker Compose |
| JavaFX client | Working, being refined |
| CI (build and tests) | In place for exam and grading services |
| Gateway, user and question services | **TODO:** confirm |
| Database persistence | **TODO:** confirm for exams, sessions and results |
| End-to-end tests, image publishing, deployment, release | Planned |