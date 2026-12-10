# Online-Exam-Platform

We are building an online exam platform where teachers create and schedule exams,
and students take them within a time limit and are graded automatically.

**Backend.** We use Spring Boot, which provides REST endpoints, dependency
injection and database access with little configuration, so we can focus on the
business rules. The system is split into microservices, each responsible for one
business capability (users, questions, exams, grading). This keeps exam-taking
available even when grading is busy.

**Development approach.** We follow test-driven development (TDD): grading rules,
time rules and random exam generation are tested before they are implemented.

**Frontend.** The client application for teachers and students is built with JavaFX.

## Run the platform (demo)

```bash
docker compose up -d --build rabbitmq exam-service grading-service
```
- exam-service: http://localhost:8082/health
- grading-service: http://localhost:8084/health
- RabbitMQ UI: http://localhost:15672 (guest / guest)

Stop everything with `docker compose down`.

### Results Retrieval Endpoint

Implemented `GET /results/{sessionId}` in the grading service 
to allow clients to retrieve a student's grading results after 
exam submission. The endpoint uses `ResultRepository` to fetch 
the stored result and returns a `ResultResponse` containing the session ID
, total score, maximum score, and individual question results. 
If the result is not yet available or the session ID is unknown, 
it returns **404 Not Found**.
Unit tests cover successful result retrieval and unknown sessions, and the endpoint was manually verified through Docker using PowerShell.

## Run the demo

1. Start Docker Desktop, then the backend:
   ```bash
   docker compose up -d --build rabbitmq exam-service grading-service
   ```
2. Start the JavaFX client:
   ```bash
   cd client-fx
   ./mvnw javafx:run        # Windows: .\mvnw.cmd javafx:run
   ```
3. In the client: create a demo exam, start it as student 7, answer, submit, read the score.

Health checks: http://localhost:8082/health, http://localhost:8084/health. RabbitMQ UI: http://localhost:15672 (guest / guest).
Stop everything with `docker compose down`.

## Known limitations
In-memory persistence, fixed question list in the client, no authentication, no gateway.