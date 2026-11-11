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
