# Online Exam Platform

A distributed, full-stack examination platform where **teachers** author and schedule exams, and **students** take them within server-enforced time limits and receive **automatic grading** — built with a Spring Boot microservices backend and a modern JavaFX desktop client.

---

## Table of Contents

1. [Overview](#overview)
2. [Key Features](#key-features)
3. [Architecture](#architecture)
4. [Tech Stack](#tech-stack)
5. [Project Structure](#project-structure)
6. [Getting Started](#getting-started)
7. [Running the Demo](#running-the-demo)
8. [API Reference](#api-reference)
9. [Testing](#testing)
10. [Configuration](#configuration)


---

## Overview

The Online Exam Platform is designed around a **microservices architecture** so that critical exam-taking functionality remains available even when auxiliary services (such as grading) are under load. Each business capability is isolated into its own service, communicating through a central **API Gateway** and asynchronous messaging.

The system supports the full lifecycle of an exam:

- **Teachers** create questions, assemble exams (manually or via weighted random selection), publish them, and review aggregated results.
- **Students** sign in, launch or resume an exam, answer questions, and receive a graded score after submission.
- **Administrators** provision student and teacher accounts.
- **Grading** happens automatically in the background after submission, decoupled from the exam-taking flow.

---

## Key Features

### Student Experience
- ⏱️ **Server-authoritative timer** — the exam deadline is enforced by the backend, not the client.
- 💾 **Automatic answer autosave** every 10 seconds with offline-resilient buffering.
- 🔄 **Session resumption** — students can reconnect or restart the client and continue where they left off.
- 🚩 **Flag-for-review** navigation, progress bar, and question palette.
- 📊 **Automatic grading** with per-question breakdown and percentage score.
- ⚠️  **Graceful time-expiry** — the exam auto-submits when the deadline passes.

### Teacher Experience
- 📝 **Question bank** supporting multiple choice, true/false, and numeric answers.
- 🎯 **Exam builder** — pick questions manually or generate a random exam by difficulty quotas.
- 🏷️ **Topic tagging** and difficulty levels (`EASY`, `MEDIUM`, `HARD`).
- 📈 **Results dashboard** — score distribution chart and per-question averages.
- 📥 **CSV export** of exam results.

### Administrator Experience
- 👥 **Account provisioning** for students and teachers with automatic credential issuance.
- 🔐 **Role-based access** (`STUDENT`, `TEACHER`, `ADMIN`).

### Platform
- 🚪 **Centralized gateway** (port `8080`) that fronts all backend services.
- 🔑 **JWT-based authentication** (HS256) with role and expiry claims.
- 📬 **Asynchronous grading** via RabbitMQ so exam submission never blocks.
- 🖥️ **Modern JavaFX UI** with gradient theme, centered cards, and live user identity in the header.

---

## Architecture

The platform is composed of independently deployable microservices behind a single API Gateway:
