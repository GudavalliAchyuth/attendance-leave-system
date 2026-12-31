# Calibo AI Academy | Attendance and Leave Tracking System

Administrators organise batches and assign trainers and learners. Trainers mark attendance for the learners on their roster. Learners review their attendance and submit leave requests. The application also provides notifications, reports and a role-aware assistant.

**Local demo** · [Open the dashboard](http://localhost:8088) · [Setup and troubleshooting](docs/LOCAL_SETUP.md) · [Verification record](docs/VERIFICATION.md)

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

## Suggested demo

1. Create a trainer and a few learners using test accounts. For larger groups, use the account import template and check the preview.
2. Create an active batch with a date range and working days. In Assignment Management, assign the learners to the batch and the trainer to one or more batches.
3. Choose a roster date inside the assignment window. Check the roster as an administrator, then sign in as the trainer and review attendance.
4. Sign in as a learner to review attendance and submit a leave request. Check the request in the authorised reviewer's account.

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

## Attendance calculation policy

See [configurable attendance calculation (BRD §5.6)](docs/ATTENDANCE_CALCULATION_POLICY.md) for the Admin workflow, default formula, migration, API and verification steps.
