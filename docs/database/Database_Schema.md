
# Relational Database Schema

## Calibo AI Academy Attendance and Leave Tracking System

## 1. Database Overview

| Property | Value |
|---|---|
| Database engine | PostgreSQL |
| Database version | 17.12 |
| Database name | attendance_db |
| Schema | public |
| Migration tool | Flyway |
| Schema version | 7 |
| Application tables | 15 |
| Infrastructure tables | 1 |
| Character encoding | UTF-8 |

The database follows a relational architecture with separate
tables for user management, batch management, attendance,
leave management, authentication and supporting operations.

## 2. Schema Notation

- PK: Primary Key
- FK: Foreign Key
- UK: Unique Key
- NN: Not Null
- NULL: Optional value
- BIGINT: 64-bit integer
- TIMESTAMPTZ: Timestamp with time zone
- JSONB: PostgreSQL binary JSON

## 3. Relational Schema

### 3.1 User Management

#### users

users(
    id PK,
    username UK,
    email UK,
    password_hash,
    full_name,
    phone,
    role,
    is_active,
    last_login_at,
    created_at,
    updated_at
)

Purpose:
Stores common account information for administrators,
trainers and learners.

Constraints:
- Username and email are case-insensitively unique.
- Allowed roles: ADMIN, TRAINER, LEARNER.
- Accounts support activation and deactivation.
- Username and email format checks are enforced.

#### learners

learners(
    id PK,
    user_id FK UK,
    learner_code UK,
    institution,
    enrollment_date,
    created_at,
    updated_at,
    user_role
)

Foreign keys:
- user_id references users(id).
- (user_id, user_role) references users(id, role).

Purpose:
Stores learner-specific profile information.

#### trainers

trainers(
    id PK,
    user_id FK UK,
    trainer_code UK,
    specialization,
    joining_date,
    created_at,
    updated_at,
    user_role
)

Foreign keys:
- user_id references users(id).
- (user_id, user_role) references users(id, role).

Purpose:
Stores trainer-specific profile information.

### 3.2 Batch Management

#### batches

batches(
    id PK,
    batch_code UK,
    batch_name,
    course_name,
    start_date,
    end_date,
    status,
    working_days,
    created_by FK,
    created_at,
    updated_at
)

Foreign key:
- created_by references users(id).

Constraints:
- End date cannot precede start date.
- Working days must contain unique values from 1 to 7.
- Default working days are Monday to Friday.
- Allowed statuses: ACTIVE, COMPLETED, INACTIVE.

#### learner_batches

learner_batches(
    id PK,
    learner_id FK,
    batch_id FK,
    assigned_from,
    assigned_to,
    assigned_by FK,
    created_at
)

Foreign keys:
- learner_id references learners(id).
- batch_id references batches(id).
- assigned_by references users(id).

Composite unique key:
- (learner_id, batch_id, assigned_from)

Constraints:
- Overlapping learner assignments are prohibited.
- Only one open-ended assignment per learner is allowed.
- Assignment end date cannot precede start date.

Purpose:
Maintains current and historical learner batch assignments.

#### trainer_batches

trainer_batches(
    id PK,
    trainer_id FK,
    batch_id FK,
    assigned_from,
    assigned_to,
    assigned_by FK,
    created_at
)

Foreign keys:
- trainer_id references trainers(id).
- batch_id references batches(id).
- assigned_by references users(id).

Composite unique key:
- (trainer_id, batch_id, assigned_from)

Constraints:
- Trainers can be assigned to multiple batches.
- Overlapping assignments for the same trainer and batch
  are prohibited.
- Assignment end date cannot precede start date.

### 3.3 Attendance Management

#### attendance

attendance(
    id PK,
    learner_id FK,
    batch_id FK,
    attendance_date,
    status,
    leave_fraction,
    leave_application_id FK,
    marked_by FK,
    remarks,
    created_at,
    updated_at,
    version
)

Foreign keys:
- learner_id references learners(id).
- batch_id references batches(id).
- leave_application_id references leave_applications(id).
- marked_by references users(id).
- (leave_application_id, learner_id) references
  leave_applications(id, learner_id).

Composite unique key:
- (learner_id, batch_id, attendance_date)

Allowed statuses:
- PRESENT
- ABSENT
- LATE
- ON_LEAVE
- PENDING

Allowed leave fractions:
- 0.0: No leave
- 0.5: Half-day leave
- 1.0: Full-day leave

Purpose:
Stores daily learner attendance and associated leave details.

#### attendance_audit_logs

attendance_audit_logs(
    id PK,
    attendance_id FK,
    old_status,
    new_status,
    old_values,
    new_values,
    changed_by FK,
    change_reason,
    changed_at
)

Foreign keys:
- attendance_id references attendance(id).
- changed_by references users(id).

Purpose:
Maintains attendance modification history, previous values,
updated values, responsible user and reason for modification.

### 3.4 Leave Management

#### leave_applications

leave_applications(
    id PK,
    learner_id FK,
    leave_type,
    from_date,
    to_date,
    reason,
    document_key,
    status,
    submitted_at,
    updated_at,
    version
)

Foreign key:
- learner_id references learners(id).

Additional composite unique key:
- (id, learner_id)

Allowed leave types:
- FULL_DAY
- HALF_DAY

Allowed statuses:
- PENDING
- APPROVED
- REJECTED
- CANCELLED

Constraints:
- Leave end date cannot precede start date.
- Half-day leave must cover a single date.
- Overlapping approved leave is prohibited.
- Leave reason cannot be empty.

#### leave_approvals

leave_approvals(
    id PK,
    leave_application_id FK UK,
    reviewed_by FK,
    decision,
    remarks,
    reviewed_at
)

Foreign keys:
- leave_application_id references leave_applications(id).
- reviewed_by references users(id).

Allowed decisions:
- APPROVED
- REJECTED

Constraint:
- Each leave application can have at most one final decision.

### 3.5 Supporting Modules

#### holidays

holidays(
    id PK,
    holiday_name,
    holiday_date,
    batch_id FK,
    description,
    created_by FK,
    created_at
)

Foreign keys:
- batch_id references batches(id).
- created_by references users(id).

Composite unique key:
- (holiday_date, batch_id)

A NULL batch_id represents a global holiday.

The unique constraint treats NULL batch IDs as equal,
preventing duplicate global holidays on the same date.

#### notifications

notifications(
    id PK,
    user_id FK,
    title,
    message,
    type,
    is_read,
    read_at,
    created_at
)

Foreign key:
- user_id references users(id).

Allowed notification types:
- ATTENDANCE
- LEAVE
- BATCH
- ACCOUNT
- SYSTEM

Purpose:
Stores user-specific notifications and read status.

#### system_settings

system_settings(
    setting_key PK,
    setting_value,
    description,
    updated_by FK,
    updated_at
)

Foreign key:
- updated_by references users(id).

Purpose:
Stores configurable application policies using JSONB values.

### 3.6 Authentication Support

#### password_reset_tokens

password_reset_tokens(
    id PK,
    user_id FK,
    token_hash UK,
    expires_at,
    used_at,
    created_at
)

Foreign key:
- user_id references users(id).

Purpose:
Supports password reset token storage and expiration tracking.

#### refresh_tokens

refresh_tokens(
    id PK,
    user_id FK,
    token_hash UK,
    expires_at,
    revoked_at,
    created_at
)

Foreign key:
- user_id references users(id).

Purpose:
Supports refresh token storage, expiration and revocation.

## 4. Database Integrity

The implemented schema includes:

- 15 primary keys.
- 27 foreign key constraints.
- Unique and composite unique constraints.
- Check constraints.
- Three exclusion constraints.
- Case-insensitive account uniqueness.
- Role-specific profile validation.
- Attendance-leave ownership validation.
- Restricted deletion of referenced records.

All application tables except system_settings use
BIGINT identity primary keys.

## 5. Database Indexing

The schema includes 22 explicitly created performance
indexes and four additional unique indexes.

Indexes support:

- User role and account status filtering.
- Batch status filtering.
- Learner and trainer assignment queries.
- Daily and monthly attendance queries.
- Leave status and history queries.
- Attendance audit history.
- Notification retrieval.
- Authentication token lookup and expiration queries.

Additional indexes are automatically created by PostgreSQL
for primary key, unique and exclusion constraints.

Index performance must be evaluated with representative
data during later performance testing.

## 6. Database Functions and Triggers

### Functions

1. has_unique_working_days()
   Validates that working-day values are not duplicated.

2. set_updated_at()
   Assigns the current transaction timestamp when a record
   is updated.

### Timestamp Triggers

Automatic updated_at triggers are installed on:

- users
- learners
- trainers
- batches
- attendance
- leave_applications
- system_settings

## 7. Default System Settings

| Setting | Default value |
|---|---|
| attendance.correction_window_days | 3 |
| leave.trainer_approval_enabled | false |
| leave.allow_past_date_application | false |
| batch.allow_multiple_trainers | true |
| batch.default_working_days | [1,2,3,4,5] |
| application.timezone | Asia/Kolkata |
| notifications.enabled | true |

These are initial configurable application policies.

The backend must read and enforce these settings.

## 8. Database Security Design

- A dedicated PostgreSQL application account is used.
- Database credentials are supplied through environment variables.
- Password and token columns are designed to store hashes.
- Foreign keys protect referenced records from deletion.
- User roles are restricted to supported values.
- Attendance and leave records contain version columns
  intended for optimistic locking.

Password hashing, JWT authentication, role-based access,
token rotation and authorization require backend implementation.

## 9. Database Migration Management

| Version | Description |
|---|---|
| V1 | Create user tables |
| V2 | Create batch tables |
| V3 | Create leave tables |
| V4 | Create attendance tables |
| V5 | Create supporting tables |
| V6 | Create constraints and indexes |
| V7 | Insert default settings |

Flyway migrations are stored in:

backend/src/main/resources/db/migration/

Previously applied migrations must not be modified.

Future schema changes must use new versioned migrations,
starting from V8.

## 10. Physical Schema Reference

The actual PostgreSQL schema snapshot is available in:

docs/database/Physical_Schema.sql

This file was exported using pg_dump in schema-only mode.

It excludes table data, ownership statements, privilege
statements and the Flyway history table.

The physical schema snapshot is intended for documentation
and inspection. It must not replace Flyway migrations.

## 11. Implementation and Verification Status

Completed:

- PostgreSQL database creation.
- All seven Flyway migrations.
- Creation of 15 application tables.
- Database constraints and indexes.
- Twenty planned manual database smoke tests.
- Temporary test data cleanup.
- Spring Boot database connectivity.
- Backend health and restart verification.

Pending:

- JPA entity and repository implementation.
- Authentication and authorization.
- Automatic attendance and leave integration.
- Mandatory attendance audit logging.
- Attendance percentage calculations.
- Final half-day attendance calculation policy.
- Automated integration and concurrency testing.
- Performance testing with representative data.

## 12. Related Documentation

- ER_Diagram.md
- Data_Dictionary.md
- Business_Rules.md
- Database_Test_Report.md
- Database_Setup.md
- Physical_Schema.sql
