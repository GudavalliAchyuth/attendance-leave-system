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

-- Common modules

(
    'module.authentication',
    'AUTHENTICATION',
    'MODULE',
    'Authentication and Account Security',
    'Users can sign in using their username or email and password.
     The platform supports secure authentication, session management,
     logout, password changes and password recovery.',
    ARRAY['login', 'logout', 'password', 'authentication'],
    'ALL',
    'Authentication Module'
),
(
    'module.profile',
    'PROFILE',
    'MODULE',
    'My Profile',
    'Users can view their personal account information and
     role-specific profile details from the Profile page.',
    ARRAY['profile', 'account', 'personal details'],
    'ALL',
    'Profile Module'
),
(
    'module.notifications',
    'NOTIFICATION',
    'MODULE',
    'Notifications',
    'Users can receive notifications about relevant attendance,
     leave decisions, batch assignments and account activities.
     Notifications can be marked as read individually or together.',
    ARRAY['notification', 'alert', 'message', 'unread'],
    'ALL',
    'Notification Module'
),

-- Administrator modules

(
    'module.admin.dashboard',
    'DASHBOARD',
    'MODULE',
    'Administrator Dashboard',
    'The administrator dashboard provides academy-wide information
     about learners, trainers, batches, attendance, pending leave
     applications and operational performance.',
    ARRAY['dashboard', 'overview', 'statistics', 'analytics'],
    'ADMIN',
    'Administrator Dashboard'
),
(
    'module.admin.learners',
    'ACCOUNT',
    'MODULE',
    'Learner Management',
    'Administrators can create learner accounts, view learner
     details, update account information and manage account status.',
    ARRAY['learner', 'student', 'register', 'create account'],
    'ADMIN',
    'Learner Management Module'
),
(
    'module.admin.trainers',
    'ACCOUNT',
    'MODULE',
    'Trainer Management',
    'Administrators can create trainer accounts, update trainer
     information and manage trainer account status.',
    ARRAY['trainer', 'teacher', 'faculty', 'create trainer'],
    'ADMIN',
    'Trainer Management Module'
),
(
    'module.admin.batches',
    'BATCH',
    'MODULE',
    'Batch Management',
    'Administrators can create and update batches, configure
     course details, start dates, end dates, working days
     and manage batch lifecycle status.',
    ARRAY['batch', 'course', 'schedule', 'create batch'],
    'ADMIN',
    'Batch Management Module'
),
(
    'module.admin.assignments',
    'ASSIGNMENT',
    'MODULE',
    'Assignment Management',
    'Administrators can assign learners and trainers to batches,
     transfer learners and end existing assignments.
     Assignment dates determine when an allocation is effective.',
    ARRAY['assign', 'allocate', 'transfer', 'trainer', 'learner'],
    'ADMIN',
    'Assignment Management Module'
),
(
    'module.admin.attendance',
    'ATTENDANCE',
    'MODULE',
    'Attendance Management',
    'Administrators can view daily attendance, mark eligible
     attendance records, correct existing records and review
     attendance history and summaries.',
    ARRAY['attendance', 'present', 'absent', 'late', 'correct'],
    'ADMIN',
    'Attendance Management Module'
),
(
    'module.admin.attendance.audit',
    'ATTENDANCE',
    'MODULE',
    'Attendance Audit',
    'Administrators can review attendance audit records to identify
     changes, previous values, updated values, responsible users,
     correction reasons and timestamps.',
    ARRAY['audit', 'history', 'changes', 'correction'],
    'ADMIN',
    'Attendance Audit Module'
),
(
    'module.admin.leave',
    'LEAVE',
    'MODULE',
    'Leave Management',
    'Administrators can review learner leave applications,
     approve or reject pending requests and view application history.',
    ARRAY['leave', 'approve', 'reject', 'pending'],
    'ADMIN',
    'Leave Management Module'
),
(
    'module.admin.reports',
    'REPORT',
    'MODULE',
    'Reports and Analytics',
    'Administrators can generate daily, monthly, batch-wise
     and individual attendance reports.
     Supported reports can be exported in CSV and Excel formats.',
    ARRAY['report', 'analytics', 'export', 'csv', 'excel'],
    'ADMIN',
    'Reporting Module'
),
(
    'module.admin.holidays',
    'HOLIDAY',
    'MODULE',
    'Holiday Management',
    'Administrators can configure academy-wide and batch-specific
     holidays. Applicable holidays are excluded from attendance
     calculations according to the attendance rules.',
    ARRAY['holiday', 'calendar', 'working day'],
    'ADMIN',
    'Holiday Management Module'
),
(
    'module.admin.settings',
    'SETTINGS',
    'MODULE',
    'Application Settings',
    'Administrators can configure the application timezone,
     default working days, attendance correction window,
     multiple trainer policy, past-date leave policy,
     trainer approval policy and notification settings.',
    ARRAY['settings', 'configuration', 'policy', 'timezone'],
    'ADMIN',
    'Application Settings Module'
),

-- Trainer modules

(
    'module.trainer.dashboard',
    'DASHBOARD',
    'MODULE',
    'Trainer Dashboard',
    'Trainers can view assigned batches, assigned learner counts,
     attendance completion status, notifications and relevant
     leave information.',
    ARRAY['dashboard', 'trainer', 'overview'],
    'TRAINER',
    'Trainer Dashboard'
),
(
    'module.trainer.batches',
    'BATCH',
    'MODULE',
    'My Assigned Batches',
    'Trainers can view their assigned batches and authorized
     learner rosters according to effective assignment dates.',
    ARRAY['batch', 'assigned learners', 'roster'],
    'TRAINER',
    'Trainer Batch Module'
),
(
    'module.trainer.attendance',
    'ATTENDANCE',
    'MODULE',
    'Trainer Attendance Management',
    'Trainers can mark attendance for authorized learners
     in their assigned batches on eligible working days.
     Corrections are subject to the configured correction window
     and assignment permissions.',
    ARRAY['mark attendance', 'present', 'absent', 'late'],
    'TRAINER',
    'Trainer Attendance Module'
),
(
    'module.trainer.leave',
    'LEAVE',
    'MODULE',
    'Trainer Leave Management',
    'Trainers can review and decide eligible leave applications
     when trainer leave approval is enabled by the administrator.
     Access is restricted by batch assignment permissions.',
    ARRAY['leave', 'approval', 'reject', 'request'],
    'TRAINER',
    'Trainer Leave Module'
),
(
    'module.trainer.reports',
    'REPORT',
    'MODULE',
    'Trainer Reports',
    'Trainers can access daily, monthly and batch-wise attendance
     reports within their authorized batch scope.',
    ARRAY['report', 'attendance report', 'analytics'],
    'TRAINER',
    'Trainer Reporting Module'
),

-- Learner modules

(
    'module.learner.dashboard',
    'DASHBOARD',
    'MODULE',
    'Learner Dashboard',
    'Learners can view their current batch, attendance status,
     attendance summary, recent leave applications and notifications.',
    ARRAY['dashboard', 'my attendance', 'overview'],
    'LEARNER',
    'Learner Dashboard'
),
(
    'module.learner.attendance',
    'ATTENDANCE',
    'MODULE',
    'My Attendance',
    'Learners can view their own attendance records, attendance
     history, attendance percentage and attendance summaries.',
    ARRAY['attendance', 'percentage', 'history', 'absent'],
    'LEARNER',
    'Learner Attendance Module'
),
(
    'module.learner.leave',
    'LEAVE',
    'MODULE',
    'My Leave Applications',
    'Learners can submit full-day or half-day leave applications,
     track application status, view leave balances and cancel
     their own eligible pending applications.',
    ARRAY['apply leave', 'leave balance', 'cancel leave'],
    'LEARNER',
    'Learner Leave Module'
),
(
    'module.learner.calendar',
    'CALENDAR',
    'MODULE',
    'Attendance Calendar',
    'Learners can view their monthly calendar, attendance status,
     applicable holidays, working days, non-working days
     and leave information.',
    ARRAY['calendar', 'holiday', 'schedule', 'monthly'],
    'LEARNER',
    'Learner Calendar Module'
),
(
    'module.learner.batches',
    'BATCH',
    'MODULE',
    'My Batches',
    'Learners can view their assigned batch information,
     course details and batch schedule.',
    ARRAY['batch', 'course', 'schedule', 'assignment'],
    'LEARNER',
    'Learner Batch Module'
),
(
    'module.learner.reports',
    'REPORT',
    'MODULE',
    'My Attendance Report',
    'Learners can view their own individual attendance report,
     attendance summary and leave summary.',
    ARRAY['report', 'my report', 'attendance summary'],
    'LEARNER',
    'Learner Reporting Module'
)

ON CONFLICT (knowledge_key) DO NOTHING;