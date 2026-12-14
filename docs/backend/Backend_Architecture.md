
# Calibo AI Academy Attendance and Leave Tracking System

## Backend Architecture Document

**Technology:** Java 21 and Spring Boot 4.2.0  
**Database:** PostgreSQL 17  
**Architecture:** Modular Monolith with Layered Design  
**Version:** 1.0

---

## 1. Purpose

This document defines the backend architecture, package organization,
development standards, security approach and database integration
for the Attendance and Leave Tracking System.

The architecture aims to support maintainability, reusability,
security, reliability, scalability and testability.

## 2. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming language |
| Spring Boot 4.2.0 | Application framework |
| Spring Web | REST API development |
| Spring Security | Authentication and authorization |
| OAuth2 Resource Server | JWT validation |
| Spring Data JPA | Database access |
| Hibernate | Object-relational mapping |
| PostgreSQL 17 | Relational database |
| Flyway | Database version management |
| HikariCP | Database connection pooling |
| Jakarta Validation | Input validation |
| Spring Boot Actuator | Application health monitoring |
| Java Mail Sender | Email communication |
| Maven | Build and dependency management |
| JUnit | Automated testing |
| Git | Source code version control |

## 3. Architectural Approach

The application follows a modular monolithic architecture.

Business functionality is organized into independent packages
within a single deployable Spring Boot application.

Each module follows a layered design wherever applicable.

This approach simplifies development and deployment while
maintaining separation of business responsibilities.

## 4. High-Level Architecture

```mermaid
flowchart TD
    A[React Frontend] --> B[REST API]
    B --> C[Spring Security]
    C --> D[Controller Layer]
    D --> E[Service Layer]
    E --> F[Repository Layer]
    F --> G[Hibernate ORM]
    G --> H[PostgreSQL Database]
    I[Flyway Migrations] --> H
    J[Global Exception Handler] -.-> D
    K[Application Configuration] -.-> E
```

## 5. Layer Responsibilities

| Layer | Responsibility |
|---|---|
| Controller | Receive requests and return API responses |
| Service | Execute business rules and transactions |
| Repository | Retrieve and persist database records |
| Entity | Map Java objects to database tables |
| DTO | Transfer request and response data |
| Mapper | Convert entities into DTOs |
| Security | Authenticate users and enforce access permissions |
| Exception | Provide consistent error responses |
| Validation | Validate inputs and business conditions |
| Configuration | Manage application configuration |

## 6. Package Structure

```text
com.calibo.attendance/
    AttendanceApplication.java
    admin/
    assignment/
    attendance/
    audit/
    auth/
    batch/
    common/
        dto/
        enums/
        exception/
        util/
        validation/
    config/
    holiday/
    learner/
    leave/
    notification/
    report/
    security/
    settings/
    trainer/
    user/
```

The initial structure contains 17 top-level packages
and 5 common subpackages.

Additional subpackages will be created when required.

## 7. Module Responsibilities

| Module | Responsibility |
|---|---|
| admin | Administrative dashboard and operations |
| assignment | Learner and trainer batch assignments |
| attendance | Attendance marking, history and corrections |
| audit | Attendance modification history |
| auth | Login, logout and password recovery |
| batch | Batch creation and management |
| common | Shared reusable components |
| config | Application configuration |
| holiday | Global and batch-specific holidays |
| learner | Learner profiles and operations |
| leave | Leave applications and approval workflow |
| notification | User notifications |
| report | Reports and data exports |
| security | Authentication and authorization |
| settings | Configurable business policies |
| trainer | Trainer profiles and operations |
| user | User account management |

## 8. Internal Module Structure

A business module may contain the following subpackages:

```text
module/
    controller/
    service/
    repository/
    entity/
    dto/
    mapper/
```

Subpackages are created only when necessary.

Controllers should communicate with services instead of
directly accessing repositories.

Business rules must remain within the service layer.

Database entities must not be directly exposed through
public API responses.

## 9. Request Processing Flow

1. The frontend sends an HTTP request.
2. Spring Security checks authentication and permissions
   where required.
3. The controller receives and validates the request.
4. The service executes the relevant business logic.
5. The repository performs database operations.
6. Hibernate maps database records to Java entities.
7. The service prepares the required response.
8. The controller returns an HTTP response.

Public authentication endpoints follow their own
authentication workflow.

## 10. Security Architecture

The planned security implementation includes:

- JWT-based authentication.
- Role-based access control.
- BCrypt password hashing.
- Access token expiration.
- Refresh token rotation and revocation.
- Password recovery using expiring tokens.
- Environment-based credential configuration.
- Backend input validation.
- Resource ownership verification.
- Trainer batch-level access restrictions.
- Secure error responses.
- Attendance correction audit records.

Application roles:

| Role | Access Scope |
|---|---|
| ADMIN | Authorized system-wide administrative operations |
| TRAINER | Authorized operations for assigned batches |
| LEARNER | Authorized access to personal records |

Authentication and authorization must be enforced
by the backend, not only by the frontend.

## 11. Database Integration

The application uses PostgreSQL with Spring Data JPA,
Hibernate and HikariCP.

The existing database contains:

| Component | Count |
|---|---:|
| Application tables | 15 |
| Application columns | 122 |
| Flyway migrations | 7 |
| Performance indexes | 22 |
| Update timestamp triggers | 7 |
| Exclusion constraints | 3 |
| Default system settings | 7 |

Flyway manages database schema changes.

Hibernate uses schema validation rather than automatic
schema creation or modification.

Applied migrations must not be modified.

Future database changes must use new migration versions.

## 12. Transaction Management

Transactions must be used for operations involving
multiple related database changes.

Examples include:

- User and profile creation.
- Learner batch transfers.
- Bulk attendance marking.
- Attendance corrections and audit records.
- Leave approval and attendance synchronization.
- Refresh token rotation.

If an operation fails, related database changes should
be rolled back to maintain consistency.

## 13. API Design Standards

The application will expose REST APIs under the
base path /api.

API development standards:

- Use JSON for standard request and response bodies.
- Use appropriate HTTP methods.
- Use meaningful resource names.
- Validate incoming request data.
- Return appropriate HTTP status codes.
- Support pagination for large collections.
- Apply authentication and authorization.
- Avoid exposing sensitive internal information.

| HTTP Status | Meaning |
|---|---|
| 200 | Successful operation |
| 201 | Resource created |
| 204 | Successful operation without response content |
| 400 | Invalid request |
| 401 | Authentication required or invalid |
| 403 | Access forbidden |
| 404 | Resource not found |
| 409 | Resource or business rule conflict |
| 500 | Unexpected server error |

## 14. Coding Standards

- Use meaningful class and method names.
- Use PascalCase for Java class names.
- Use camelCase for Java methods and variables.
- Use lowercase Java package names.
- Prefer constructor-based dependency injection.
- Avoid unnecessary code duplication.
- Keep classes focused on specific responsibilities.
- Use DTOs for API requests and responses.
- Use enums for predefined business statuses.
- Avoid hardcoded credentials and configurable policies.
- Use appropriate logging levels.
- Never log passwords or authentication tokens.

## 15. Exception Handling

A centralized exception-handling mechanism will provide
consistent API error responses.

Expected exception categories include:

- Resource not found.
- Invalid request.
- Duplicate resource.
- Unauthorized operation.
- Forbidden operation.
- Business rule violation.
- Database integrity violation.
- Unexpected application error.

Internal stack traces and database details must not
be exposed to API consumers.

## 16. Performance and Scalability

The implementation will consider:

- Database indexing.
- Pagination and filtering.
- Connection pooling.
- Efficient database queries.
- Avoidance of unnecessary database requests.
- Appropriate entity fetching strategies.
- Transaction boundaries.
- Bulk database operations where appropriate.

Performance and scalability must be verified through
testing rather than assumed from the architecture.

## 17. Testing Strategy

| Testing Type | Purpose |
|---|---|
| Unit testing | Verify individual business logic |
| Repository testing | Verify database operations |
| Controller testing | Verify API behavior |
| Integration testing | Verify module interactions |
| Security testing | Verify authentication and access control |
| Performance testing | Verify response times and resource usage |
| Regression testing | Verify existing functionality after changes |

The database foundation has passed 20 planned smoke tests.

Backend functionality requires additional automated tests.

## 18. Configuration Management

Application configuration is maintained in:

- backend/src/main/resources/application.yaml
- backend/.env.example

Sensitive values must be supplied through environment
variables or an appropriate secret management system.

Actual credentials must not be committed to Git.

Development and production configurations will be
separated when deployment configuration is implemented.

## 19. Implementation Status

| Component | Status |
|---|---|
| Project initialization | Completed |
| PostgreSQL database setup | Completed |
| Flyway migrations | Completed |
| Database smoke testing | Completed |
| Database documentation | Completed |
| Backend package structure | Completed |
| JPA entities | Pending |
| Repositories | Pending |
| Authentication and authorization | Pending |
| Business services | Pending |
| REST APIs | Pending |
| Backend automated testing | Pending |

## 20. Outstanding Design Considerations

The following require further implementation or confirmation:

- Half-day attendance percentage calculation.
- Historical account activation and eligibility rules.
- Leave processing across batch transfers.
- Production credential and secret management.
- Fresh-environment database reproduction testing.
- Application-level security and performance testing.

## 21. Related Documentation

- ../database/ER_Diagram.md
- ../database/Database_Schema.md
- ../database/Data_Dictionary.md
- ../database/Business_Rules.md
- ../database/Database_Test_Report.md
- ../database/Database_Setup.md
- ../database/Physical_Schema.sql

---

End of Backend Architecture Document.
