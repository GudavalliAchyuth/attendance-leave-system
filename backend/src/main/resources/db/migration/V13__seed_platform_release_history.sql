INSERT INTO platform_updates (
    version,
    update_type,
    module_name,
    title,
    description,
    target_role,
    published,
    published_at
)
VALUES

(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'AUTHENTICATION',
    'Account Security Features',
    'The platform includes login, logout, password changes,
     password recovery workflows and role-based access control.',
    'ALL',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'DASHBOARD',
    'Role-Specific Dashboards',
    'Dedicated dashboards are available for administrators,
     trainers and learners.',
    'ALL',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'ACCOUNT',
    'Learner and Trainer Management',
    'Administrators can manage learner and trainer accounts
     and account activation status.',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'BATCH',
    'Batch Management',
    'Administrators can manage batch information,
     course schedules and batch lifecycle status.',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'ASSIGNMENT',
    'Batch Assignment Management',
    'The platform supports learner and trainer assignments,
     effective assignment dates and learner transfers.',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'ATTENDANCE',
    'Attendance Management',
    'The platform supports attendance marking,
     attendance history, summaries and authorized corrections.',
    'ALL',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'ATTENDANCE',
    'Attendance Audit History',
    'Administrators can review attendance changes,
     correction reasons and responsible users.',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'LEAVE',
    'Leave Management',
    'The platform supports full-day and half-day leave,
     application tracking and authorized leave decisions.',
    'ALL',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'REPORT',
    'Attendance Reports',
    'Role-specific attendance reporting is available.
     Report access depends on user permissions.',
    'ALL',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'CALENDAR',
    'Learner Attendance Calendar',
    'Learners can view monthly attendance,
     applicable holidays and leave information.',
    'LEARNER',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'HOLIDAY',
    'Holiday Management',
    'Administrators can configure academy-wide
     and batch-specific holidays.',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'NOTIFICATION',
    'Application Notifications',
    'Users can view relevant application notifications
     and manage their read status.',
    'ALL',
    TRUE,
    CURRENT_TIMESTAMP
),
(
    '0.0.1-SNAPSHOT',
    'ANNOUNCEMENT',
    'SETTINGS',
    'Configurable Application Policies',
    'Administrators can configure supported attendance,
     leave, assignment and notification policies.',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
)

ON CONFLICT (version, module_name, title) DO NOTHING;