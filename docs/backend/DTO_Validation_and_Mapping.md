# DTO, Validation and Mapping Layer

**Project:** Calibo AI Academy Attendance and Leave Tracking System  
**Phase:** Phase 3 — Backend Development  
**Step:** 3.5 — DTO, Validation and Mapping  
**Date:** 15 December 2026  
**Implementation status:** Completed and tested

## 1. Objective

The objective of this layer is to establish a structured, reusable and secure mechanism for transferring data between the backend services and frontend application without directly exposing database entities.

## 2. Technologies Used

- Java 21
- Spring Boot 4.2.0
- Jakarta Bean Validation
- Jackson 3
- Spring Data JPA
- JUnit 5
- Mockito
- PostgreSQL 17.12
- Maven

## 3. Implementation Summary

| Component | Files |
|---|---:|
| Feature DTOs and supporting enums | 78 |
| Custom validation annotations and validators | 10 |
| Entity-to-DTO mappers | 12 |
| Total new main Java files | 100 |
| New test classes | 9 |
| Updated starter test class | 1 |

## 4. DTO Architecture

DTOs are organized into feature-specific packages under `com.calibo.attendance`.

Request DTOs receive and validate incoming data. Response DTOs define the information returned to the frontend. Summary DTOs provide lightweight representations for nested responses, dashboards and reports.

Java records are used to provide concise and immutable data structures. Collection-based responses use defensive copies where applicable.

## 5. Feature Modules

| Module | Responsibility |
|---|---|
| Authentication | Login, logout, token refresh and password management |
| User | Account creation, profile updates and account status |
| Learner | Learner registration, profile and summary |
| Trainer | Trainer registration, profile and summary |
| Batch | Batch creation, modification and status |
| Assignment | Learner and trainer assignments, transfers and rosters |
| Attendance | Bulk marking, corrections, history and summaries |
| Leave | Applications, decisions, approvals and leave usage |
| Holiday | Global and batch-specific holiday calendars |
| Notification | Notification lists, read status and summaries |
| Settings | Application configuration management |
| Dashboard | Admin, trainer and learner dashboard responses |
| Report | Daily, monthly, individual and batch reports |
| Audit | Attendance change history and filtering |

## 6. Data Transfer Flow

Incoming request:

Frontend → REST Controller → Request DTO → Validation → Service → Repository → Database

Outgoing response:

Database → Repository → Entity → Service → Mapper → Response DTO → REST Controller → Frontend

The controller and service integration will be implemented in subsequent backend development steps.

## 7. Standard Validation

Jakarta Bean Validation annotations are used to validate incoming request data.

- `@NotNull` — Mandatory values.
- `@NotBlank` — Mandatory text.
- `@Size` — Text and collection length restrictions.
- `@Email` — Email address validation.
- `@Pattern` — Format restrictions.
- `@Positive` — Positive identifiers.
- `@PositiveOrZero` — Non-negative values.
- `@Min` and `@Max` — Numeric boundaries.
- `@NotEmpty` — Mandatory non-empty collections.
- `@Valid` — Nested object validation.
- `@AssertTrue` — Cross-field validation.

## 8. Custom Validators

| Annotation | Validator | Purpose |
|---|---|---|
| ValidPassword | PasswordValidator | Password length and encoding restrictions |
| ValidDateRange | DateRangeValidator | Valid chronological date ranges |
| ValidWorkingDays | WorkingDaysValidator | Unique working days between 1 and 7 |
| MarkableAttendanceStatus | AttendanceStatusValidator | Restrict manually markable attendance statuses |
| ValidTimezone | TimezoneValidator | Validate supported timezone identifiers |

Mandatory field validation is handled separately from custom validators where appropriate.

## 9. Password Validation

The password validation policy requires at least 12 Unicode code points and limits passwords to 72 UTF-8 bytes for compatibility with the planned BCrypt password encoding.

Blank passwords, null characters and malformed Unicode values are rejected.

Password hashing and authentication will be implemented in the authentication module.

## 10. Cross-Field Validation

Cross-field validation supports:

- Password confirmation.
- New password differing from the current password.
- Valid start and end dates.
- Single-date half-day leave applications.
- Mandatory rejection remarks.
- Unique learner entries in bulk attendance requests.
- Report date-range restrictions.
- Report-type-specific filters.
- Complete and valid audit time ranges.

## 11. Mapper Implementation

The following Spring-managed mapper components are implemented:

1. AuthMapper
2. UserMapper
3. LearnerMapper
4. TrainerMapper
5. BatchMapper
6. AssignmentMapper
7. AttendanceMapper
8. LeaveMapper
9. HolidayMapper
10. NotificationMapper
11. SystemSettingMapper
12. AttendanceAuditMapper

Mappers use manual field mapping and constructor-based dependency injection.

## 12. Mapper Design Principles

- No direct database access.
- No repository dependencies.
- No authentication or authorization decisions.
- No independent business calculations.
- Reusable nested DTO mapping.
- Explicit handling of optional relationships.
- Defensive collection handling where applicable.

Business services will supply calculated values, permission indicators and effective-date assignment information.

## 13. Security and Sensitive Data

Response DTOs are designed to avoid unnecessary exposure of internal entity fields.

The following information is excluded from ordinary public responses:

- Passwords and password hashes.
- Stored refresh-token hashes.
- Stored password-reset-token hashes.
- Internal supporting-document storage keys.

Credential-bearing DTOs use redacted string representations where implemented.

Access tokens are intentionally included in authentication responses. Secure refresh-token cookies, token rotation, authorization and document ownership checks will be implemented in later modules.

## 14. Attendance DTO Design

Attendance DTOs support:

- Bulk attendance marking.
- Attendance correction with change reasons.
- Optimistic locking versions.
- Daily attendance views.
- Attendance history.
- Attendance summaries.
- Full-day and half-day leave representation.
- Pending attendance representation.

Manual attendance marking accepts PRESENT, ABSENT and LATE.

ON_LEAVE and PENDING are managed through application workflows rather than accepted as ordinary manual marking values.

## 15. Leave DTO Design

Leave DTOs support:

- Full-day and half-day applications.
- Leave approval and rejection.
- Leave cancellation eligibility.
- Supporting-document availability.
- Leave history and usage summaries.
- Optimistic locking versions.

Overlapping leave detection, approval authorization and attendance synchronization remain service-layer responsibilities.

## 16. Assignment DTO Design

Assignment DTOs support effective-date-based learner and trainer assignments, learner transfers, assignment termination and batch roster responses.

Assignment overlap prevention, transfer transactions and batch eligibility checks will be enforced by the service and database layers.

## 17. Dashboard and Reporting Design

Dashboard DTOs provide structured responses for Admin, Trainer and Learner users.

Reporting DTOs support:

- Daily attendance reports.
- Monthly attendance reports.
- Individual learner reports.
- Batch reports.
- CSV and Excel export requests.
- Pagination and filtering.

Report calculations and export generation will be implemented in the reporting module.

## 18. Audit and Settings Design

Attendance audit DTOs represent old and new attendance values, change reasons, responsible users and timestamps.

System settings DTOs support individual and grouped configuration updates.

Setting-key whitelisting, strict value-type checks, authorization and audit policies remain service-layer responsibilities.

## 19. Testing Strategy

The implementation was verified through unit tests, integration tests, validation tests, mapper tests and serialization tests.

A dedicated PostgreSQL database named `attendance_test_db` is used for integration testing.

The Spring Boot starter test explicitly activates the test profile and verifies the connected database name.

## 20. Regression Test Results

| Test category | Passed |
|---|---:|
| Spring Boot context test | 1 |
| Common utilities and enums | 92 |
| Database and entity integration | 42 |
| Repository integration | 90 |
| Custom validators | 35 |
| DTO validation | 128 |
| Mapper tests | 77 |
| Sensitive data serialization | 20 |
| Total Java tests | 485 |
| Previously passed SQL tests | 20 |
| Cumulative distinct tests passed | 505 |

Full Java regression execution:

- Tests executed: 485
- Failures: 0
- Errors: 0
- Skipped: 0
- Build result: BUILD SUCCESS
- Execution time: 19.400 seconds

Following the Jackson compatibility correction, all 20 serialization tests were executed again successfully in 8.615 seconds. These repeated tests are not counted as additional distinct tests.

## 21. Database Integrity Verification

| Verification | Development database | Test database |
|---|---:|---:|
| Transactional records | 0 | 0 |
| System settings | 7 | 7 |
| Successful Flyway migrations | 7 | 7 |

All seven default settings were verified in both databases.

The development application also returned an UP status during the application health verification.

## 22. Compatibility Improvements

Deprecated Jackson test methods were replaced:

- `asText()` with `stringValue()`.
- `asBoolean()` with `booleanValue()`.

All affected serialization tests passed after the replacement, and the compiler no longer reported the previous deprecated API warning.

## 23. Known Warnings and Limitations

The following non-blocking warnings remain scheduled for build hardening:

- Maven repository metadata HTTP 401 warnings.
- Mockito dynamic Java agent compatibility warnings.

The current tests verify implemented components but do not establish complete application security or end-to-end functionality.

Pending responsibilities include:

- Authentication and role-based authorization.
- Service-layer business rules.
- Attendance percentage calculations and half-day policy.
- Transactional attendance and leave synchronization.
- Secure supporting-document access.
- Report generation and export protection.
- API integration and frontend integration.
- Performance and security testing.
- Stronger fail-fast test datasource protection.

## 24. Maintenance Guidelines

- Keep DTOs separate from database entities.
- Validate incoming requests before business processing.
- Keep business logic inside service components.
- Avoid exposing sensitive internal fields.
- Maintain backward-compatible API contracts where possible.
- Add regression tests when DTOs or validation rules change.
- Use the dedicated test database for integration testing.
- Never store database credentials in source control.
- Do not modify previously applied Flyway migrations.

## 25. Conclusion

The DTO, validation and mapping layer provides a structured foundation for the application's upcoming service and REST API layers.

The implementation has been compiled and verified through 485 Java tests, with zero failures, errors or skipped tests. Both databases retained their expected record counts and configuration.

The next development activity is Step 3.6 — Global Exception Handling.