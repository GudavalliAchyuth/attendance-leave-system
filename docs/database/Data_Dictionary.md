
# Database Data Dictionary

## Calibo AI Academy Attendance and Leave Tracking System

## 1. Overview

This document describes all 15 application tables in the
attendance_db PostgreSQL database, through Flyway version V7.

## 2. Abbreviations

- PK: Primary Key
- FK: Foreign Key
- UK: Unique Key
- NN: NOT NULL
- NULL: Nullable column
- IDENTITY: Automatically generated identifier
- TIMESTAMPTZ: Timestamp with time zone
- JSONB: PostgreSQL binary JSON
- CURRENT_TIMESTAMP: Current transaction timestamp
- None: No explicit default value

## 3. User Management

### 3.1 users

Purpose: Stores common account and authentication information.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; unique user identifier |
| username | VARCHAR(100) | No | None | Case-insensitive unique login name |
| email | VARCHAR(255) | No | None | Case-insensitive unique email |
| password_hash | VARCHAR(255) | No | None | Hashed account password |
| full_name | VARCHAR(150) | No | None | Full name of the user |
| phone | VARCHAR(20) | Yes | None | Contact number |
| role | VARCHAR(20) | No | None | ADMIN, TRAINER or LEARNER |
| is_active | BOOLEAN | No | true | Account activation status |
| last_login_at | TIMESTAMPTZ | Yes | None | Most recent successful login |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Account creation time |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |

### 3.2 learners

Purpose: Stores learner-specific profile information.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; learner identifier |
| user_id | BIGINT | No | None | FK to users; unique |
| learner_code | VARCHAR(50) | No | None | Unique learner code |
| institution | VARCHAR(200) | Yes | None | Educational institution |
| enrollment_date | DATE | No | None | Learner enrollment date |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Profile creation time |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |
| user_role | VARCHAR(20) | Yes* | Generated LEARNER | Role validation column |

*The generated user_role column has no explicit NOT NULL
constraint, but its generated expression always returns LEARNER.

### 3.3 trainers

Purpose: Stores trainer-specific profile information.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; trainer identifier |
| user_id | BIGINT | No | None | FK to users; unique |
| trainer_code | VARCHAR(50) | No | None | Unique trainer code |
| specialization | VARCHAR(150) | Yes | None | Trainer specialization |
| joining_date | DATE | Yes | None | Trainer joining date |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Profile creation time |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |
| user_role | VARCHAR(20) | Yes* | Generated TRAINER | Role validation column |

*The generated user_role column always returns TRAINER,
although no explicit NOT NULL constraint is declared.

## 4. Batch Management

### 4.1 batches

Purpose: Stores training batch information and working schedules.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; batch identifier |
| batch_code | VARCHAR(50) | No | None | Unique batch code |
| batch_name | VARCHAR(150) | No | None | Batch display name |
| course_name | VARCHAR(150) | No | None | Training course name |
| start_date | DATE | No | None | Batch commencement date |
| end_date | DATE | No | None | Batch completion date |
| status | VARCHAR(20) | No | ACTIVE | Current batch status |
| working_days | SMALLINT[] | No | [1,2,3,4,5] | Scheduled working weekdays |
| created_by | BIGINT | No | None | FK to users; batch creator |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Creation time |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |

### 4.2 learner_batches

Purpose: Maintains learner batch assignment history.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; assignment identifier |
| learner_id | BIGINT | No | None | FK to learners |
| batch_id | BIGINT | No | None | FK to batches |
| assigned_from | DATE | No | None | Assignment start date |
| assigned_to | DATE | Yes | None | Inclusive end date; NULL means open-ended |
| assigned_by | BIGINT | No | None | FK to users; assigning user |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Assignment creation time |

### 4.3 trainer_batches

Purpose: Maintains trainer batch assignment history.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; assignment identifier |
| trainer_id | BIGINT | No | None | FK to trainers |
| batch_id | BIGINT | No | None | FK to batches |
| assigned_from | DATE | No | None | Assignment start date |
| assigned_to | DATE | Yes | None | Inclusive end date; NULL means open-ended |
| assigned_by | BIGINT | No | None | FK to users; assigning user |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Assignment creation time |

## 5. Attendance Management

### 5.1 attendance

Purpose: Stores daily learner attendance and leave information.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; attendance identifier |
| learner_id | BIGINT | No | None | FK to learners |
| batch_id | BIGINT | No | None | FK to batches |
| attendance_date | DATE | No | None | Attendance date |
| status | VARCHAR(20) | No | PENDING | Attendance status |
| leave_fraction | NUMERIC(2,1) | No | 0.0 | Fraction of day covered by leave |
| leave_application_id | BIGINT | Yes | None | FK to leave_applications |
| marked_by | BIGINT | Yes | None | FK to users; attendance marker |
| remarks | TEXT | Yes | None | Additional attendance comments |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Record creation time |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |
| version | BIGINT | No | 0 | Intended optimistic locking version |

### 5.2 attendance_audit_logs

Purpose: Stores attendance modification history.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; audit log identifier |
| attendance_id | BIGINT | No | None | FK to attendance |
| old_status | VARCHAR(20) | Yes | None | Previous attendance status |
| new_status | VARCHAR(20) | No | None | Updated attendance status |
| old_values | JSONB | Yes | None | Previous record values |
| new_values | JSONB | No | None | Updated record values |
| changed_by | BIGINT | No | None | FK to users; responsible user |
| change_reason | TEXT | No | None | Reason for modification |
| changed_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Modification timestamp |

## 6. Leave Management

### 6.1 leave_applications

Purpose: Stores learner leave requests and their current status.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; leave application identifier |
| learner_id | BIGINT | No | None | FK to learners |
| leave_type | VARCHAR(20) | No | None | FULL_DAY or HALF_DAY |
| from_date | DATE | No | None | Leave start date |
| to_date | DATE | No | None | Inclusive leave end date |
| reason | TEXT | No | None | Reason for requesting leave |
| document_key | VARCHAR(500) | Yes | None | Supporting document storage reference |
| status | VARCHAR(20) | No | PENDING | Current application status |
| submitted_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Submission time |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |
| version | BIGINT | No | 0 | Intended optimistic locking version |

### 6.2 leave_approvals

Purpose: Records final leave approval or rejection decisions.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; decision identifier |
| leave_application_id | BIGINT | No | None | FK to leave_applications; unique |
| reviewed_by | BIGINT | No | None | FK to users; reviewing user |
| decision | VARCHAR(20) | No | None | APPROVED or REJECTED |
| remarks | TEXT | Yes | None | Reviewer comments |
| reviewed_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Decision timestamp |

## 7. Supporting Modules

### 7.1 holidays

Purpose: Stores global and batch-specific holidays.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; holiday identifier |
| holiday_name | VARCHAR(150) | No | None | Holiday name |
| holiday_date | DATE | No | None | Holiday date |
| batch_id | BIGINT | Yes | None | FK to batches; NULL means global |
| description | TEXT | Yes | None | Additional holiday information |
| created_by | BIGINT | No | None | FK to users; holiday creator |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Creation timestamp |

### 7.2 notifications

Purpose: Stores user-specific application notifications.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; notification identifier |
| user_id | BIGINT | No | None | FK to users; recipient |
| title | VARCHAR(200) | No | None | Notification title |
| message | TEXT | No | None | Notification content |
| type | VARCHAR(30) | No | None | Notification category |
| is_read | BOOLEAN | No | false | Notification read status |
| read_at | TIMESTAMPTZ | Yes | None | Time notification was read |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Notification creation time |

### 7.3 system_settings

Purpose: Stores configurable application policies.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| setting_key | VARCHAR(100) | No | None | PK; unique setting name |
| setting_value | JSONB | No | None | Configured setting value |
| description | TEXT | Yes | None | Explanation of the setting |
| updated_by | BIGINT | Yes | None | FK to users; modifying user |
| updated_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Last modification time |

## 8. Authentication Support

### 8.1 password_reset_tokens

Purpose: Supports secure password reset operations.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; token record identifier |
| user_id | BIGINT | No | None | FK to users |
| token_hash | VARCHAR(255) | No | None | Unique hashed reset token |
| expires_at | TIMESTAMPTZ | No | None | Token expiration time |
| used_at | TIMESTAMPTZ | Yes | None | Token consumption time |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Token creation time |

### 8.2 refresh_tokens

Purpose: Supports authentication session renewal and revocation.

| Column | Data Type | Nullable | Default | Description |
|---|---|---|---|---|
| id | BIGINT | No | IDENTITY | PK; token record identifier |
| user_id | BIGINT | No | None | FK to users |
| token_hash | VARCHAR(255) | No | None | Unique hashed refresh token |
| expires_at | TIMESTAMPTZ | No | None | Token expiration time |
| revoked_at | TIMESTAMPTZ | Yes | None | Token revocation time |
| created_at | TIMESTAMPTZ | No | CURRENT_TIMESTAMP | Token creation time |

## 9. Allowed Values

| Column | Allowed Values |
|---|---|
| users.role | ADMIN, TRAINER, LEARNER |
| batches.status | ACTIVE, COMPLETED, INACTIVE |
| attendance.status | PRESENT, ABSENT, LATE, ON_LEAVE, PENDING |
| attendance.leave_fraction | 0.0, 0.5, 1.0 |
| attendance_audit_logs.old_status | Attendance statuses or NULL |
| attendance_audit_logs.new_status | Attendance statuses |
| leave_applications.leave_type | FULL_DAY, HALF_DAY |
| leave_applications.status | PENDING, APPROVED, REJECTED, CANCELLED |
| leave_approvals.decision | APPROVED, REJECTED |
| notifications.type | ATTENDANCE, LEAVE, BATCH, ACCOUNT, SYSTEM |

## 10. Working Day Representation

| Value | Day |
|---|---|
| 1 | Monday |
| 2 | Tuesday |
| 3 | Wednesday |
| 4 | Thursday |
| 5 | Friday |
| 6 | Saturday |
| 7 | Sunday |

The default working schedule is Monday to Friday.

Working-day arrays must contain unique valid weekday values.

## 11. Default System Settings

| Setting Key | JSON Value | Purpose |
|---|---|---|
| attendance.correction_window_days | 3 | Trainer correction window |
| leave.trainer_approval_enabled | false | Trainer leave approval permission |
| leave.allow_past_date_application | false | Past-date leave application policy |
| batch.allow_multiple_trainers | true | Multiple trainers per batch |
| batch.default_working_days | [1,2,3,4,5] | Default working schedule |
| application.timezone | "Asia/Kolkata" | Application business timezone |
| notifications.enabled | true | Notification availability |

These values are initial configurable policies.
Backend services must implement their enforcement.

## 12. Security and Data Handling

- Passwords must be hashed before database storage.
- Raw authentication tokens must not be stored.
- Password hashes and token hashes must not be exposed in API responses.
- Supporting documents require authorized access.
- Database credentials must remain outside source control.
- User accounts support deactivation.
- Foreign keys restrict deletion of referenced records.
- Audit records should be protected from unauthorized modification.

## 13. Implementation Notes

- All id columns use BIGINT GENERATED ALWAYS AS IDENTITY.
- system_settings uses setting_key as its primary key.
- Learner and trainer user_role columns are generated columns.
- Timestamp update triggers are implemented on seven tables.
- Username and email uniqueness use case-insensitive indexes.
- Composite foreign keys enforce profile roles and leave ownership.
- Version columns support future JPA optimistic locking.
- Assignment and leave date ranges use inclusive boundaries.
- Half-day attendance calculation policy requires final confirmation.
- Automatic leave processing and mandatory audit creation require
  backend service implementation.

## 14. Source of Truth

This dictionary describes the database through Flyway V7.

Authoritative migration files:

backend/src/main/resources/db/migration/

Physical database snapshot:

docs/database/Physical_Schema.sql

The Flyway history table is excluded from this dictionary
because it is managed internally by Flyway.

Update this document whenever a new migration changes
the database structure.
