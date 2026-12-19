INSERT INTO chatbot_knowledge (
    knowledge_key,
    module_name,
    category,
    title,
    content,
    keywords,
    target_role,
    source_reference
)
VALUES

(
    'rule.attendance.percentage',
    'ATTENDANCE',
    'BUSINESS_RULE',
    'Attendance Percentage Calculation',
    'Attendance percentage equals attended equivalent days
     divided by eligible resolved attendance days multiplied by 100.
     Present and Late count as attended.
     Absent counts as unattended.
     Approved leave portions, holidays and non-working days
     are excluded. Pending attendance makes the result provisional.
     When there are no eligible resolved attendance days,
     the percentage is unavailable.',
    ARRAY['attendance', 'percentage', 'formula', 'calculation'],
    'ALL',
    'Attendance Calculation Rules'
),
(
    'rule.attendance.example',
    'ATTENDANCE',
    'FAQ',
    'Attendance Calculation Example',
    'If a learner has 22 working days, 16 Present days,
     2 Late days, 2 Absent days and 2 approved full-day leave days,
     attended days equal 18 and eligible days equal 20.
     Attendance percentage is 90 percent.',
    ARRAY['example', 'percentage', 'attendance calculation'],
    'ALL',
    'Attendance Calculation Example'
),
(
    'rule.attendance.status',
    'ATTENDANCE',
    'BUSINESS_RULE',
    'Attendance Statuses',
    'Attendance statuses include Present, Absent, Late,
     On Leave and Pending. Present and Late contribute
     towards attended days. Pending represents attendance
     that has not yet been resolved.',
    ARRAY['status', 'present', 'absent', 'late', 'pending'],
    'ALL',
    'Attendance Status Rules'
),
(
    'rule.attendance.halfday',
    'ATTENDANCE',
    'BUSINESS_RULE',
    'Half-Day Leave and Attendance',
    'An approved half-day leave excludes half of the working day
     from attendance eligibility. Attendance must still be resolved
     for the remaining eligible half-day.',
    ARRAY['half day', 'half-day', 'leave', 'attendance'],
    'ALL',
    'Half-Day Attendance Rules'
),
(
    'rule.attendance.holidays',
    'ATTENDANCE',
    'BUSINESS_RULE',
    'Holidays and Non-Working Days',
    'Applicable holidays and configured non-working days
     are excluded from eligible attendance days.
     Future dates are not included in completed attendance calculations.',
    ARRAY['holiday', 'weekend', 'working days', 'future'],
    'ALL',
    'Working Day Rules'
),
(
    'rule.attendance.duplicate',
    'ATTENDANCE',
    'BUSINESS_RULE',
    'Duplicate Attendance Prevention',
    'A learner cannot have duplicate attendance records
     for the same batch and attendance date.
     Existing attendance changes must follow the correction workflow.',
    ARRAY['duplicate', 'attendance', 'correction'],
    'ALL',
    'Attendance Integrity Rules'
),
(
    'rule.attendance.correction',
    'ATTENDANCE',
    'BUSINESS_RULE',
    'Attendance Correction Policy',
    'Attendance corrections require appropriate permissions
     and a correction reason. Trainer corrections are subject
     to the configured correction window and batch scope.
     Corrections are recorded in attendance audit history.',
    ARRAY['correct', 'correction', 'audit', 'window'],
    'ALL',
    'Attendance Correction Rules'
),
(
    'rule.leave.types',
    'LEAVE',
    'BUSINESS_RULE',
    'Supported Leave Types',
    'The platform supports full-day and half-day leave.
     A half-day leave application must apply to a single date.
     Leave duration is calculated using applicable working days.',
    ARRAY['leave type', 'full day', 'half day'],
    'ALL',
    'Leave Application Rules'
),
(
    'rule.leave.status',
    'LEAVE',
    'BUSINESS_RULE',
    'Leave Application Statuses',
    'Leave applications can be Pending, Approved, Rejected
     or Cancelled. Pending leave is not treated as approved leave.
     Rejected and cancelled leave do not provide an approved
     attendance exemption.',
    ARRAY['leave status', 'approved', 'rejected', 'pending'],
    'ALL',
    'Leave Status Rules'
),
(
    'rule.leave.overlap',
    'LEAVE',
    'BUSINESS_RULE',
    'Overlapping Leave Applications',
    'The platform validates leave dates and prevents conflicting
     leave applications according to the leave overlap rules.',
    ARRAY['overlap', 'duplicate leave', 'leave dates'],
    'ALL',
    'Leave Integrity Rules'
),
(
    'rule.leave.cancel',
    'LEAVE',
    'USER_GUIDE',
    'Cancelling a Leave Application',
    'Learners can cancel their own eligible pending leave
     applications from the My Leave page.
     Approved or rejected applications cannot be cancelled
     using the pending application cancellation workflow.',
    ARRAY['cancel leave', 'pending leave'],
    'LEARNER',
    'Learner Leave Workflow'
),
(
    'rule.leave.apply',
    'LEAVE',
    'USER_GUIDE',
    'How to Apply for Leave',
    'Open My Leave and select the leave application option.
     Choose the leave type, enter the required dates and reason,
     and submit the application.
     The application can then be tracked from the leave history.',
    ARRAY['apply leave', 'request leave', 'submit leave'],
    'LEARNER',
    'Learner Leave Workflow'
),
(
    'rule.leave.trainer.approval',
    'LEAVE',
    'BUSINESS_RULE',
    'Trainer Leave Approval Policy',
    'Trainer leave approval depends on the current application
     settings. Trainers can decide leave applications only when
     the policy is enabled and the learner is within their
     authorized assignment scope.',
    ARRAY['trainer approval', 'leave approval', 'policy'],
    'TRAINER',
    'Trainer Leave Approval Rules'
),
(
    'rule.batch.dates',
    'BATCH',
    'BUSINESS_RULE',
    'Batch Date Validation',
    'A batch end date cannot be earlier than its start date.
     Assignment eligibility and attendance operations depend
     on batch dates, batch status and effective assignment dates.',
    ARRAY['batch dates', 'start date', 'end date', 'expired'],
    'ALL',
    'Batch Lifecycle Rules'
),
(
    'rule.batch.completed',
    'BATCH',
    'BUSINESS_RULE',
    'Completed Batches',
    'Completed batches preserve historical information.
     They are not treated as active batches for new operational
     assignments and daily attendance marking.',
    ARRAY['completed', 'inactive batch', 'assignment'],
    'ALL',
    'Batch Lifecycle Rules'
),
(
    'rule.assignment.learner',
    'ASSIGNMENT',
    'BUSINESS_RULE',
    'Learner Batch Assignment',
    'Learner batch assignments have effective start and end dates.
     Overlapping learner batch assignments are prevented.
     Learner transfers must follow the assignment transfer workflow.',
    ARRAY['learner assignment', 'transfer', 'overlap'],
    'ALL',
    'Learner Assignment Rules'
),
(
    'rule.assignment.trainer',
    'ASSIGNMENT',
    'BUSINESS_RULE',
    'Multiple Trainer Assignments',
    'A batch may have multiple trainers when the current
     application settings permit it. Trainer access depends
     on effective assignment dates and authorized batch scope.',
    ARRAY['multiple trainers', 'trainer assignment'],
    'ALL',
    'Trainer Assignment Rules'
),
(
    'rule.security.permissions',
    'AUTHENTICATION',
    'SECURITY',
    'Role-Based Access Control',
    'The platform supports Administrator, Trainer and Learner roles.
     Administrators manage academy operations.
     Trainers access authorized assigned batches.
     Learners access their own records.
     Backend authorization determines whether an operation is permitted.',
    ARRAY['security', 'role', 'permission', 'access', 'rbac'],
    'ALL',
    'Platform Security Rules'
),
(
    'rule.security.password',
    'AUTHENTICATION',
    'SECURITY',
    'Password Requirements',
    'New passwords must contain at least 12 Unicode characters
     and must not exceed 72 UTF-8 bytes.
     Users should never share passwords or authentication tokens
     with the academy assistant.',
    ARRAY['password', 'security', 'change password'],
    'ALL',
    'Password Validation Rules'
),
(
    'rule.settings.dynamic',
    'SETTINGS',
    'BUSINESS_RULE',
    'Dynamic Application Settings',
    'Application policies may change over time.
     Current settings must be retrieved from the authorized
     settings service before answering questions about active
     correction windows, working days, trainer approval,
     notification settings or other configurable policies.',
    ARRAY['current settings', 'policy', 'configuration'],
    'ALL',
    'Application Configuration Rules'
),
(
    'rule.chatbot.accuracy',
    'CHATBOT',
    'SECURITY',
    'Assistant Information Accuracy',
    'The assistant must distinguish platform documentation
     from live account information.
     Personal attendance, leave, batch and account details
     must be retrieved from authorized backend services.
     Missing information must not be invented.',
    ARRAY['assistant', 'chatbot', 'accuracy', 'information'],
    'ALL',
    'Assistant Design Rules'
),
(
    'rule.chatbot.changes',
    'CHATBOT',
    'BUSINESS_RULE',
    'Account Change Awareness',
    'Account change summaries depend on recorded activity events
     and authorized historical records.
     The absence of recorded events does not prove that
     no historical changes occurred.',
    ARRAY['changes', 'recent activity', 'last login', 'updates'],
    'ALL',
    'Assistant Activity Tracking Rules'
)

ON CONFLICT (knowledge_key) DO NOTHING;