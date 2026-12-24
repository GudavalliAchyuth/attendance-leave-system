import AttendanceTrendPanel
  from '@/components/charts/AttendanceTrendPanel';

import BatchAttendancePerformanceCards
  from '@/components/charts/BatchAttendancePerformanceCards';

import useDashboard from '@/services/useDashboard';
import useAttendanceTrend from '@/services/useAttendanceTrend';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';

import {
  GroupsOutlined,
  SchoolOutlined,
  CheckCircleOutlined,
  PendingActionsOutlined,
  EventAvailableOutlined,
  RefreshOutlined,
  NotificationsOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import dayjs from 'dayjs';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';
import KpiCard from '@/components/common/KpiCard';

import AttendanceSummary
  from '@/features/attendance/AttendanceSummary';

import dashboardService
  from '@/services/dashboardService';

export default function TrainerDashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const { data, loading, error, refresh } =
    useDashboard(dashboardService.getTrainerDashboard);

  const trend = useAttendanceTrend(data?.generatedAt);

  const batches = data?.batches ?? [];

  const metrics = [
    {
      title: 'Assigned Batches',
      value: data?.assignedBatchCount,
      icon: SchoolOutlined,
      color: '#2563eb',
    },
    {
      title: 'Assigned Learners',
      value: data?.assignedLearnerCount,
      icon: GroupsOutlined,
      color: '#0284c7',
    },
    {
      title: 'Attendance Completed',
      value: data?.completedAttendanceBatches,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Attendance Pending',
      value: data?.pendingAttendanceBatches,
      icon: PendingActionsOutlined,
      color: '#d97706',
    },
    {
      title: 'Pending Leave Requests',
      value: data?.leaveApprovalEnabled
        ? data?.pendingLeaveApplications
        : 'N/A',
      icon: EventAvailableOutlined,
      color: '#d97706',
    },
    {
      title: 'Unread Notifications',
      value: data?.notificationSummary?.unreadNotifications,
      icon: NotificationsOutlined,
      color: '#7c3aed',
    },
  ];

  function attendanceState(item) {
    if (item.holiday) {
      return {
        label: 'Holiday',
        color: 'info',
      };
    }

    if (!item.workingDay) {
      return {
        label: 'Non-working Day',
        color: 'default',
      };
    }

    if (item.attendanceCompleted) {
      return {
        label: 'Completed',
        color: 'success',
      };
    }

    return {
      label: 'Pending',
      color: 'warning',
    };
  }

  return (
    <Stack spacing={3} sx={{ minWidth: 0 }}>
      {/* Dashboard heading */}

      <PageHeader
        title={`Welcome, ${
          data?.trainer?.fullName ||
          user?.fullName ||
          'Trainer'
        }`}
        description="Manage your assigned batches, attendance and learner activities."
        actions={
          <Button
            variant="outlined"
            sx={{
              alignSelf: 'center',
              flexShrink: 0,
              minHeight: 40,
            }}
            startIcon={<RefreshOutlined />}
            disabled={loading}
            onClick={refresh}
          >
            Refresh
          </Button>
        }
      />

      {loading && <LinearProgress />}

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={refresh}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {data?.dashboardDate && (
        <Typography
          variant="body2"
          color="text.secondary"
        >
          Dashboard Date:{' '}
          {dayjs(data.dashboardDate).format('DD MMMM YYYY')}
        </Typography>
      )}

      {/* KPI cards */}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'minmax(0, 1fr)',
            sm: 'repeat(2, minmax(0, 1fr))',
            md: 'repeat(3, minmax(0, 1fr))',
            xl: 'repeat(3, minmax(0, 1fr))',
          },
          gap: { xs: 1.5, sm: 2 },
          alignItems: 'stretch',
        }}
      >
        {metrics.map((metric) => (
          <KpiCard
            key={metric.title}
            {...metric}
            loading={loading && !data}
          />
        ))}
      </Box>

      {/* Important alerts */}

      {data?.pendingAttendanceBatches > 0 && (
        <Alert
          severity="warning"
          action={
            <Button
              color="inherit"
              onClick={() => navigate('/trainer/attendance')}
            >
              Review
            </Button>
          }
        >
          Batches with pending attendance today:{' '}
          {data.pendingAttendanceBatches}
        </Alert>
      )}

      {data && (
        <Alert
          severity={
            data.leaveApprovalEnabled
              ? 'success'
              : 'info'
          }
        >
          {data.leaveApprovalEnabled
            ? 'Trainer leave approval is enabled.'
            : 'Leave approval is currently managed by administrators.'}
        </Alert>
      )}

      {/* Quick actions */}

      <Card>
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6">
              Quick Actions
            </Typography>

            <Stack
              direction="row"
              spacing={2}
              useFlexGap
              sx={{
                flexWrap: 'wrap',
                '& > button': {
                  width: { xs: '100%', sm: 'auto' },
                },
              }}
            >
              <Button
                variant="contained"
                startIcon={<CheckCircleOutlined />}
                onClick={() =>
                  navigate('/trainer/attendance')
                }
              >
                Mark Attendance
              </Button>

              <Button
                variant="outlined"
                startIcon={<GroupsOutlined />}
                onClick={() =>
                  navigate('/trainer/batches')
                }
              >
                My Batches
              </Button>

              <Button
                variant="outlined"
                startIcon={<EventAvailableOutlined />}
                onClick={() =>
                  navigate('/trainer/leaves')
                }
              >
                Leave Applications
              </Button>

              <Button
                variant="outlined"
                startIcon={<NotificationsOutlined />}
                onClick={() =>
                  navigate('/notifications')
                }
              >
                Notifications
              </Button>
            </Stack>
          </Stack>
        </CardContent>
      </Card>

      {/* New batch attendance performance cards */}

      <BatchAttendancePerformanceCards
        batches={batches}
        threshold={trend.data?.warningTarget}
        loading={loading && !data}
      />

      {/* Monthly attendance analytics */}

      {data && (
        <AttendanceTrendPanel
          revision={data.generatedAt}
          trendResult={trend}
        />
      )}

      {/* Detailed assigned batch overview */}

      <Card>
        <CardContent>
          <Typography variant="h6">
            Assigned Batch Overview
          </Typography>

          <Typography
            variant="body2"
            color="text.secondary"
          >
            Detailed attendance records for assigned batches.
          </Typography>
        </CardContent>

        <TableContainer className="adaptive-list width-1180">
          <Table sx={{ minWidth: 950 }}>
            <TableHead>
              <TableRow>
                <TableCell>Batch</TableCell>
                <TableCell>Learners</TableCell>
                <TableCell>Present</TableCell>
                <TableCell>Absent</TableCell>
                <TableCell>Late</TableCell>
                <TableCell>On Leave</TableCell>
                <TableCell>Pending</TableCell>
                <TableCell>Attendance %</TableCell>
                <TableCell>Status</TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {batches.map((item) => {
                const state = attendanceState(item);

                return (
                  <TableRow
                    key={item.batch?.id}
                    hover
                  >
                    <TableCell data-label="Batch">
                      <Typography fontWeight={600}>
                        {item.batch?.batchName}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        {item.batch?.batchCode}
                      </Typography>
                    </TableCell>

                    <TableCell data-label="Learners">
                      {item.totalLearners}
                    </TableCell>

                    <TableCell
                      data-label="Present"
                      sx={{ color: 'success.main' }}
                    >
                      {item.presentCount}
                    </TableCell>

                    <TableCell
                      data-label="Absent"
                      sx={{ color: 'error.main' }}
                    >
                      {item.absentCount}
                    </TableCell>

                    <TableCell
                      data-label="Late"
                      sx={{ color: 'warning.main' }}
                    >
                      {item.lateCount}
                    </TableCell>

                    <TableCell data-label="On Leave">
                      {item.onLeaveCount}

                      {item.halfDayLeaveCount > 0 && (
                        <Typography
                          display="block"
                          variant="caption"
                          color="text.secondary"
                        >
                          Half-day:{' '}
                          {item.halfDayLeaveCount}
                        </Typography>
                      )}
                    </TableCell>

                    <TableCell data-label="Pending">
                      {item.pendingCount}
                    </TableCell>

                    <TableCell data-label="Attendance %">
                      {item.attendancePercentage == null
                        ? '—'
                        : `${Number(
                            item.attendancePercentage
                          ).toFixed(2)}%`}
                    </TableCell>

                    <TableCell data-label="Status">
                      <Chip
                        size="small"
                        label={state.label}
                        color={state.color}
                        variant="outlined"
                      />
                    </TableCell>
                  </TableRow>
                );
              })}

              {!loading && batches.length === 0 && (
                <TableRow>
                  <TableCell
                    colSpan={9}
                    align="center"
                    sx={{ py: 5 }}
                  >
                    No assigned batches found.
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>
      </Card>

      {/* Existing attendance summary */}

      <AttendanceSummary
        summary={data?.attendanceSummary}
        loading={loading && !data}
      />

      {data?.generatedAt && (
        <Typography
          variant="caption"
          color="text.secondary"
          textAlign="right"
        >
          Last updated:{' '}
          {dayjs(data.generatedAt).format(
            'DD MMM YYYY, HH:mm:ss'
          )}
        </Typography>
      )}
    </Stack>
  );
}