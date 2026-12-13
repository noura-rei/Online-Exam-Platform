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
GATEWAY_JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes-long" docker compose up -d --build
```
PowerShell:
```powershell
$env:GATEWAY_JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes-long"
docker compose up -d --build
```

The JavaFX client and external API callers use the gateway at
http://localhost:8080. Backend HTTP ports are available only inside the Compose
network. Configure the same `GATEWAY_JWT_SECRET` in the token issuer and gateway.
The public login route is `POST /api/users/auth/login`.

- Gateway health: http://localhost:8080/health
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

1. Start Docker Desktop, then the backend (set `GATEWAY_JWT_SECRET` as above):
   ```bash
   docker compose up -d --build
   ```
2. Start the JavaFX client:
   ```bash
   cd client-fx
   ./mvnw javafx:run        # Windows: .\mvnw.cmd javafx:run
   ```
3. In the client: create a demo exam, start it as student 7, answer, submit, read the score.

Health check: http://localhost:8080/health. RabbitMQ UI: http://localhost:15672 (guest / guest).
Stop everything with `docker compose down`.

## Known limitations
The user service does not yet issue authentication tokens; the gateway currently
accepts signed HS256 JWTs with `sub` or `userId`, `role`, and `exp` claims. Configure
a shared secret of at least 32 bytes before starting the Compose stack.