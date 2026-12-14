
# Database Testing Report

## Calibo AI Academy Attendance and Leave Tracking System

## 1. Test Overview

| Property | Details |
|---|---|
| Testing date | 14 December 2026 |
| Testing type | Manual database smoke testing |
| Database | attendance_db |
| Database engine | PostgreSQL 17.12 |
| Database user | attendance_app |
| Schema version | Flyway V7 |
| Testing tool | PostgreSQL psql |
| Application tables | 15 |
| Planned test cases | 20 |
| Passed | 20 |
| Failed | 0 |
| Pass percentage | 100% |

The pass percentage applies only to the executed manual
database smoke tests, not to the entire application.

## 2. Testing Objectives

- Verify successful insertion of valid records.
- Verify primary and foreign key relationships.
- Verify unique constraints.
- Verify check constraints.
- Verify exclusion constraints.
- Verify learner and trainer role consistency.
- Verify attendance and leave relationships.
- Verify attendance audit record storage.
- Verify automatic timestamp updates.
- Verify transaction rollback and test data cleanup.
- Verify Spring Boot database connectivity.

## 3. Testing Environment

| Component | Version or Configuration |
|---|---|
| Operating system | Windows 11 |
| Database server | PostgreSQL 17.12 |
| Database host | localhost |
| Database port | 5432 |
| Backend | Spring Boot 4.2.0 |
| Java | Java 21 |
| Migration tool | Flyway |
| Database schema | public |
| Database extension | btree_gist |

Database credentials were not included in the test report.

## 4. Testing Methodology

The database was tested directly using SQL statements
executed through the PostgreSQL command-line client.

The following approach was used:

1. Verify the initial database state.
2. Start a database transaction using BEGIN.
3. Insert fictional test records.
4. Execute positive test cases.
5. Execute negative test cases using SAVEPOINT.
6. Verify expected constraint violations.
7. Roll back failed operations to their savepoints.
8. Verify attendance and leave relationships.
9. Verify audit record storage and timestamp updates.
10. Roll back the complete test transaction.
11. Verify that temporary records were removed.

No real learner information or production credentials
were used during testing.

## 5. Test Data

### 5.1 User Accounts

| Username | Role | Purpose |
|---|---|---|
| test_admin | ADMIN | Administrator testing |
| test_trainer | TRAINER | Trainer testing |
| test_learner1 | LEARNER | Learner testing |
| test_learner2 | LEARNER | Learner testing |

The password_hash values were temporary placeholders.

They were not real password hashes and were not intended
for authentication testing.

### 5.2 Learner Profiles

| Learner Code | Name |
|---|---|
| TEST-L001 | Test Learner One |
| TEST-L002 | Test Learner Two |

### 5.3 Trainer Profile

| Trainer Code | Specialization |
|---|---|
| TEST-T001 | Java Full Stack Development |

### 5.4 Batches

| Batch Code | Batch Name | Course |
|---|---|---|
| TEST-B001 | Test Batch A | Java Full Stack Development |
| TEST-B002 | Test Batch B | Python Full Stack Development |

Both learners were assigned to Test Batch A.

The trainer was assigned to both test batches.

## 6. Test Case Results

| Test ID | Test Scenario | Expected Result | Actual Result | Status |
|---|---|---|---|---|
| TC01 | Create valid user accounts | Records inserted | Four accounts created | PASS |
| TC02 | Insert duplicate username with different letter case | Reject duplicate | Unique index violation | PASS |
| TC03 | Insert duplicate email with different letter case | Reject duplicate | Unique index violation | PASS |
| TC04 | Insert unsupported user role | Reject invalid role | Check constraint violation | PASS |
| TC05 | Create profiles using incorrect account roles | Reject invalid profiles | Composite foreign key violations | PASS |
| TC06 | Create valid batches | Records inserted | Two batches created | PASS |
| TC07 | Create batch with invalid date range | Reject invalid dates | Check constraint violation | PASS |
| TC08 | Insert invalid or duplicate working days | Reject invalid schedule | Check constraint violations | PASS |
| TC09 | Create overlapping learner assignments | Reject overlapping assignment | Exclusion constraint violation | PASS |
| TC10 | Create overlapping trainer assignments for the same batch | Reject overlapping assignment | Exclusion constraint violation | PASS |
| TC11 | Insert valid attendance records | Records inserted | Two attendance records created | PASS |
| TC12 | Insert duplicate daily attendance | Reject duplicate attendance | Unique constraint violation | PASS |
| TC13 | Insert unsupported attendance status | Reject invalid status | Check constraint violation | PASS |
| TC14 | Create valid full-day and half-day leave requests | Records inserted | Two pending requests created | PASS |
| TC15 | Create half-day leave covering multiple dates | Reject invalid request | Check constraint violation | PASS |
| TC16 | Create overlapping approved leave | Reject overlapping leave | Exclusion constraint violation | PASS |
| TC17 | Create duplicate final leave decision | Reject duplicate decision | Unique constraint violation | PASS |
| TC18 | Link attendance to another learner's leave | Reject incorrect ownership | Composite foreign key violation | PASS |
| TC19 | Update a record with an incorrect updated_at value | Trigger replaces timestamp | Trigger returned expected timestamp | PASS |
| TC20 | Roll back complete test transaction | Remove temporary records | All temporary records removed | PASS |

TC05 and TC08 each contained two negative sub-tests.

The report groups these sub-tests under their original
test case identifiers.

## 7. Constraint Verification Evidence

| Test ID | Constraint or Index |
|---|---|
| TC02 | uq_users_username |
| TC03 | uq_users_email |
| TC04 | chk_users_role |
| TC05A | fk_learners_user_role |
| TC05B | fk_trainers_user_role |
| TC07 | chk_batches_dates |
| TC08A | chk_batches_working_days |
| TC08B | chk_batches_unique_working_days |
| TC09 | ex_learner_batch_overlap |
| TC10 | ex_trainer_batch_overlap |
| TC12 | uq_attendance_learner_batch_date |
| TC13 | chk_attendance_status |
| TC15 | chk_leave_applications_half_day |
| TC16 | ex_approved_leave_overlap |
| TC17 | uq_leave_final_decision |
| TC18 | fk_attendance_leave_learner |

The constraint violations were expected results.

Each negative test was recovered using a savepoint,
allowing the remaining tests to continue.

## 8. Attendance Verification

### 8.1 Initial Attendance

| Learner Code | Attendance Status | Leave Fraction |
|---|---|---|
| TEST-L001 | PRESENT | 0.0 |
| TEST-L002 | ABSENT | 0.0 |

Two valid attendance records were inserted successfully.

Duplicate attendance and unsupported attendance statuses
were rejected by PostgreSQL.

### 8.2 Attendance After Leave Approval

| Learner Code | Attendance Status | Leave Fraction |
|---|---|---|
| TEST-L001 | PRESENT | 0.0 |
| TEST-L002 | ON_LEAVE | 1.0 |

The second learner's attendance was manually updated
after the full-day leave application was approved.

The attendance record successfully referenced the
corresponding leave application.

An attempt to reference another learner's leave request
was rejected by the composite foreign key.

## 9. Leave Management Verification

| Learner Code | Leave Type | From Date | To Date | Final Status |
|---|---|---|---|---|
| TEST-L001 | HALF_DAY | 2026-12-15 | 2026-12-15 | PENDING |
| TEST-L002 | FULL_DAY | 2026-12-14 | 2026-12-14 | APPROVED |

Verified operations:

- Creation of valid leave requests.
- Rejection of invalid half-day date ranges.
- Storage of an approved leave decision.
- Prevention of overlapping approved leave.
- Prevention of duplicate final decisions.
- Validation of attendance-leave ownership.

The leave approval and attendance update were performed
manually using SQL.

Automatic leave processing has not yet been implemented
or tested through Spring Boot services.

## 10. Attendance Audit Verification

An attendance audit record was manually inserted for
the second learner.

| Property | Recorded Value |
|---|---|
| Learner code | TEST-L002 |
| Previous status | ABSENT |
| Updated status | ON_LEAVE |
| Changed by | Test Administrator |
| Change reason | Attendance updated after leave approval |
| Previous values | Stored as JSONB |
| Updated values | Stored as JSONB |
| Timestamp | Automatically recorded |

The audit record was successfully retrieved using joins
between attendance, learners, users and audit tables.

This verifies audit record storage and relationships.

It does not verify automatic or mandatory audit creation.

## 11. Timestamp Trigger Verification

The users table was updated with:

- A modified full name.
- An intentionally outdated updated_at timestamp.

The BEFORE UPDATE trigger replaced the supplied timestamp
with CURRENT_TIMESTAMP.

Observed result:

trigger_working = true

The users timestamp trigger passed the functional test.

All seven timestamp triggers were verified to exist,
but only the users trigger was individually exercised
during this manual smoke test.

## 12. Transaction Rollback Verification

### 12.1 Temporary Records Before Rollback

| Table | Record Count |
|---|---:|
| users | 4 |
| learners | 2 |
| trainers | 1 |
| batches | 2 |
| learner_batches | 2 |
| trainer_batches | 2 |
| attendance | 2 |
| leave_applications | 2 |
| leave_approvals | 1 |
| attendance_audit_logs | 1 |
| Total | 19 |

### 12.2 Cleanup Operation

The complete test transaction was rolled back using:

ROLLBACK;

### 12.3 Database State After Rollback

| Table | Record Count |
|---|---:|
| users | 0 |
| learners | 0 |
| trainers | 0 |
| batches | 0 |
| learner_batches | 0 |
| trainer_batches | 0 |
| attendance | 0 |
| attendance_audit_logs | 0 |
| leave_applications | 0 |
| leave_approvals | 0 |
| holidays | 0 |
| notifications | 0 |
| password_reset_tokens | 0 |
| refresh_tokens | 0 |
| system_settings | 7 |
| flyway_schema_history | 7 |

All temporary test records were removed successfully.

The seven original system settings and seven successful
Flyway migration records were preserved.

PostgreSQL identity sequences may advance even when
transactions are rolled back. Gaps in generated identifiers
are normal and do not indicate data corruption.

## 13. Schema Verification

| Component | Verified Count |
|---|---:|
| Application tables | 15 |
| Infrastructure tables | 1 |
| Successful Flyway migrations | 7 |
| Exclusion constraints | 3 |
| Explicit non-unique performance indexes | 22 |
| Additional unique indexes | 4 |
| Timestamp triggers | 7 |
| Custom functions | 2 |
| Default system settings | 7 |

The btree_gist PostgreSQL extension was installed
and available.

## 14. Spring Boot Connectivity Testing

The backend was started using:

mvnw.cmd spring-boot:run

Observed results:

- PostgreSQL connection established successfully.
- HikariCP connection pool initialized.
- Flyway validated all seven migrations.
- Hibernate initialized successfully.
- Embedded Tomcat started on port 8080.
- Spring Boot application started successfully.

### Health Endpoint

GET http://localhost:8080/actuator/health

Expected HTTP status: 200

Actual HTTP status: 200

Application health status: UP

### Restart Verification

The backend was stopped and restarted.

After restarting:

- PostgreSQL connectivity remained successful.
- Flyway confirmed that schema version 7 was up to date.
- Previously applied migrations were not executed again.
- The health endpoint returned HTTP 200 and UP.

Result: PASS

These checks verify application startup and connectivity.

They do not verify business APIs, authentication or
JPA entity mappings, which are not yet implemented.

## 15. Test Result Summary

| Category | Result |
|---|---|
| Valid record insertion | PASS |
| Account uniqueness | PASS |
| User role validation | PASS |
| Profile-role consistency | PASS |
| Batch date validation | PASS |
| Working-day validation | PASS |
| Assignment overlap prevention | PASS |
| Attendance uniqueness | PASS |
| Attendance status validation | PASS |
| Leave date validation | PASS |
| Approved leave overlap prevention | PASS |
| Duplicate leave decision prevention | PASS |
| Attendance-leave ownership | PASS |
| Audit record storage | PASS |
| Tested timestamp trigger | PASS |
| Transaction rollback | PASS |
| Database connectivity | PASS |
| Backend health and restart | PASS |

## 16. Testing Limitations

The current testing phase validates selected database
constraints, relationships and infrastructure behavior.

The following areas require additional testing:

- Password hashing and authentication.
- JWT access and refresh token handling.
- Role-based access control.
- Trainer batch authorization.
- Learner data isolation.
- Automatic attendance and leave integration.
- Mandatory attendance audit creation.
- Attendance percentage calculation.
- Half-day attendance calculation.
- Holiday and notification workflows.
- Password reset and token expiration.
- All timestamp triggers individually.
- All remaining supporting-table constraints.
- JPA optimistic locking.
- Concurrent attendance submissions.
- Concurrent leave approvals.
- REST API integration.
- Frontend validation and usability.
- Performance testing with representative data.
- Production security and deployment testing.

The current 100% pass rate must not be interpreted
as complete application test coverage.

## 17. Future Testing Strategy

The project will introduce:

- JUnit unit tests.
- Spring Boot integration tests.
- PostgreSQL integration tests.
- Testcontainers-based database testing.
- REST API testing using Postman.
- Authentication and authorization tests.
- Transaction and concurrency tests.
- Frontend component tests.
- End-to-end workflow tests.
- Performance and security testing.
- Automated CI testing.

A reusable SQL smoke test script will be maintained at:

database/tests/database_smoke_tests.sql

## 18. Conclusion

All 20 planned manual database smoke tests passed.

The database successfully accepted valid records,
rejected tested invalid records, maintained the tested
relationships and supported transaction rollback.

Spring Boot successfully connected to PostgreSQL
and remained healthy after restarting.

The database foundation is ready for backend entity,
repository and business service development.

Full application acceptance remains dependent on
implementation and testing of the remaining requirements.

## 19. References

- Calibo AI Academy Attendance and Leave Tracking System BRD.
- PostgreSQL manual test execution logs, 14 December 2026.
- Flyway migrations V1 through V7.
- ER_Diagram.md
- Database_Schema.md
- Data_Dictionary.md
- Business_Rules.md
- Physical_Schema.sql

## 20. Automated Smoke Test Execution

| Property | Actual Result |
|---|---|
| Execution date | 14 December 2026 |
| Test script | database/tests/database_smoke_tests.sql |
| Planned tests | 20 |
| Passed | 20 |
| Failed | 0 |
| Pass percentage | 100% |
| Additional audit storage check | PASS |
| Transaction rollback | Successful |
| Temporary record cleanup | Successful |
| Process exit code | 0 |

All twenty automated smoke tests executed successfully.

The script verified the expected constraint violations,
attendance and leave relationships, audit record storage,
timestamp trigger behavior and transaction rollback.

The reusable SQL smoke testing script is now implemented
and verified against the local V7 database.

These results supplement the earlier manual test results.

They do not represent complete application test coverage.
