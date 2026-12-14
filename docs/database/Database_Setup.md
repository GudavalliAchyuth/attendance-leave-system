
# Database Setup and Configuration Guide

## Calibo AI Academy Attendance and Leave Tracking System

## 1. Introduction

This guide explains how to configure the PostgreSQL database,
initialize the database schema using Flyway, connect the
Spring Boot backend and execute database verification tests.

It is intended for developers, testers and project maintainers.

## 2. Technology Stack

| Technology | Version or Configuration |
|---|---|
| Operating system | Windows 11 |
| Java | JDK 21 |
| Spring Boot | 4.2.0 |
| Build tool | Maven Wrapper |
| PostgreSQL | 17.12 |
| Database migration | Flyway |
| ORM | Hibernate and Spring Data JPA |
| Connection pool | HikariCP |
| Version control | Git |
| Development editor | Visual Studio Code |

These versions describe the verified development environment.

## 3. Prerequisites

Install the following software before configuring the project:

- Java Development Kit 21.
- PostgreSQL 17.
- PostgreSQL command-line utilities.
- Git.
- Visual Studio Code.

The project includes Maven Wrapper, so a separate Maven
installation is not required for normal backend development.

Verify the installations using PowerShell:

```powershell
java -version
git --version
psql --version
pg_dump --version
```

Java should report version 21.

PostgreSQL client utilities should be available through PATH.

## 4. Project Directory Structure

```text
attendance-leave-system/
    backend/
        .env.example
        pom.xml
        mvnw
        mvnw.cmd
        src/
            main/
                resources/
                    application.yaml
                    db/
                        migration/
    frontend/
    database/
        tests/
            database_smoke_tests.sql
    docs/
        database/
            ER_Diagram.md
            Database_Schema.md
            Data_Dictionary.md
            Business_Rules.md
            Database_Test_Report.md
            Database_Setup.md
            Physical_Schema.sql
    .gitignore
```

Flyway migration files are the authoritative database
schema definitions.

## 5. PostgreSQL Service Verification

Execution environment: Windows PowerShell.

```powershell
Get-Service *postgres*
```

The PostgreSQL service should be running.

Verify that PostgreSQL accepts connections:

```powershell
pg_isready -h localhost -p 5432
```

Expected result:

localhost:5432 - accepting connections

If PostgreSQL is not running, start the appropriate
PostgreSQL service using Windows Services.

## 6. Database and User Creation

Perform this section only when configuring a new environment.

Do not recreate an existing application database.

### 6.1 Connect as PostgreSQL Administrator

Execution environment: PowerShell.

```powershell
psql -h localhost -p 5432 -U postgres -d postgres
```

Enter the PostgreSQL administrator password.

### 6.2 Create Application Database User

Execution environment: PostgreSQL psql.

```sql
CREATE ROLE attendance_app WITH LOGIN;
```

Set a strong password using:

```sql
\password attendance_app
```

Enter and confirm the password when prompted.

The application account must not be a PostgreSQL superuser.

### 6.3 Create Application Database

Execution environment: PostgreSQL psql.

```sql
CREATE DATABASE attendance_db
WITH OWNER = attendance_app
ENCODING = 'UTF8';
```

### 6.4 Verify Database and User

```sql
\l
\du
```

Expected configuration:

| Property | Value |
|---|---|
| Database name | attendance_db |
| Database owner | attendance_app |
| Encoding | UTF8 |
| Application user | attendance_app |
| Superuser privileges | No |

Exit PostgreSQL:

```sql
\q
```

## 7. Application Database Connection

Execution environment: PowerShell.

```powershell
psql -h localhost -p 5432 -U attendance_app -d attendance_db
```

Enter the application database password.

Execution environment: PostgreSQL psql.

```sql
SELECT current_database(), current_user;
```

Expected result:

| Database | User |
|---|---|
| attendance_db | attendance_app |

Exit PostgreSQL:

```sql
\q
```

## 8. Environment Configuration

The backend configuration template is available at:

backend/.env.example

| Variable | Purpose |
|---|---|
| DB_URL | PostgreSQL JDBC connection URL |
| DB_USERNAME | PostgreSQL application username |
| DB_PASSWORD | PostgreSQL application password |
| SERVER_PORT | Spring Boot HTTP port |

Spring Boot reads these values from environment variables.

The .env.example file is a reference template and is not
automatically loaded by Spring Boot.

### 8.1 Navigate to Backend Directory

Execution environment: PowerShell.

From the project root:

```powershell
cd backend
```

### 8.2 Configure Environment Variables

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/attendance_db"

$env:DB_USERNAME = "attendance_app"

$env:SERVER_PORT = "8080"
```

Enter the database password securely:

```powershell
$securePassword = Read-Host "Enter database password" -AsSecureString

$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password

Remove-Variable securePassword
```

These environment variables apply to the current
PowerShell session and its child processes.

They must be configured again when starting a new session,
unless a separate secure configuration method is used.

### 8.3 Verify Environment Variables

```powershell
$env:DB_URL
$env:DB_USERNAME
$env:SERVER_PORT

[bool]$env:DB_PASSWORD
```

The password presence check should return True.

Do not print the actual database password.

## 9. Spring Boot Database Configuration

The application configuration is stored at:

backend/src/main/resources/application.yaml

Important configuration properties:

| Property | Configuration |
|---|---|
| Datasource | PostgreSQL |
| Connection pool | HikariCP |
| Maximum pool size | 10 |
| Minimum idle connections | 2 |
| Hibernate ddl-auto | validate |
| Open Session in View | false |
| Hibernate SQL logging | false |
| Hibernate JDBC timezone | UTC |
| Flyway enabled | true |
| Flyway validation | true |
| Flyway baseline-on-migrate | false |
| Flyway clean-disabled | true |
| Flyway default schema | public |
| Default server port | 8080 |

Hibernate must not automatically create or modify the
database schema.

All schema modifications must be managed through Flyway.

## 10. Flyway Database Migrations

Migration directory:

backend/src/main/resources/db/migration/

| Migration | Purpose |
|---|---|
| V1__create_user_tables.sql | Users and role-specific profiles |
| V2__create_batch_tables.sql | Batches and assignments |
| V3__create_leave_tables.sql | Leave requests and decisions |
| V4__create_attendance_tables.sql | Attendance and audit records |
| V5__create_supporting_tables.sql | Supporting application tables |
| V6__create_constraints_and_indexes.sql | Constraints, indexes and triggers |
| V7__insert_default_settings.sql | Initial system policies |

Flyway automatically executes pending migrations during
backend startup.

The V6 migration installs the btree_gist extension.

If extension installation is restricted by the database
environment, an authorized database administrator must
provision the extension.

Do not grant unnecessary superuser privileges to the
application account.

Previously applied migrations must not be edited.

Future schema changes must use new migration files,
starting from V8.

## 11. Start the Spring Boot Backend

Execution environment: PowerShell.

Directory: backend.

Ensure Java 21 is being used:

```powershell
java -version
.\mvnw.cmd -version
```

Compile the backend:

```powershell
.\mvnw.cmd clean compile
```

Start the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Expected startup behavior:

- HikariCP establishes a database connection.
- Flyway validates available migrations.
- Pending migrations execute successfully.
- Hibernate initializes.
- Embedded Tomcat starts on port 8080.
- Spring Boot reports successful startup.

Keep this terminal running while using the application.

## 12. Database Schema Verification

Open a separate PowerShell terminal.

Connect to PostgreSQL:

```powershell
psql -h localhost -p 5432 -U attendance_app -d attendance_db
```

Execution environment: PostgreSQL psql.

### 12.1 Verify Tables

```sql
\dt
```

Expected:

- 15 application tables.
- One Flyway schema history table.
- 16 total tables.

### 12.2 Verify Migration History

```sql
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

Expected for schema V7:

Seven successful migrations.

### 12.3 Verify PostgreSQL Extension

```sql
SELECT extname, extversion
FROM pg_extension
WHERE extname = 'btree_gist';
```

Expected:

One installed btree_gist extension.

### 12.4 Verify Default System Settings

```sql
SELECT setting_key, setting_value
FROM system_settings
ORDER BY setting_key;
```

Expected for schema V7:

Seven default settings.

### 12.5 Verify Application Table Count

```sql
SELECT COUNT(*) AS application_tables
FROM information_schema.tables
WHERE table_schema = 'public'
  AND table_type = 'BASE TABLE'
  AND table_name <> 'flyway_schema_history';
```

Expected result: 15.

### 12.6 Verify Application Column Count

```sql
SELECT COUNT(*) AS application_columns
FROM information_schema.columns
WHERE table_schema = 'public'
  AND table_name <> 'flyway_schema_history';
```

Expected result for the current schema: 122.

Exit PostgreSQL:

```sql
\q
```

## 13. Backend Health Verification

Execution environment: Separate PowerShell terminal.

```powershell
curl.exe -i http://localhost:8080/actuator/health
```

Expected HTTP status: 200.

Expected health status: UP.

The health response may also contain liveness and
readiness group information.

Verify the backend port:

```powershell
Test-NetConnection -ComputerName localhost -Port 8080
```

Expected:

TcpTestSucceeded : True

## 14. Automated Database Smoke Testing

The reusable SQL testing script is available at:

database/tests/database_smoke_tests.sql

The current script requires an empty development database
with the V7 schema and seven default settings.

Never execute this script against a production database.

Do not perform concurrent application writes during testing.

Execution environment: PowerShell.

Directory: Project root.

```powershell
psql -h localhost -p 5432 -U attendance_app -d attendance_db -v ON_ERROR_STOP=1 -f database/tests/database_smoke_tests.sql
```

Enter the database password when prompted.

Expected successful result:

```text
DATABASE SMOKE TEST RESULTS
Total planned tests: 20
Passed: 20
Failed: 0
Pass percentage: 100%
Temporary application records removed
```

Verify the execution exit code immediately:

```powershell
$LASTEXITCODE
```

Expected result: 0.

The script rolls back temporary application records.

PostgreSQL identity sequences may advance despite rollback.

The script must be reviewed and updated when future
migrations change its assumptions.

## 15. Physical Schema Export

The physical database schema can be exported for
documentation and inspection.

Execution environment: PowerShell.

Directory: Project root.

```powershell
pg_dump -h localhost -p 5432 -U attendance_app -d attendance_db --schema-only --no-owner --no-privileges --exclude-table=public.flyway_schema_history --file=docs/database/Physical_Schema.sql
```

Enter the database password when prompted.

Verify the exported file:

```powershell
Get-Item docs/database/Physical_Schema.sql
```

The exported file contains database structure,
constraints, indexes, functions and triggers.

It excludes application data, ownership statements,
privilege statements and Flyway migration history.

This schema snapshot is not a complete database backup
and must not replace Flyway migrations.

## 16. Database Security Guidelines

- Use a dedicated application database account.
- Never use the PostgreSQL superuser for normal application access.
- Never commit database passwords.
- Keep actual environment files outside Git.
- Commit only configuration templates containing placeholders.
- Never expose passwords in terminal screenshots or logs.
- Store password and authentication token hashes securely.
- Restrict database access to authorized users.
- Use encrypted connections in production.
- Apply least-privilege database permissions.
- Maintain secure backups in deployed environments.

The local development application account owns its database.

Production environments should use separate migration
and runtime database roles with restricted permissions.

Authentication, password hashing and token management
require implementation in later development phases.

## 17. Git Configuration Verification

Execution environment: PowerShell.

Directory: Project root.

Verify that the example configuration file is not ignored:

```powershell
git check-ignore backend/.env.example
```

Expected: No output.

Verify that the actual environment file is ignored:

```powershell
git check-ignore backend/.env
```

Expected:

backend/.env

Review staged changes before committing.

Git ignore rules do not protect secrets that have
already been committed to repository history.

## 18. Troubleshooting

### 18.1 PostgreSQL Command Not Recognized

Possible cause:

PostgreSQL bin directory is missing from PATH.

Resolution:

Add the PostgreSQL installation bin directory to PATH
and restart PowerShell.

### 18.2 Database Connection Refused

Possible causes:

- PostgreSQL service is stopped.
- Incorrect host or port.
- Database network configuration issue.

Verification:

```powershell
Get-Service *postgres*
pg_isready -h localhost -p 5432
```

### 18.3 Password Authentication Failed

Possible causes:

- Incorrect database password.
- Incorrect database username.
- Incorrect environment configuration.

Resolution:

Verify the application database credentials using psql.

Reconfigure DB_PASSWORD in the current PowerShell session.

### 18.4 DB_PASSWORD Placeholder Error

Possible cause:

The required environment variable is missing.

Verification:

```powershell
[bool]$env:DB_PASSWORD
```

If False, configure the password before starting the backend.

### 18.5 Flyway Validation Failed

Possible causes:

- An applied migration was modified.
- Migration checksum mismatch.
- Inconsistent database migration history.

Resolution:

Review the migration files and database history.

Restore the original applied migration when appropriate.

Do not disable validation, modify migration history
or run Flyway repair without investigating the cause.

### 18.6 Port 8080 Already in Use

Verification:

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen
```

Identify the existing process before stopping it.

Alternatively, configure a different application port:

```powershell
$env:SERVER_PORT = "8081"
```

Use the corresponding port when checking application health.

### 18.7 Incorrect Java Version

Verification:

```powershell
java -version
.\mvnw.cmd -version
```

Both should use Java 21.

Configure JAVA_HOME to the actual installed JDK 21
directory and update PATH for the current session.

### 18.8 Smoke Test Safety Check Failed

Possible causes:

- Application tables already contain records.
- Required migration version is missing.
- System settings count differs from the expected count.

Resolution:

Use a dedicated empty development or testing database
that satisfies the script requirements.

Never delete existing application data merely to make
the smoke tests pass.

### 18.9 Maven Repository Authentication Warnings

Maven may report HTTP 401 warnings while retrieving
dependency metadata from configured repositories.

Review Maven repository configuration and credentials.

Do not disable repository security or commit credentials.

Investigate persistent warnings before CI deployment.

## 19. Database Maintenance Guidelines

- Use Flyway for every schema modification.
- Preserve historical attendance and leave records.
- Maintain database documentation after schema changes.
- Review indexes using representative workloads.
- Monitor database connection pool utilization.
- Test backup and recovery procedures before deployment.
- Execute integration tests after migrations.
- Review database access permissions regularly.
- Keep development and production environments separate.

## 20. Current Verification Status

Completed:

- PostgreSQL 17.12 installation verification.
- Dedicated application database and user creation.
- Seven successful Flyway migrations.
- Fifteen application tables.
- Database constraints and indexes.
- Twenty manual database smoke tests.
- Twenty automated database smoke tests.
- Successful transaction rollback.
- Spring Boot database connectivity.
- Backend health verification.
- Backend restart verification.
- Physical database schema export.
- Environment configuration template.
- Git ignore verification.

Pending:

- JPA entity and repository implementation.
- Authentication and role-based authorization.
- Business service implementation.
- REST API integration.
- Automated application integration tests.
- Production deployment configuration.
- Production backup and recovery testing.
- Clean-environment setup reproduction.

## 21. Related Documentation

- ER_Diagram.md
- Database_Schema.md
- Data_Dictionary.md
- Business_Rules.md
- Database_Test_Report.md
- Physical_Schema.sql
- database/tests/database_smoke_tests.sql
- backend/.env.example
