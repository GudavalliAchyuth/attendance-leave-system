
# Business Rules and Validation

## Calibo AI Academy Attendance and Leave Tracking System

## 1. Purpose

This document defines the business rules, database constraints,
authorization policies and application validation requirements
for the Attendance and Leave Tracking System.

The rules are based on the original Business Requirement
Document and the implemented PostgreSQL schema through V7.

## 2. Implementation Status

- DB: Enforced by PostgreSQL.
- BE: Requires Spring Boot backend implementation.
- FE: Requires React frontend implementation.

Frontend validation improves usability but must never
replace backend validation or database constraints.

## 3. Mandatory BRD Business Rules

| Rule ID | Business Rule | Enforcement |
|---|---|---|
| BR01 | Every user must have a unique login account | DB + BE |
| BR02 | A learner can belong to one active batch at a time | DB + BE |
| BR03 | A batch can contain multiple learners | DB |
| BR04 | A trainer can be assigned to multiple batches | DB |
| BR05 | Multiple trainers per batch depend on Admin permission | BE |
| BR06 | Attendance must be unique per learner, batch and date | DB |
| BR07 | Attendance is allowed only for active learners assigned on the selected date | BE |
| BR08 | Only authenticated learners can submit their leave requests | BE |
| BR09 | Only authorized users can approve or reject leave | BE |
| BR10 | Approved leave must automatically update attendance | BE |
| BR11 | Pending leave must not be treated as approved leave | BE |
| BR12 | Learners cannot modify attendance | BE |
| BR13 | Trainers cannot access unassigned batches | BE |
| BR14 | Admin can access all batches and attendance records | BE |
| BR15 | Attendance percentages must be recalculated after relevant changes | BE |
| BR16 | Historical records must be preserved during batch transfers | DB + BE |
| BR17 | Duplicate attendance and overlapping approved leave must be prevented | DB |
| BR18 | Every attendance correction must be recorded in the audit log | BE |

## 4. Role-Based Access Control

| Operation | Admin | Trainer | Learner |
|---|---|---|---|
| Manage user accounts | Yes | No | No |
| Manage batches | Yes | No | No |
| Assign learners and trainers | Yes | No | No |
| View batches | All | Assigned only | Own batch |
| Mark attendance | All eligible batches | Assigned batches | No |
| Correct attendance | Authorized | Within permitted window | No |
| View attendance | All | Assigned batches | Own records |
| Submit leave | No | No | Own request |
| Approve or reject leave | Yes | If authorized | No |
| Cancel pending leave | No | No | Own request |
| View leave history | All | Assigned learners | Own requests |
| Generate reports | All | Assigned batches | Own attendance view |
| Export reports | All | Assigned batches | No by default |
| Manage holidays | Yes | No | No |
| Manage system settings | Yes | No | No |
| View own profile | Yes | Yes | Yes |
| Change own password | Yes | Yes | Yes |

All permissions must be enforced by backend services.

The authenticated user identity must be obtained from the
validated authentication token, not trusted from client input.

## 5. User Management Rules

### 5.1 Account Creation

- Username and email must be unique.
- Username and email uniqueness is case-insensitive.
- Required fields cannot be empty.
- Username must satisfy the supported format.
- Email must pass backend format validation.
- Passwords must be securely hashed before storage.
- Supported roles are ADMIN, TRAINER and LEARNER.
- Learner profiles must reference LEARNER accounts.
- Trainer profiles must reference TRAINER accounts.
- Account and profile creation should be transactional.

### 5.2 Account Activation

- Inactive accounts must not be permitted to authenticate.
- Deactivated accounts must not retain usable sessions.
- Historical attendance and leave records must be preserved.
- Account deletion should not remove historical records.

### 5.3 Authentication

- Users must authenticate before accessing protected resources.
- Password hashes must never be exposed in API responses.
- Password reset tokens must expire and be single-use.
- Refresh tokens must support expiration and revocation.
- Raw authentication tokens must not be stored in the database.
- Authentication and authorization must be validated server-side.

## 6. Batch Management Rules

### 6.1 Batch Creation

- Batch code must be unique.
- Batch name and course name are mandatory.
- End date must not precede start date.
- Supported statuses are ACTIVE, COMPLETED and INACTIVE.
- Working days must contain unique values from 1 to 7.
- Monday to Friday is the initial default working schedule.

### 6.2 Learner Assignment

- A learner cannot have overlapping batch assignments.
- Only one open-ended learner assignment is allowed.
- Assignment end date cannot precede assignment start date.
- Assignment dates use inclusive boundaries.
- The backend must validate batch dates and account eligibility.
- Previous assignments must be preserved during transfers.

### 6.3 Trainer Assignment

- A trainer can be assigned to multiple batches.
- Overlapping assignments for the same trainer and batch
  are prohibited.
- Multiple trainers per batch depend on the configured policy.
- Trainers must only access authorized assigned batches.

### 6.4 Batch Transfer

A learner transfer should be performed in one transaction:

1. Validate the learner and destination batch.
2. Validate the effective transfer date.
3. Close the previous assignment.
4. Create the new assignment.
5. Preserve existing attendance and leave history.
6. Generate a notification when enabled.

For inclusive date ranges, a transfer effective on a given
date normally closes the previous assignment one day earlier.

## 7. Attendance Management Rules

### 7.1 Attendance Statuses

| Status | Meaning |
|---|---|
| PRESENT | Learner attended |
| ABSENT | Learner did not attend |
| LATE | Learner attended late |
| ON_LEAVE | Learner has approved full-day leave |
| PENDING | Attendance has not been finalized |

### 7.2 Attendance Eligibility

Before saving attendance, the backend must verify:

- The requesting user is authenticated and authorized.
- The learner is eligible on the selected date.
- The learner belongs to the selected batch on that date.
- The trainer has appropriate batch assignment permissions.
- The selected date is within the applicable batch period.
- The selected date is a scheduled working day.
- The selected date is not an applicable holiday.
- Existing approved leave is respected.
- Duplicate attendance records are prevented.

### 7.3 Attendance Uniqueness

Only one attendance record is permitted for each combination:

(learner_id, batch_id, attendance_date)

This rule is enforced by a PostgreSQL unique constraint.

### 7.4 Bulk Attendance Submission

- Validate every submitted learner record.
- Reject unauthorized or invalid records.
- Save the submission within a database transaction.
- Roll back the submission if a required operation fails.
- Prevent duplicate records during concurrent requests.

### 7.5 Attendance Correction

- Admin can perform authorized corrections.
- Trainers can correct records within the configured window.
- The initial trainer correction window is three days.
- Learners cannot modify attendance.
- Corrections must include a meaningful reason.
- Approved leave must not be overwritten without an
  authorized correction process.
- Every correction must generate an audit record.
- Attendance percentages must reflect corrected records.

The exact correction-window cutoff must be consistently
defined and tested during backend implementation.

## 8. Leave Management Rules

### 8.1 Leave Types

| Leave Type | Description |
|---|---|
| FULL_DAY | Leave covering one or more complete days |
| HALF_DAY | Leave covering half of a single day |

### 8.2 Leave Submission

- Only authenticated learners can submit their own requests.
- Leave type, dates and reason are mandatory.
- Supporting documents are optional.
- Submission time is generated by the system.
- Leave end date cannot precede start date.
- Half-day leave must cover a single date.
- New requests must begin with PENDING status.
- Past-date requests depend on the configured policy.
- Requests must not overlap existing approved leave.
- Supporting documents must be securely stored and accessed.

### 8.3 Leave Status Transitions

| Current Status | Allowed Next Status | Authorized Actor |
|---|---|---|
| PENDING | APPROVED | Authorized Admin or Trainer |
| PENDING | REJECTED | Authorized Admin or Trainer |
| PENDING | CANCELLED | Requesting Learner |
| APPROVED | None in normal workflow | Not applicable |
| REJECTED | None | Not applicable |
| CANCELLED | None | Not applicable |

Approved leave corrections, if required, must use a separately
authorized and audited process.

The backend must enforce valid status transitions.

### 8.4 Leave Approval

- Admin has leave approval authority.
- Trainers can approve leave only when enabled by Admin.
- Trainers must be authorized for the relevant learner.
- Learners cannot approve their own requests.
- Only pending requests can receive a final decision.
- Each application can have at most one final decision.
- Approved leave periods cannot overlap for the same learner.
- Reviewer identity and review timestamp must be recorded.
- Approval or rejection should generate a notification.

### 8.5 Leave Approval Transaction

The backend should perform the following operations
within one database transaction:

1. Validate reviewer permissions.
2. Validate the current leave application status.
3. Validate overlapping approved leave.
4. Update the leave application status.
5. Create the leave approval record.
6. Update or create applicable attendance records.
7. Create audit records for attendance corrections.
8. Create the notification when enabled.
9. Commit the transaction.

If a required operation fails, the transaction must roll back.

Rejected leave must not create approved-leave attendance.
Pending attendance affected by rejection or cancellation
must be resolved through the normal attendance workflow.

## 9. Attendance and Leave Integration

### 9.1 Full-Day Approved Leave

- Applicable attendance status becomes ON_LEAVE.
- leave_fraction becomes 1.0.
- leave_application_id references the approved application.
- marked_by identifies the responsible authorized user.
- Applicable working days are determined from the learner's
  batch assignment and holiday calendar.
- Attendance changes must be audited.

### 9.2 Half-Day Approved Leave

The database supports half-day leave using:

leave_fraction = 0.5

The remaining half-day can retain an appropriate attendance
status such as PRESENT, ABSENT, LATE or PENDING.

The exact half-day attendance calculation and correction
workflow require final policy confirmation.

### 9.3 Pending Leave

- Pending leave must not be counted as approved leave.
- Attendance remains pending until the request is decided,
  as required by the BRD.
- Pending records must be distinguishable from absences.
- Unresolved records must be visible in attendance reports.

### 9.4 Leave Ownership

Attendance must not reference another learner's leave request.

A composite foreign key enforces matching learner ownership.

The backend must additionally verify the leave status,
applicable dates and leave fraction.

## 10. Attendance Percentage Calculation

### 10.1 Default BRD Full-Day Formula

Attendance Percentage =
(Present Days + Late Days) / Countable Working Days * 100

Countable Working Days =
Eligible Working Days - Approved Full-Day Leave Days

Eligible working days exclude:

- Holidays.
- Non-working weekdays.
- Dates outside the applicable batch period.
- Dates outside the learner's assignment period.

### 10.2 Default Attendance Calculation Rules

| Status | Numerator | Denominator |
|---|---|---|
| PRESENT | Included | Included |
| LATE | Included | Included |
| ABSENT | Not included | Included |
| ON_LEAVE | Not included | Excluded |
| Holiday | Not included | Excluded |
| Non-working day | Not included | Excluded |
| PENDING | Unresolved | Excluded until resolved |

This table describes the default full-day attendance rule. Administrators can change Late credit (0–100%), whether Absent counts in the denominator, and approved leave treatment (excluded, counted as unattended or counted as attended). Present always counts in full and holidays, non-working days and unresolved attendance remain excluded. See [Attendance calculation policy](../ATTENDANCE_CALCULATION_POLICY.md) for the settings/API contract, half-day handling and verification.

### 10.3 Example

Eligible working days: 22
Present days: 16
Late days: 2
Absent days: 2
Approved full-day leave: 2

Countable working days = 22 - 2 = 20

Attendance percentage = (16 + 2) / 20 * 100

Attendance percentage = 90%

### 10.4 Calculation Safeguards

- Prevent division by zero.
- Display N/A when no countable working days exist.
- Do not treat missing attendance records as automatic absences.
- Display unresolved attendance separately.
- Clearly identify provisional reports.
- Recalculate results after attendance or leave changes.
- Use consistent calculations across dashboards and reports.
- Confirm half-day and pending-record calculation policies
  before finalizing the attendance calculation service.

## 11. Holiday Management Rules

- Only authorized administrators can manage holidays.
- Holidays can be global or batch-specific.
- A NULL batch_id represents a global holiday.
- Duplicate holidays for the same date and scope are prohibited.
- Global holidays apply to all batches.
- Batch-specific holidays apply only to the relevant batch.
- A date must not be excluded twice when both scopes apply.
- Holidays must be excluded from attendance calculations.

## 12. Audit Logging Rules

Every attendance correction must record:

- Attendance record identifier.
- Previous attendance status.
- Updated attendance status.
- Previous record values.
- Updated record values.
- Responsible user.
- Reason for modification.
- Modification timestamp.

Attendance corrections and their audit records must be saved
within the same transaction.

Audit records must not be editable through normal user APIs.

Leave approval and rejection history must also retain the
reviewer identity, decision, remarks and review timestamp.

## 13. Notification Rules

Notifications should be generated for relevant events:

- Leave application submission.
- Leave approval.
- Leave rejection.
- Attendance correction.
- Batch assignment.
- Batch transfer.
- Account-related updates.

Notifications must be accessible only to their recipients.

The read status and read timestamp must remain consistent.

Notification generation depends on the configured policy.

## 14. Reporting Rules

### Admin

- Access academy-wide attendance reports.
- View daily, monthly, individual and batch-wise reports.
- Filter reports using authorized criteria.
- Export reports in CSV and Excel formats.

### Trainer

- Access reports for assigned batches only.
- View individual learner attendance within authorized scope.
- View batch-wise attendance and leave history.
- Export authorized reports.

### Learner

- View personal daily and monthly attendance.
- View personal attendance percentage.
- View approved leave and pending requests.
- View personal attendance calendar.

Reports must use consistent date filters, access permissions
and attendance calculation rules.

## 15. Configurable System Policies

| Setting | Initial Value |
|---|---|
| attendance.correction_window_days | 3 |
| leave.trainer_approval_enabled | false |
| leave.allow_past_date_application | false |
| batch.allow_multiple_trainers | true |
| batch.default_working_days | [1,2,3,4,5] |
| application.timezone | Asia/Kolkata |
| notifications.enabled | true |

These are initial project configuration decisions,
not fixed values mandated by the BRD.

Only authorized administrators should modify business settings.

The backend must validate setting values and their types.

## 16. Database and Backend Enforcement

| Validation | Database | Backend |
|---|---|---|
| Unique username and email | Yes | Yes |
| Supported user roles | Yes | Yes |
| Profile-role consistency | Yes | Yes |
| Valid batch date range | Yes | Yes |
| Unique working days | Yes | Yes |
| Overlapping learner assignments | Yes | Yes |
| Overlapping trainer assignments | Yes | Yes |
| Unique daily attendance | Yes | Yes |
| Valid attendance statuses | Yes | Yes |
| Valid leave date range | Yes | Yes |
| Single-day half-day leave | Yes | Yes |
| Overlapping approved leave | Yes | Yes |
| Single final leave decision | Yes | Yes |
| Attendance-leave ownership | Yes | Yes |
| Role-based authorization | No | Required |
| Batch assignment eligibility | No | Required |
| Attendance correction window | No | Required |
| Leave status transitions | No | Required |
| Automatic leave attendance update | No | Required |
| Attendance percentage calculation | No | Required |
| Mandatory audit creation | No | Required |
| Password hashing | No | Required |
| Token expiration enforcement | Partial | Required |
| Notification generation | No | Required |

## 17. Error Handling

| HTTP Status | Meaning |
|---|---|
| 400 | Invalid input or validation failure |
| 401 | Missing or invalid authentication |
| 403 | Insufficient permissions |
| 404 | Requested resource not found |
| 409 | Duplicate record or conflicting operation |
| 500 | Unexpected internal server error |

API errors must not expose passwords, authentication tokens,
database credentials or sensitive internal implementation details.

## 18. Concurrency and Transaction Rules

- Multi-record business operations must be transactional.
- Attendance and leave version columns should support
  optimistic locking through JPA.
- Concurrent leave decisions must not create duplicate approvals.
- Concurrent attendance submissions must not create duplicates.
- Batch transfers must preserve assignment consistency.
- Database constraint violations must be handled gracefully.

Concurrency behavior requires automated integration testing.

## 19. Outstanding Policy Decisions

The following items require confirmation before the relevant
backend services are finalized:

- Exact half-day attendance percentage calculation.
- Treatment of unresolved records in provisional percentages.
- Exact trainer correction-window cutoff.
- Authorized correction process for approved leave.
- Historical account activation eligibility.
- Leave handling across batch transfers.
- Supporting document size and permitted file types.
- Notification delivery channels.
- Production data retention and backup policies.

## 20. Implementation Status

Completed at the database level:

- Primary and foreign keys.
- Unique constraints.
- Check constraints.
- Exclusion constraints.
- Profile-role validation.
- Attendance-leave ownership validation.
- Timestamp update triggers.
- Default system settings.
- Manual database smoke testing.

Pending at the application level:

- Authentication and authorization.
- Business service validation.
- Automatic attendance and leave integration.
- Mandatory audit logging.
- Attendance percentage calculation.
- Notification generation.
- Report generation and export.
- Automated integration and concurrency testing.

## 21. References

- Calibo AI Academy Attendance and Leave Tracking System BRD.
- ER_Diagram.md
- Database_Schema.md
- Data_Dictionary.md
- Physical_Schema.sql
- Flyway migrations V1 through V7.
