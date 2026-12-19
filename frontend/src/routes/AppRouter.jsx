import { lazy, Suspense } from 'react';
import {
  Navigate,
  Route,
  Routes,
  Link as RouterLink,
} from 'react-router-dom';

import {
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Stack,
  Typography,
} from '@mui/material';

import {
  ConstructionOutlined,
  LockOutlined,
  SearchOffOutlined,
} from '@mui/icons-material';

import { useAuth } from '@/context/AuthContext';

import ProtectedRoute from '@/routes/ProtectedRoute';
import LoginPage from '@/pages/auth/LoginPage';

const DashboardLayout = lazy(() =>
  import('@/layouts/DashboardLayout')
);
const AdminDashboard = lazy(() =>
  import('@/pages/admin/AdminDashboard')
);
const BatchManagementPage = lazy(() =>
  import('@/pages/admin/BatchManagementPage')
);
const AssignmentManagementPage = lazy(() =>
  import('@/pages/admin/AssignmentManagementPage')
);
const AccountManagementPage = lazy(() =>
  import('@/features/users/AccountManagementPage')
);
const AttendanceManagementPage = lazy(() =>
  import('@/pages/common/AttendanceManagementPage')
);
const LearnerAttendancePage = lazy(() =>
  import('@/pages/learner/LearnerAttendancePage')
);
const AttendanceAuditPage = lazy(() =>
  import('@/pages/admin/AttendanceAuditPage')
);
const LeaveManagementPage = lazy(() =>
  import('@/pages/common/LeaveManagementPage')
);
const LearnerLeavePage = lazy(() =>
  import('@/pages/learner/LearnerLeavePage')
);
const TrainerDashboard = lazy(() =>
  import('@/pages/trainer/TrainerDashboard')
);
const TrainerBatchesPage = lazy(() =>
  import('@/pages/trainer/TrainerBatchesPage')
);
const LearnerDashboard = lazy(() =>
  import('@/pages/learner/LearnerDashboard')
);
const LearnerCalendarPage = lazy(() =>
  import('@/pages/learner/LearnerCalendarPage')
);
const LearnerBatchesPage = lazy(() =>
  import('@/pages/learner/LearnerBatchesPage')
);
const ProfilePage = lazy(() =>
  import('@/pages/common/ProfilePage')
);
const ReportsPage = lazy(() =>
  import('@/pages/common/ReportsPage')
);
const NotificationsPage = lazy(() =>
  import('@/pages/common/NotificationsPage')
);
const HolidayManagementPage = lazy(() =>
  import('@/pages/admin/HolidayManagementPage')
);
const SettingsPage = lazy(() =>
  import('@/pages/admin/SettingsPage')
);
const ChangePasswordPage = lazy(() =>
  import('@/pages/common/ChangePasswordPage')
);
const PasswordRecoveryPage = lazy(() =>
  import('@/pages/auth/PasswordRecoveryPage')
);

const dashboardPaths = {
  ADMIN: '/admin/dashboard',
  TRAINER: '/trainer/dashboard',
  LEARNER: '/learner/dashboard',
};

function HomeRedirect() {
  const {
    user,
    authenticated,
    initializing,
  } = useAuth();

  if (initializing) {
    return (
      <Box
        sx={{
          minHeight: '100vh',
          display: 'grid',
          placeItems: 'center',
        }}
      >
        <CircularProgress />
      </Box>
    );
  }

  if (!authenticated || !user) {
    return <Navigate to="/login" replace />;
  }

  return (
    <Navigate
      to={dashboardPaths[user.role] || '/unauthorized'}
      replace
    />
  );
}

function PendingPage({ title, description }) {
  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4">
          {title}
        </Typography>

        <Typography
          color="text.secondary"
          sx={{ mt: 1 }}
        >
          {description}
        </Typography>
      </Box>

      <Card>
        <CardContent
          sx={{
            py: 8,
            textAlign: 'center',
          }}
        >
          <ConstructionOutlined
            sx={{
              fontSize: 64,
              color: 'primary.main',
              mb: 2,
            }}
          />

          <Typography variant="h6">
            Module under development
          </Typography>

          <Typography
            color="text.secondary"
            sx={{ mt: 1 }}
          >
            This module will be connected in an
            upcoming development batch.
          </Typography>
        </CardContent>
      </Card>
    </Stack>
  );
}

function ErrorPage({ unauthorized = false }) {
  const { user, authenticated } = useAuth();

  const destination =
    authenticated && user
      ? dashboardPaths[user.role] || '/login'
      : '/login';

  const Icon = unauthorized
    ? LockOutlined
    : SearchOffOutlined;

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'grid',
        placeItems: 'center',
        backgroundColor: 'background.default',
        p: 3,
      }}
    >
      <Card sx={{ maxWidth: 500, width: '100%' }}>
        <CardContent sx={{ p: 5 }}>
          <Stack
            spacing={3}
            alignItems="center"
            textAlign="center"
          >
            <Icon
              sx={{
                fontSize: 72,
                color: unauthorized
                  ? 'error.main'
                  : 'primary.main',
              }}
            />

            <Typography
              variant="h2"
              fontWeight={700}
            >
              {unauthorized ? '403' : '404'}
            </Typography>

            <Typography variant="h5">
              {unauthorized
                ? 'Access denied'
                : 'Page not found'}
            </Typography>

            <Typography color="text.secondary">
              {unauthorized
                ? 'You do not have permission to access this page.'
                : 'The requested page does not exist.'}
            </Typography>

            <Button
              component={RouterLink}
              to={destination}
              variant="contained"
            >
              {authenticated
                ? 'Return to dashboard'
                : 'Return to sign in'}
            </Button>
          </Stack>
        </CardContent>
      </Card>
    </Box>
  );
}

const adminPages = [
  {
    path: 'dashboard',
    title: 'Admin Dashboard',
    description: 'Monitor academy operations.',
  },
  {
    path: 'learners',
    title: 'Learner Management',
    description: 'Manage learner accounts and profiles.',
  },
  {
    path: 'trainers',
    title: 'Trainer Management',
    description: 'Manage trainer accounts and profiles.',
  },
  {
    path: 'batches',
    title: 'Batch Management',
    description: 'Create and manage training batches.',
  },
  {
    path: 'assignments',
    title: 'Batch Assignments',
    description: 'Assign learners and trainers to batches.',
  },
  {
    path: 'attendance',
    title: 'Attendance Management',
    description: 'Record and manage learner attendance.',
  },
  {
    path: 'leaves',
    title: 'Leave Management',
    description: 'Review and process leave applications.',
  },
  {
    path: 'holidays',
    title: 'Holiday Management',
    description: 'Manage academy and batch holidays.',
  },
  {
    path: 'reports',
    title: 'Reports',
    description: 'Generate and export attendance reports.',
  },
  {
    path: 'attendance-audit',
    title: 'Attendance Audit',
    description: 'Review attendance modification history.',
  },
  {
    path: 'settings',
    title: 'System Settings',
    description: 'Configure application policies.',
  },
];

const trainerPages = [
  {
    path: 'dashboard',
    title: 'Trainer Dashboard',
    description: 'Monitor assigned batches and learners.',
  },
  {
    path: 'batches',
    title: 'My Batches',
    description: 'View your assigned training batches.',
  },
  {
    path: 'attendance',
    title: 'Mark Attendance',
    description: 'Record attendance for assigned learners.',
  },
  {
    path: 'leaves',
    title: 'Leave Applications',
    description: 'Review assigned learner leave requests.',
  },
  {
    path: 'reports',
    title: 'Batch Reports',
    description: 'View assigned batch attendance reports.',
  },
];

const learnerPages = [
  {
    path: 'dashboard',
    title: 'Learner Dashboard',
    description: 'Monitor your attendance and leave status.',
  },
  {
    path: 'batches',
    title: 'My Batches',
    description: 'View your training batch information.',
  },
  {
    path: 'attendance',
    title: 'My Attendance',
    description: 'View your attendance history and percentage.',
  },
  {
    path: 'calendar',
    title: 'Attendance Calendar',
    description: 'View your monthly attendance calendar.',
  },
  {
    path: 'leaves',
    title: 'My Leaves',
    description: 'Apply for leave and track applications.',
  },
  {
    path: 'reports',
    title: 'My Reports',
    description: 'View and export your attendance reports.',
  },
];

const commonPages = [
  {
    path: 'notifications',
    title: 'Notifications',
    description: 'View your latest application updates.',
  },
  {
    path: 'profile',
    title: 'My Profile',
    description: 'View and manage your account information.',
  },
  {
    path: 'change-password',
    title: 'Change Password',
    description: 'Update your account password securely.',
  },
];

function renderPages(pages) {
  return pages.map((page) => (
    <Route
      key={page.path}
      path={page.path}
      element={
        <PendingPage
          title={page.title}
          description={page.description}
        />
      }
    />
  ));
}

export default function AppRouter() {
  return (
    <Suspense
      fallback={
        <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
          <CircularProgress aria-label="Loading page" />
        </Box>
      }
    >
      <AppRoutes />
    </Suspense>
  );
}

function AppRoutes() {
  return (
    <Routes>
      {/* Public routes */}

      <Route
        path="/"
        element={<HomeRedirect />}
      />

      <Route
        path="/login"
        element={<LoginPage />}
      />

      <Route
        path="/forgot-password"
        element={
          <PasswordRecoveryPage
            key="forgot"
            mode="forgot"
          />
        }
      />

      <Route
        path="/reset-password"
        element={
          <PasswordRecoveryPage
            key="reset"
            mode="reset"
          />
        }
      />

      {/* Admin routes */}

      <Route
        element={
          <ProtectedRoute
            allowedRoles={['ADMIN']}
          />
        }
      >
        <Route
          path="/admin"
          element={<DashboardLayout />}
        >
          <Route
            index
            element={
              <Navigate to="dashboard" replace />
            }
          />

          {/* Admin Dashboard */}

          <Route
            path="dashboard"
            element={<AdminDashboard />}
          />

          {/* Learner Management */}

          <Route
            path="learners"
            element={
              <AccountManagementPage
                key="learners"
                role="LEARNER"
              />
            }
          />

          {/* Trainer Management */}

          <Route
            path="trainers"
            element={
              <AccountManagementPage
                key="trainers"
                role="TRAINER"
              />
            }
          />

          {/* Batch Management */}

          <Route
            path="batches"
            element={<BatchManagementPage />}
          />

          {/* Assignment Management */}

          <Route
            path="assignments"
            element={<AssignmentManagementPage />}
          />

          {/* Attendance Management */}

          <Route
            path="attendance"
            element={<AttendanceManagementPage />}
          />

          {/* Attendance Audit */}

          <Route
            path="attendance-audit"
            element={<AttendanceAuditPage />}
          />

          {/* Leave Management */}

          <Route
            path="leaves"
            element={<LeaveManagementPage />}
          />

          {/* Admin Reports */}

          <Route
            path="reports"
            element={<ReportsPage key="admin-reports" />}
          />

          {/* Holiday Management */}

          <Route
            path="holidays"
            element={<HolidayManagementPage />}
          />

          {/* System Settings */}

          <Route
            path="settings"
            element={<SettingsPage />}
          />

          {/* Remaining admin placeholder pages */}

          {renderPages(
            adminPages.filter(
              (page) =>
                ![
                  'dashboard',
                  'learners',
                  'trainers',
                  'batches',
                  'assignments',
                  'attendance',
                  'attendance-audit',
                  'leaves',
                  'reports',
                  'holidays',
                  'settings',
                ].includes(page.path)
            )
          )}
        </Route>
      </Route>

      {/* Trainer routes */}

      <Route
        element={
          <ProtectedRoute
            allowedRoles={['TRAINER']}
          />
        }
      >
        <Route
          path="/trainer"
          element={<DashboardLayout />}
        >
          <Route
            index
            element={
              <Navigate to="dashboard" replace />
            }
          />

          {/* Trainer Dashboard */}

          <Route
            path="dashboard"
            element={<TrainerDashboard />}
          />

          {/* Trainer Batches */}

          <Route
            path="batches"
            element={<TrainerBatchesPage />}
          />

          {/* Trainer Attendance Management */}

          <Route
            path="attendance"
            element={<AttendanceManagementPage />}
          />

          {/* Trainer Leave Management */}

          <Route
            path="leaves"
            element={<LeaveManagementPage />}
          />

          {/* Trainer Reports */}

          <Route
            path="reports"
            element={<ReportsPage key="trainer-reports" />}
          />

          {/* Remaining trainer placeholder pages */}

          {renderPages(
            trainerPages.filter(
              (page) =>
                ![
                  'dashboard',
                  'batches',
                  'attendance',
                  'leaves',
                  'reports',
                ].includes(page.path)
            )
          )}
        </Route>
      </Route>

      {/* Learner routes */}

      <Route
        element={
          <ProtectedRoute
            allowedRoles={['LEARNER']}
          />
        }
      >
        <Route
          path="/learner"
          element={<DashboardLayout />}
        >
          <Route
            index
            element={
              <Navigate to="dashboard" replace />
            }
          />

          {/* Learner Dashboard */}

          <Route
            path="dashboard"
            element={<LearnerDashboard />}
          />

          {/* Learner Batches */}

          <Route
            path="batches"
            element={<LearnerBatchesPage />}
          />

          {/* Learner Attendance */}

          <Route
            path="attendance"
            element={<LearnerAttendancePage />}
          />

          {/* Learner Attendance Calendar */}

          <Route
            path="calendar"
            element={<LearnerCalendarPage />}
          />

          {/* Learner Leave Management */}

          <Route
            path="leaves"
            element={<LearnerLeavePage />}
          />

          {/* Learner Reports */}

          <Route
            path="reports"
            element={<ReportsPage key="learner-reports" />}
          />

          {/* Remaining learner placeholder pages */}

          {renderPages(
            learnerPages.filter(
              (page) =>
                ![
                  'dashboard',
                  'batches',
                  'attendance',
                  'calendar',
                  'leaves',
                  'reports',
                ].includes(page.path)
            )
          )}
        </Route>
      </Route>

      {/* Shared authenticated routes */}

      <Route
        element={
          <ProtectedRoute
            allowedRoles={[
              'ADMIN',
              'TRAINER',
              'LEARNER',
            ]}
          />
        }
      >
        <Route element={<DashboardLayout />}>

          {/* Common Profile Page */}

          <Route
            path="profile"
            element={<ProfilePage />}
          />

          {/* Common Notifications Page */}

          <Route
            path="notifications"
            element={<NotificationsPage />}
          />

          {/* Common Change Password Page */}

          <Route
            path="change-password"
            element={<ChangePasswordPage />}
          />

          {/* Remaining common placeholder pages */}

          {renderPages(
            commonPages.filter(
              (page) =>
                ![
                  'notifications',
                  'profile',
                  'change-password',
                ].includes(page.path)
            )
          )}
        </Route>
      </Route>

      {/* Error routes */}

      <Route
        path="/unauthorized"
        element={<ErrorPage unauthorized />}
      />

      <Route
        path="*"
        element={<ErrorPage />}
      />
    </Routes>
  );
}
