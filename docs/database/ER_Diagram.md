
# Entity Relationship Diagram

## Calibo AI Academy Attendance and Leave Tracking System

### 1. Overview

The database uses PostgreSQL to manage user accounts, learners,
trainers, batches, attendance, leave applications, notifications,
audit history and authentication-related records.

- Database: attendance_db
- Database engine: PostgreSQL 17
- Schema: public
- Migration management: Flyway
- Current schema version: 7
- Application tables: 15
- Migration history tables: 1

### 2. Entity Relationship Diagram

```mermaid
erDiagram

    users ||--o| learners : has_learner_profile
    users ||--o| trainers : has_trainer_profile
    users ||--o{ batches : creates
    users ||--o{ learner_batches : assigns_learner
    users ||--o{ trainer_batches : assigns_trainer

    learners ||--o{ learner_batches : receives_assignment
    batches ||--o{ learner_batches : contains

    trainers ||--o{ trainer_batches : receives_assignment
    batches ||--o{ trainer_batches : has_trainer

    learners ||--o{ attendance : has_attendance
    batches ||--o{ attendance : records_attendance
    users o|--o{ attendance : marks

    learners ||--o{ leave_applications : submits
    leave_applications ||--o| leave_approvals : receives
    users ||--o{ leave_approvals : reviews

    leave_applications o|--o{ attendance : affects

    attendance ||--o{ attendance_audit_logs : maintains
    users ||--o{ attendance_audit_logs : modifies

    batches o|--o{ holidays : observes
    users ||--o{ holidays : creates

    users ||--o{ notifications : receives
    users ||--o{ password_reset_tokens : requests
    users ||--o{ refresh_tokens : owns
    users o|--o{ system_settings : updates

    users {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar phone
        varchar role
        boolean is_active
        timestamptz last_login_at
        timestamptz created_at
        timestamptz updated_at
    }

    learners {
        bigint id PK
        bigint user_id FK,UK
        varchar learner_code UK
        varchar institution
        date enrollment_date
        varchar user_role
        timestamptz created_at
        timestamptz updated_at
    }

    trainers {
        bigint id PK
        bigint user_id FK,UK
        varchar trainer_code UK
        varchar specialization
        date joining_date
        varchar user_role
        timestamptz created_at
        timestamptz updated_at
    }

    batches {
        bigint id PK
        varchar batch_code UK
        varchar batch_name
        varchar course_name
        date start_date
        date end_date
        varchar status
        smallint_array working_days
        bigint created_by FK
        timestamptz created_at
        timestamptz updated_at
    }

    learner_batches {
        bigint id PK
        bigint learner_id FK
        bigint batch_id FK
        bigint assigned_by FK
        date assigned_from
        date assigned_to
        timestamptz created_at
    }

    trainer_batches {
        bigint id PK
        bigint trainer_id FK
        bigint batch_id FK
        bigint assigned_by FK
        date assigned_from
        date assigned_to
        timestamptz created_at
    }

    attendance {
        bigint id PK
        bigint learner_id FK
        bigint batch_id FK
        date attendance_date
        varchar status
        numeric leave_fraction
        bigint leave_application_id FK
        bigint marked_by FK
        text remarks
        bigint version
        timestamptz created_at
        timestamptz updated_at
    }

    leave_applications {
        bigint id PK
        bigint learner_id FK
        varchar leave_type
        date from_date
        date to_date
        text reason
        varchar document_key
        varchar status
        timestamptz submitted_at
        timestamptz updated_at
        bigint version
    }

    leave_approvals {
        bigint id PK
        bigint leave_application_id FK,UK
        bigint reviewed_by FK
        varchar decision
        text remarks
        timestamptz reviewed_at
    }

    attendance_audit_logs {
        bigint id PK
        bigint attendance_id FK
        varchar old_status
        varchar new_status
        jsonb old_values
        jsonb new_values
        bigint changed_by FK
        text change_reason
        timestamptz changed_at
    }

    holidays {
        bigint id PK
        varchar holiday_name
        date holiday_date
        bigint batch_id FK
        text description
        bigint created_by FK
        timestamptz created_at
    }

    notifications {
        bigint id PK
        bigint user_id FK
        varchar title
        text message
        varchar type
        boolean is_read
        timestamptz read_at
        timestamptz created_at
    }

    system_settings {
        varchar setting_key PK
        jsonb setting_value
        text description
        bigint updated_by FK
        timestamptz updated_at
    }

    password_reset_tokens {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        timestamptz expires_at
        timestamptz used_at
        timestamptz created_at
    }

    refresh_tokens {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        timestamptz expires_at
        timestamptz revoked_at
        timestamptz created_at
    }
```

### 3. Entity Classification

| Category | Tables |
|---|---|
| User Management | users, learners, trainers |
| Batch Management | batches, learner_batches, trainer_batches |
| Attendance Management | attendance, attendance_audit_logs |
| Leave Management | leave_applications, leave_approvals |
| Supporting Modules | holidays, notifications, system_settings |
| Authentication | password_reset_tokens, refresh_tokens |

### 4. Relationship Cardinalities

- One user may have one learner or trainer profile,
  depending on the assigned role.
- One learner may have multiple historical batch assignments,
  but overlapping assignments are prohibited.
- One trainer may be assigned to multiple batches.
- One batch may contain multiple learners and trainers.
- One learner may have multiple attendance records.
- One learner may submit multiple leave applications.
- One leave application may receive at most one final decision.
- One leave application may affect multiple attendance records.
- One attendance record may have multiple audit logs.
- One user may receive multiple notifications.
- One user may have multiple authentication token records.
- A holiday may be global or associated with a specific batch.

### 5. Data Integrity

The database maintains integrity using:

- Primary keys
- Foreign keys
- Unique constraints
- Check constraints
- Exclusion constraints
- Composite foreign keys
- Automatic timestamp triggers
- Optimistic locking version columns
- Database indexes

### 6. Design Notes

The ER diagram represents the application schema through
Flyway migration V7.

The flyway_schema_history table is excluded because it is
an infrastructure table managed by Flyway.

The diagram simplifies composite constraints and represents
PostgreSQL SMALLINT[] as smallint_array for readability.

Business rules involving authorization, automatic leave
processing, attendance calculations and mandatory audit
logging require additional backend implementation.

The Flyway migration scripts remain the authoritative
definition of the physical database schema.
