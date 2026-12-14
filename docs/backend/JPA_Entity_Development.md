# JPA Entity Development

## 1. Project Information

- **Project:** Calibo AI Academy Attendance and Leave Tracking System
- **Development phase:** Phase 3 – Backend Development
- **Module:** JPA Entity Development
- **Completion date:** 14 December 2026
- **Implementation status:** Completed
- **Documentation purpose:** Technical reference, maintenance and testing evidence

## 2. Objective

The objective of JPA entity development is to establish a reliable persistence layer between the Spring Boot backend and the PostgreSQL database.

The entity layer maps database tables to Java objects, represents relationships, maintains data integrity and provides foundational domain behavior for the application.

## 3. Technology Stack

| Technology | Version |
|---|---|
| Java | 21.0.13.1 |
| Spring Boot | 4.2.0 |
| Hibernate ORM | 7.4.15.Final |
| PostgreSQL | 17.12 |
| Persistence API | Jakarta Persistence |
| Database migration | Flyway |
| Connection pooling | HikariCP |
| Testing framework | JUnit |
| Build tool | Maven |

## 4. Entity Architecture

The application follows a feature-based modular monolithic architecture.

Each entity is placed inside its corresponding business module to improve maintainability, readability and separation of responsibilities.

The entity layer is responsible for persistence mappings and foundational domain behavior. Repository, service, controller and DTO layers will be developed separately.

## 5. Implemented Entities

| Entity | Database table | Responsibility |
|---|---|---|
| User | users | User accounts and roles |
| Learner | learners | Learner profile information |
| Trainer | trainers | Trainer profile information |
| Batch | batches | Training batch management |
| LearnerBatch | learner_batches | Learner assignment history |
| TrainerBatch | trainer_batches | Trainer assignment history |
| Attendance | attendance | Daily attendance records |
| AttendanceAuditLog | attendance_audit_logs | Attendance correction history |
| LeaveApplication | leave_applications | Leave requests and status |
| LeaveApproval | leave_approvals | Leave decision history |
| Holiday | holidays | Global and batch-specific holidays |
| Notification | notifications | User notifications |
| SystemSetting | system_settings | Configurable application settings |
| PasswordResetToken | password_reset_tokens | Password recovery token state |
| RefreshToken | refresh_tokens | Session renewal token state |

Total implemented entities: 15.

## 6. Package Organization

```text
com.calibo.attendance
├── user/entity/User.java
├── learner/entity/Learner.java
├── trainer/entity/Trainer.java
├── batch/entity/Batch.java
├── assignment/entity/
│   ├── LearnerBatch.java
│   └── TrainerBatch.java
├── attendance/entity/Attendance.java
├── audit/entity/AttendanceAuditLog.java
├── leave/entity/
│   ├── LeaveApplication.java
│   └── LeaveApproval.java
├── holiday/entity/Holiday.java
├── notification/entity/Notification.java
├── settings/entity/SystemSetting.java
└── auth/entity/
    ├── PasswordResetToken.java
    └── RefreshToken.java
```

## 7. Persistence Design

The following persistence features have been implemented:

- Explicit database table and column mappings.
- Identity-generated numeric primary keys.
- String-based primary key for system settings.
- Lazy loading of entity relationships.
- String-based enumeration mappings.
- Database-generated timestamps.
- PostgreSQL JSONB mappings.
- PostgreSQL SMALLINT array mappings.
- Optimistic locking for attendance and leave applications.
- Immutable audit and leave approval entity mappings.
- Entity-level validation.
- Protected no-argument constructors for JPA.

Hibernate schema validation is enabled. Flyway remains responsible for database schema creation and migration.

## 8. Entity Relationships

| Relationship | Cardinality |
|---|---|
| User to Learner | One-to-one |
| User to Trainer | One-to-one |
| Learner to LearnerBatch | One-to-many |
| Trainer to TrainerBatch | One-to-many |
| Batch to LearnerBatch | One-to-many |
| Batch to TrainerBatch | One-to-many |
| Learner to Attendance | One-to-many |
| Batch to Attendance | One-to-many |
| Learner to LeaveApplication | One-to-many |
| LeaveApplication to LeaveApproval | One-to-zero-or-one |
| LeaveApplication to Attendance | One-to-many |
| Attendance to AttendanceAuditLog | One-to-many |
| User to Notification | One-to-many |
| User to PasswordResetToken | One-to-many |
| User to RefreshToken | One-to-many |
| Batch to Holiday | One-to-many |

These relationships describe logical database cardinality. Reverse collection mappings are not required in every Java entity.

## 9. Attendance Domain Behavior

The Attendance entity supports the following statuses:

- PRESENT
- ABSENT
- LATE
- ON_LEAVE
- PENDING

New attendance records begin with PENDING status.

Manual attendance marking supports PRESENT, ABSENT and LATE.

Approved full-day leave changes the attendance status to ON_LEAVE with a leave fraction of 1.0.

Approved half-day leave uses a leave fraction of 0.5 while preserving the attendance status for the remaining portion of the day.

Manual attendance marking cannot overwrite approved full-day leave.

Attendance cannot reference an approved leave application belonging to another learner.

Automatic leave synchronization, attendance authorization and correction policies will be implemented in the service layer.

## 10. Attendance Audit Design

AttendanceAuditLog stores:

- Attendance record reference.
- Previous attendance status.
- Updated attendance status.
- Previous values as JSONB.
- Updated values as JSONB.
- User responsible for the change.
- Reason for the change.
- Database-generated change timestamp.

The snapshot mechanism has been verified through PostgreSQL integration testing.

Automatic audit creation will be implemented as part of transactional attendance service operations.

## 11. Leave Application Behavior

The supported leave types are FULL_DAY and HALF_DAY.

The supported leave statuses are PENDING, APPROVED, REJECTED and CANCELLED.

New applications begin with PENDING status.

Only pending applications can be approved, rejected or cancelled through the implemented entity operations.

Half-day leave applications must cover a single date.

LeaveApproval records preserve final approval or rejection decisions.

Database constraints prevent overlapping approved leave and duplicate final decisions.

## 12. Authentication Token Design

PasswordResetToken supports:

- Token hash persistence.
- Expiration validation.
- Single-use behavior.
- Inactive account protection.

RefreshToken supports:

- Token hash persistence.
- Expiration validation.
- Revocation.
- Idempotent revocation.
- Inactive account protection.

The proposed validity periods are 15 minutes for password reset tokens and seven days for refresh tokens.

Actual token generation, cryptographic hashing, rotation, atomic token consumption and authentication security will be implemented in subsequent modules.

## 13. PostgreSQL-Specific Data Types

### JSONB

JSONB is used for attendance audit snapshots and system settings.

Integration tests successfully verified Boolean, numeric, string, array and object values.

### SMALLINT Array

The batches table stores working days using a SMALLINT array.

Working days use ISO weekday numbering from Monday (1) to Sunday (7).

Array persistence and updates have been verified through integration testing.

## 14. Optimistic Locking

Attendance and LeaveApplication use the JPA Version annotation to maintain record versions.

Successful updates increment the version.

Attempts to merge outdated entity versions result in an OptimisticLockException.

Integration tests verified version increments and stale-update rejection.

Independent simultaneous transaction testing remains a future requirement.

## 15. Default System Settings

| Setting | Default value |
|---|---|
| application.timezone | Asia/Kolkata |
| attendance.correction_window_days | 3 |
| batch.allow_multiple_trainers | true |
| batch.default_working_days | [1, 2, 3, 4, 5] |
| leave.allow_past_date_application | false |
| leave.trainer_approval_enabled | false |
| notifications.enabled | true |

These values are configurable implementation defaults. Their enforcement will be implemented in the relevant service modules.

## 16. Test Environment

The development database is attendance_db.

The dedicated integration test database is attendance_test_db.

Integration tests use the Spring test profile and transactional rollback.

Database identity checks are performed before test operations.

The test database contains the same Flyway migrations as the development database.

Test credentials are supplied through environment variables rather than hardcoded passwords.

## 17. Test Results

| Test suite | Executed | Passed | Failed |
|---|---:|---:|---:|
| Database smoke tests | 20 | 20 | 0 |
| EnumTest | 10 | 10 | 0 |
| ApiResponseTest | 10 | 10 | 0 |
| PaginationUtilsTest | 17 | 17 | 0 |
| ValidationUtilsTest | 23 | 23 | 0 |
| DateTimeUtilsTest | 32 | 32 | 0 |
| DatabaseConnectionTest | 5 | 5 | 0 |
| CoreEntityIntegrationTest | 6 | 6 | 0 |
| AssignmentLeaveIntegrationTest | 9 | 9 | 0 |
| AttendanceAuditIntegrationTest | 8 | 8 | 0 |
| SupportingEntityIntegrationTest | 12 | 12 | 0 |
| AuthTokenIntegrationTest | 10 | 10 | 0 |
| OptimisticLockingIntegrationTest | 4 | 4 | 0 |
| **Total** | **166** | **166** | **0** |

The total includes 20 PostgreSQL smoke tests, 92 Java unit tests and 54 Java integration tests.

## 18. Final Regression Results

The combined clean Maven regression build produced the following results:

- Java tests executed: 146
- Failures: 0
- Errors: 0
- Skipped tests: 0
- Build status: BUILD SUCCESS
- Build execution time: 30.972 seconds
- Main Java source files: 30
- Test Java source files: 13
- Application health: UP

The original Spring Boot starter test was intentionally excluded from this regression execution.

## 19. Database Verification

Post-test database checks returned:

- Temporary records in transactional tables: 0
- Default system settings: 7
- Flyway migration history records: 7
- Original setting values: unchanged

All seven existing Flyway migrations remain unchanged.

Both development and test database verification outputs matched the expected baseline.

## 20. Known Limitations and Future Improvements

The following items remain pending:

- Spring Data JPA repository implementation.
- Service-layer business rule enforcement.
- REST API development.
- Authentication and role-based authorization.
- Automatic attendance audit creation.
- Automatic approved leave synchronization.
- Independent concurrent transaction testing.
- Atomic authentication token consumption.
- Stronger database permission isolation.
- Final half-day attendance percentage policy confirmation.
- Resolution of Maven repository metadata warnings.
- Explicit Mockito Java agent configuration.
- Safe integration of the original starter test into the regression suite.

These limitations do not invalidate the completed entity persistence tests.

## 21. Conclusion

All 15 JPA entities have been implemented and successfully tested against PostgreSQL.

The persistence mappings, entity relationships, JSONB values, array mappings, token lifecycle behavior and optimistic locking mechanisms have been verified.

The entity layer provides a tested foundation for subsequent repository and service development.

**Final status: JPA Entity Development – Completed.**