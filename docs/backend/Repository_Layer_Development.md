# Repository Layer Development

## 1. Project Information

- **Project:** Calibo AI Academy Attendance and Leave Tracking System
- **Development Phase:** Phase 3 – Backend Development
- **Module:** Repository Layer
- **Status:** Implementation and integration testing completed
- **Technology:** Spring Data JPA, Hibernate and PostgreSQL

## 2. Objective

The repository layer provides a structured interface between the application service layer and the PostgreSQL database.

Its primary objectives are:

- Centralize database access.
- Reduce repetitive database operations.
- Support reusable queries.
- Enable pagination and filtering.
- Maintain transactional consistency.
- Support secure and scoped data retrieval.
- Provide data required for attendance reports and dashboards.

## 3. Technology Stack

| Technology | Version |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Hibernate ORM | 7.4.15.Final |
| PostgreSQL | 17.12 |
| Persistence Framework | Spring Data JPA |
| Database Migration | Flyway |
| Testing | JUnit and Spring Boot Test |
| Build Tool | Maven |

## 4. Repository Architecture

The application follows a modular layered architecture.

```text
Frontend
    |
REST Controller
    |
Service Layer
    |
Repository Layer
    |
JPA / Hibernate
    |
PostgreSQL Database
```

Repositories are organized within their respective feature packages rather than a single centralized repository package.

## 5. Repository Inventory

| No. | Repository | Responsibility |
|---:|---|---|
| 1 | UserRepository | Account retrieval, searching and duplicate detection |
| 2 | LearnerRepository | Learner profile management |
| 3 | TrainerRepository | Trainer profile management |
| 4 | BatchRepository | Batch retrieval and status filtering |
| 5 | LearnerBatchRepository | Learner assignments and transfer history |
| 6 | TrainerBatchRepository | Trainer assignments and batch scope |
| 7 | AttendanceRepository | Attendance retrieval and reporting |
| 8 | AttendanceAuditLogRepository | Attendance correction history |
| 9 | LeaveApplicationRepository | Leave requests and overlap detection |
| 10 | LeaveApprovalRepository | Leave decisions and reviewer history |
| 11 | HolidayRepository | Global and batch-specific holidays |
| 12 | NotificationRepository | User notification management |
| 13 | SystemSettingRepository | Configurable application policies |
| 14 | PasswordResetTokenRepository | Password recovery token management |
| 15 | RefreshTokenRepository | Session token rotation and revocation |

## 6. Repository Package Structure

```text
com/calibo/attendance/
├── user/repository/
├── learner/repository/
├── trainer/repository/
├── batch/repository/
├── assignment/repository/
├── attendance/repository/
├── audit/repository/
├── leave/repository/
├── holiday/repository/
├── notification/repository/
├── settings/repository/
└── auth/repository/
```

## 7. Common Repository Capabilities

All repository interfaces extend JpaRepository.

The common capabilities include:

- Entity persistence and retrieval.
- Derived query methods.
- Custom JPQL queries.
- Pagination and sorting.
- Conditional filtering.
- Aggregate queries.
- Transactional updates.
- Pessimistic locking where required.

SystemSettingRepository uses a String primary key. The remaining repositories use Long primary keys.

## 8. Search and Pagination

Search functionality is implemented for users, learners, trainers and batches.

Search queries support case-insensitive text matching and optional filters.

The LOCATE function is used to treat search keywords literally rather than interpreting SQL wildcard characters.

Page and Pageable support controlled retrieval of large datasets.

Pagination limits and input normalization will be enforced in the service layer.

## 9. Assignment Management

Learner and trainer repositories support:

- Current and historical assignments.
- Date-based assignment retrieval.
- Assignment overlap detection.
- Active learner roster retrieval.
- Trainer-to-batch scope verification.
- Assignment locking during updates.

Assignment start and end dates are inclusive.

An open-ended assignment is not automatically considered effective before its starting date.

## 10. Attendance and Audit Management

AttendanceRepository supports:

- Daily batch attendance.
- Individual attendance history.
- Date-range filtering.
- Attendance status counts.
- Batch attendance summaries.
- Business-key lookup.
- Lock-enabled attendance retrieval.

AttendanceAuditLogRepository supports:

- Attendance correction history.
- Learner-specific audit history.
- Batch-specific audit history.
- Reviewer-based audit retrieval.

Attendance percentage calculations will be implemented in the service layer.

Audit records are intended to remain append-only.

## 11. Leave Management

Leave repositories support:

- Pending leave retrieval.
- Individual leave history.
- Leave status filtering.
- Overlapping leave detection.
- Learner ownership queries.
- Trainer-scoped leave retrieval.
- Final approval and rejection history.
- Lock-enabled leave retrieval.

Authorization and automatic attendance synchronization will be implemented in the service layer.

## 12. Holiday Management

HolidayRepository supports global and batch-specific holidays.

Distinct holiday date retrieval prevents duplicate calendar exclusions when global and batch-specific holidays occur on the same date.

## 13. Notification Management

NotificationRepository supports:

- User-specific notification retrieval.
- Unread notification counts.
- Notification category filtering.
- Individual read-status updates.
- Bulk read-status updates.

Notification updates are restricted by the supplied user identifier.

The service layer must derive this identifier from the authenticated user.

## 14. System Settings

SystemSettingRepository supports:

- Individual setting retrieval.
- Multiple setting retrieval.
- Prefix-based setting retrieval.
- Ordered setting listings.
- Lock-enabled configuration updates.

The original seven system settings remain unchanged after integration testing.

## 15. Authentication Token Management

PasswordResetTokenRepository supports:

- Token hash retrieval.
- Expiration checks through conditional queries.
- Single-use token consumption.
- Unused token deletion.
- Expired token cleanup.

RefreshTokenRepository supports:

- Token hash retrieval.
- Conditional token consumption for rotation.
- Individual token revocation.
- User-wide token revocation.
- Expired token cleanup.

Conditional update queries prevent repeated successful consumption of the same token.

Complete authentication workflows, secure token generation and transactional coordination will be implemented in subsequent stages.

## 16. Concurrency and Transaction Management

Pessimistic write locks are provided for selected account, profile, assignment, attendance, leave, setting and token operations.

Attendance and leave entities also use optimistic version tracking.

Lock-enabled repository methods must execute within an appropriate transaction.

Concurrent multi-transaction behavior remains subject to further testing.

## 17. Integration Test Architecture

A shared RepositoryTestSupport class provides reusable test fixtures and database verification.

All repository integration tests execute using the test profile and dedicated attendance_test_db database.

Transactional test execution rolls back temporary records.

## 18. Repository Integration Test Results

| Test Class | Tests | Passed | Failed |
|---|---:|---:|---:|
| UserRepositoryIntegrationTest | 10 | 10 | 0 |
| ProfileRepositoryIntegrationTest | 11 | 11 | 0 |
| BatchAssignmentRepositoryIntegrationTest | 14 | 14 | 0 |
| AttendanceAuditRepositoryIntegrationTest | 8 | 8 | 0 |
| LeaveRepositoryIntegrationTest | 9 | 9 | 0 |
| SupportingRepositoryIntegrationTest | 12 | 12 | 0 |
| AuthTokenRepositoryIntegrationTest | 14 | 14 | 0 |
| **Total** | **78** | **78** | **0** |

All seven repository integration test classes passed successfully.

## 19. Combined Regression Results

| Testing Category | Passed |
|---|---:|
| Common component unit tests | 92 |
| Existing database and entity integration tests | 54 |
| Repository integration tests | 78 |
| **Combined Java tests** | **224** |
| Previously executed PostgreSQL smoke tests | 20 |
| **Cumulative distinct test scenarios** | **244** |

Combined Maven execution:

- Tests executed: 224
- Failures: 0
- Errors: 0
- Skipped: 0
- Build result: BUILD SUCCESS
- Execution time: 37.930 seconds

The original generated Spring Boot starter test was intentionally excluded from this selected regression run.

## 20. Database Verification

| Verification | Test Database | Development Database |
|---|---:|---:|
| Transactional records | 0 | 0 |
| System settings | 7 | 7 |
| Successful Flyway migrations | 7 | 7 |
| Original settings preserved | Yes | Yes |

Post-test verification confirmed that temporary records were rolled back and the development database retained its expected baseline.

## 21. Application Health

The development application returned:

```text
groups                status
------                ------
{liveness, readiness} UP
```

The development backend remained operational following repository integration testing.

## 22. Source Code Inventory

| Component | Count |
|---|---:|
| Main Java source files | 45 |
| Test Java source files | 21 |
| Total Java source files | 66 |
| Repository interfaces | 15 |
| Repository integration test classes | 7 |
| Shared repository test support classes | 1 |
| Empty Java files | 0 |

## 23. Known Limitations and Future Improvements

The following activities remain pending:

- Concurrent multi-transaction testing.
- Repository query performance benchmarking.
- Complete individual repository method coverage.
- Service-layer transaction coordination.
- Role-based authorization.
- Automatic attendance and leave synchronization.
- Attendance percentage calculations.
- Production database access restrictions.
- Mockito Java agent configuration improvement.
- Investigation of non-blocking Maven metadata warnings.
- Safe test-profile configuration for the original starter test.

Repository integration testing does not independently establish production readiness.

## 24. Conclusion

The repository layer has been successfully implemented using Spring Data JPA and PostgreSQL.

All 15 repository interfaces were discovered and initialized successfully.

All 78 repository integration tests and 146 previously implemented Java tests passed during the combined regression execution.

The database baseline and default configuration were preserved.

The repository layer provides the foundation for DTO validation, authentication, business services, REST APIs and reporting functionality.