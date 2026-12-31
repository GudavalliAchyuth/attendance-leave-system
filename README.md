# Calibo AI Academy | Attendance and Leave Tracking System

[![Calibo CI](https://github.com/GudavalliAchyuth/attendance-leave-system/actions/workflows/calibo-ci.yml/badge.svg?branch=main)](https://github.com/GudavalliAchyuth/attendance-leave-system/actions/workflows/calibo-ci.yml)

**[Open the live application](https://calibo-attendance-system.onrender.com)** · [Local setup](docs/LOCAL_SETUP.md) · [REST API](docs/API.md) · [128 endpoints](docs/Endpoints.csv) · [Test results](docs/VERIFICATION.md)

Track attendance from the daily batch roster through leave approval and monthly reporting. Each role sees the records it can act on. The live application requires an authorised account. For a private demonstration, use the local setup below with sample data.

## Three-role walkthrough

| Role | What to demonstrate |
| --- | --- |
| Admin | Create a batch, choose its working days and assign a trainer and learners. Review the attendance policy in Settings. |
| Trainer | Open an assigned roster, mark attendance for a working day and demonstrate a correction within the allowed window. |
| Learner | Review personal attendance, apply for leave and check the request history and notifications. |

Return to the authorised reviewer to decide the request. Compare the learner and batch reports, then export the daily or monthly results to CSV or Excel.

## How the attendance percentage works

Open **Admin → Settings → Attendance Calculation**. The academy example has 16 Present, 2 Late, 2 Absent and 2 Approved Leave days. Excluding approved leave leaves 20 countable days.

| Late credit | Attended days | Attendance |
| --- | --- | --- |
| 100% (academy default) | 16 + 2 = 18 | **90%** |
| 50% (example) | 16 + 1 = 17 | **85%** |

![Admin calculation settings showing the academy defaults and 90% preview](docs/images/defaults.png)

[View the 50% credit preview](docs/images/half.png) · [Calculation rules and half-day examples](docs/ATTENDANCE_CALCULATION_POLICY.md)

Both screenshots use local sample data. For a live demo, change the preview and restore the original values without saving. Saving recalculates current and historical reports, alerts and exports for every batch. Recorded marks and leave decisions stay unchanged. The warning threshold controls alerts separately.

## Attendance Assistant

The assistant can answer policy questions and look up records within the signed-in user's permissions. For example, a learner can ask “What is my attendance this month?” The server checks access and retrieves the facts. The model cannot edit records or run SQL. Rules provide a fallback when the model is unavailable. See [provider setup and data handling](backend/CHATBOT_LLM.md) before enabling a cloud model.

## Run locally with Docker Desktop

Use Windows PowerShell from the repository root. Install Node.js 22 and start Docker Desktop with Linux containers and the `desktop-linux` context. The tested machine used WSL 2. Docker builds the frontend and backend from source. The first build downloads images and dependencies.

```powershell
node .\docker-local\run.mjs check
node .\docker-local\run.mjs up
node .\tools\docker-admin.mjs status
```

Wait for the UI and CSRF check to pass. If the database contains zero users, [create the first administrator](docs/LOCAL_SETUP.md#first-administrator). Otherwise, use an existing Docker account. Open [localhost:8088](http://localhost:8088) in a private window.

## How requests reach the database

```mermaid
flowchart TD
    A["Browser on localhost:8088"] --> B["Nginx"]
    B -->|Static files| C["React application"]
    B -->|/api/| D["Spring Boot API"]
    D --> E["PostgreSQL 17"]
    E --> F["Named volume"]
```

| Layer | Implementation |
| --- | --- |
| Web | React, Vite, Material UI and Nginx |
| API | Java 21, Spring Boot, Spring Security and Spring Data JPA |
| Data | PostgreSQL 17 with Flyway migrations |
| Local deployment | Docker Compose services named web, api and db |

The local stack publishes only `127.0.0.1:8088`. It runs with the development profile and HTTP cookies. Public deployment requires separate production configuration.

The bulk tools cover learner creation, trainer creation, batch creation and assignments. Batch imports and multi-assignment requests accept up to 50 rows or selections. The preview highlights conflicts before confirmation.

## Repository guide

| Path | Purpose |
| --- | --- |
| `backend/` | Spring application, migrations, Maven wrapper and tests |
| `frontend/` | React pages, services and frontend build |
| `docker-local/` | Image builds, reverse proxy, database setup and local launcher |
| `compose.local.yaml` | Local service definitions and database volume |
| `tools/` | First-admin and regression helpers |
| `docs/` | Setup, recovery and verification instructions |

To stop the stack while keeping the database, run `node .\docker-local\run.mjs stop`. To start again, run `node .\docker-local\run.mjs up`.

## Contributing

Issues and pull requests are welcome for bug fixes, documentation, and improvements.

- Check existing issues; for a bug, include steps to reproduce.
- Fork the repository and make a focused change on a branch.
- Follow the setup and verification instructions in `docs/`, and describe the changes and tests in your pull request.

Use test data. Do not include credentials or personal information in issues, screenshots, logs, or commits.

## Project author

[Gudavalli Achyuth](https://github.com/GudavalliAchyuth) · Calibo AI Academy
