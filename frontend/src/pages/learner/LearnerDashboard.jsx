import { useState } from 'react';
import LearnerCalendarPreview from '@/components/charts/LearnerCalendarPreview';
import AttendanceTrendPanel from '@/components/charts/AttendanceTrendPanel';
import { ATTENDANCE_CHART_COLORS as COLORS, formatDistributionPercentage } from '@/components/charts/attendanceChartConfig';
import useDashboard from '@/services/useDashboard';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Divider,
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
  SchoolOutlined,
  CalendarMonthOutlined,
  EventAvailableOutlined,
  CheckCircleOutlined,
  AccessTimeOutlined,
  NotificationsOutlined,
  RefreshOutlined,
  PercentOutlined,
  FactCheckOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import dayjs from 'dayjs';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';
import KpiCard from '@/components/common/KpiCard';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

import LeaveStatusChip
  from '@/features/leaves/LeaveStatusChip';

import dashboardService
  from '@/services/dashboardService';


// Use the same equivalent-day values for the ring and its text alternative.
function distributionGradient(items) {
  const total = items.reduce((sum, item) => sum + item.value, 0);
  if (!total) return 'none';

  let cumulative = 0;
  const stops = items.map(({ color, value }) => {
    const start = (cumulative / total) * 100;
    cumulative += value;
    const end = (cumulative / total) * 100;
    return `${color} ${start}% ${end}%`;
  });

  return `conic-gradient(${stops.join(', ')})`;
}

function AttendanceDistribution({ items }) {
  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', sm: 'auto minmax(0, 1fr)' },
        alignItems: 'center',
        gap: { xs: 2, sm: 5 },
        maxWidth: 620,
        mx: 'auto',
        mt: 2,
      }}
    >
      <Box
        aria-hidden="true"
        sx={{
          width: { xs: 144, sm: 180 },
          maxWidth: '100%',
          aspectRatio: '1',
          mx: 'auto',
          borderRadius: '50%',
          backgroundImage: distributionGradient(items),
          maskImage: 'radial-gradient(circle, transparent 45%, black 46%)',
        }}
      />
      <Box component="dl" sx={{ m: 0 }}>
        {items.map(({ name, value, color }) => (
          <Box key={name} sx={{ display: 'flex', gap: 2, py: 1 }}>
            <Typography component="dt" variant="body2" sx={{ flex: 1 }}>
              <Box
                component="span"
                sx={{
                  display: 'inline-block', width: 10, height: 10,
                  bgcolor: color, borderRadius: '50%', mr: 1,
                }}
              />
              {name}
            </Typography>
            <Typography component="dd" variant="body2" sx={{ m: 0, fontWeight: 600 }}>
              {value} {value === 1 ? 'day' : 'days'} ({formatDistributionPercentage(value, items.reduce((sum, item) => sum + item.value, 0))})
            </Typography>
          </Box>
        ))}
      </Box>
    </Box>
  );
}

export default function LearnerDashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const { data, loading, error, refresh, warnings } =
    useDashboard(dashboardService.getLearnerDashboard, 'me');

  const summary = data?.attendanceSummary;
  const currentBatch = data?.currentBatch;
  const todayAttendance = data?.todayAttendance;
  const [calendarToday, setCalendarToday] = useState(null);
  const today = calendarToday?.date === data?.dashboardDate && calendarToday?.revision === data?.generatedAt ? calendarToday?.day : null;
  const todayMessage = today?.holiday
    ? `Holiday${today.holidayName ? `: ${today.holidayName}` : ''}. Attendance is not required.`
    : today && !today.assigned ? 'No batch assignment for today.'
    : today && !today.workingDay ? 'Non-working day. Attendance is not required.'
    : today?.attendanceStatus === 'ON_LEAVE' || (today?.leaveStatus === 'APPROVED' && Number(today.leaveFraction) === 1) ? 'Approved full-day leave.'
    : today?.workingDay ? 'Attendance is pending for today.'
    : 'No attendance record is available for today.';

  const percentage =
    summary?.attendancePercentage == null
      ? '—'
      : `${Number(
          summary.attendancePercentage
        ).toFixed(2)}%`;

  const metrics = [
    {
      title: 'Attendance Percentage',
      value: percentage,
      icon: PercentOutlined,
      color: '#2563eb',
    },
    {
      title: 'Present Days',
      value: summary?.presentDays,
      icon: CheckCircleOutlined,
      color: COLORS.present,
    },
    {
      title: 'Absent Days',
      value: summary?.absentDays,
      icon: FactCheckOutlined,
      color: COLORS.absent,
    },
    {
      title: 'Late Days',
      value: summary?.lateDays,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'Approved Leave Days',
      value: summary?.approvedLeaveDays,
      icon: EventAvailableOutlined,
      color: COLORS.leave,
    },
    {
      title: 'Pending Leave Applications',
      value: data?.pendingLeaveApplications,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'Pending Attendance Days',
      value: summary?.pendingDays,
      icon: CalendarMonthOutlined,
      color: '#64748b',
    },
    {
      title: 'Unread Notifications',
      value: data?.notificationSummary?.unreadNotifications,
      icon: NotificationsOutlined,
      color: '#7c3aed',
    },
  ];

  const chartData = [
    {
      name: 'Attended credit',
      value: Number(summary?.attendedDays ?? 0),
      color: COLORS.present,
    },
    {
      name: 'Uncredited countable',
      value: Number(summary?.absentEquivalentDays ?? 0),
      color: COLORS.absent,
    },
    {
      name: 'Excluded working time',
      value: Math.max(0, Number(summary?.workingDays ?? 0) - Number(summary?.eligibleAttendanceDays ?? 0) - Number(summary?.pendingEquivalentDays ?? 0)),
      color: COLORS.leave,
    },
    {
      name: 'Pending',
      value: Number(summary?.pendingEquivalentDays ?? 0),
      color: COLORS.pending,
    },
  ].filter((item) => item.value > 0);

  const quickActions = [
    {
      label: 'My Attendance',
      icon: FactCheckOutlined,
      path: '/learner/attendance',
    },
    {
      label: 'Attendance Calendar',
      icon: CalendarMonthOutlined,
      path: '/learner/calendar',
    },
    {
      label: 'Apply for Leave',
      icon: EventAvailableOutlined,
      path: '/learner/leaves',
    },
    {
      label: 'My Batches',
      icon: SchoolOutlined,
      path: '/learner/batches',
    },
    {
      label: 'My Reports',
      icon: FactCheckOutlined,
      path: '/learner/reports',
    },
    {
      label: 'Notifications',
      icon: NotificationsOutlined,
      path: '/notifications',
    },
  ];

  return (
    <Stack
  spacing={{ xs: 2, sm: 2.5, lg: 3 }}
  sx={{ minWidth: 0 }}
>
      <PageHeader
        title={`Welcome, ${data?.learner?.fullName || user?.fullName || 'Learner'}`}
        description={data?.learner?.learnerCode
          ? `Learner code · ${data.learner.learnerCode}`
          : 'Track your attendance, batch information and leave applications.'}
        actions={
          <Button
            variant="outlined"
            sx={{ alignSelf: 'center', flexShrink: 0, minHeight: 40 }}
            startIcon={<RefreshOutlined />}
            disabled={loading}
            onClick={refresh}
          >
            Refresh
          </Button>
        }
      />

      {loading && <LinearProgress />}


      {warnings === null && <Alert severity="info">Attendance warnings unavailable. Refresh to retry.</Alert>}

      {warnings?.length > 0 && (
        <Alert severity="warning" action={
          <Button color="inherit" onClick={() => navigate('/learner/attendance')}>Details</Button>
        }>{warnings[0]}</Alert>
      )}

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

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'minmax(0, 1fr)',
            md: 'repeat(2, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        <Card>
          <CardContent>
            <Stack spacing={2}>
              <Typography variant="h6">
                Current Batch
              </Typography>

              {currentBatch ? (
                <>
                  <Typography
                    variant="h5"
                    color="primary.main"
                    fontWeight={700}
                  >
                    {currentBatch.batchName}
                  </Typography>

                  <Typography color="text.secondary">
                    {currentBatch.batchCode}
                    {' • '}
                    {currentBatch.courseName}
                  </Typography>

                  <Divider />

                  <Typography variant="body2">
                    Start Date:
                    {' '}{currentBatch.startDate}
                  </Typography>

                  <Typography variant="body2">
                    End Date:
                    {' '}
                    {currentBatch.endDate || 'Open-ended'}
                  </Typography>
                </>
              ) : (
                <Typography color="text.secondary">
                  {loading
                    ? 'Loading batch information...'
                    : 'No current batch information available.'}
                </Typography>
              )}
            </Stack>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Stack spacing={2}>
              <Typography variant="h6">
                Today's Attendance
              </Typography>

              <Typography color="text.secondary">
                {data?.dashboardDate
                  ? dayjs(data.dashboardDate)
                      .format('DD MMMM YYYY')
                  : '—'}
              </Typography>

              {todayAttendance ? (
                <>
                  <Box>
                    <AttendanceStatusChip
                      status={todayAttendance.status}
                      leaveFraction={
                        todayAttendance.leaveFraction
                      }
                    />
                  </Box>

                  <Typography variant="body2">
                    Marked By:
                    {' '}
                    {todayAttendance.markedByName || '—'}
                  </Typography>

                  <Typography
                    variant="body2"
                    sx={{ overflowWrap: 'anywhere' }}
                  >
                    Remarks:
                    {' '}
                    {todayAttendance.remarks || 'None'}
                  </Typography>
                </>
              ) : (
                <Alert severity="info">
                  {loading
                    ? 'Loading attendance...'
                    : todayMessage}
                </Alert>
              )}
            </Stack>
          </CardContent>
        </Card>
      </Box>

      <Box
        sx={{
  display: 'grid',
  gridTemplateColumns: {
    xs: 'minmax(0, 1fr)',
    sm: 'repeat(2, minmax(0, 1fr))',
    md: 'repeat(2, minmax(0, 1fr))',
    xl: 'repeat(4, minmax(0, 1fr))',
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

      {summary && (
        <Typography
          variant="body2"
          color="text.secondary"
        >
          <strong>Total working days · {summary.workingDays ?? '—'}</strong>
          {' · '}{summary.fromDate} to {summary.toDate}
        </Typography>
      )}

      {summary?.calculationComplete === false && (
        <Alert severity="warning">
          Your attendance percentage is provisional
          because some attendance records are pending.
        </Alert>
      )}

      <Card>
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6">
              Quick Actions
            </Typography>

            <Stack
              direction="row"
              spacing={1.5}
              useFlexGap
              sx={{
                flexWrap: 'wrap',
                '& > button': { width: { xs: '100%', sm: 'auto' } },
              }}
            >
              {quickActions.map((action) => {
                const ActionIcon = action.icon;

                return (
                  <Button
                    key={action.path}
                    variant="outlined"
                    startIcon={<ActionIcon />}
                    onClick={() =>
                      navigate(action.path)
                    }
                  >
                    {action.label}
                  </Button>
                );
              })}
            </Stack>
          </Stack>
        </CardContent>
      </Card>

      {data && <AttendanceTrendPanel revision={data.generatedAt} showRecovery />}

      {data?.dashboardDate && (
        <LearnerCalendarPreview
          dashboardDate={data.dashboardDate}
          revision={data.generatedAt}
          onTodayChange={setCalendarToday}
          onOpenCalendar={() => navigate('/learner/calendar')}
        />
      )}


      <Card>
        <CardContent>
          <Typography variant="h6">
            Attendance Distribution
          </Typography>

          <Typography
            variant="body2"
            color="text.secondary"
          >
            Distribution by equivalent working days.
          </Typography>

          {chartData.length > 0 ? (
            <AttendanceDistribution items={chartData} />
          ) : (
            <Alert severity="info" sx={{ mt: 2 }}>
              No attendance distribution is available.
            </Alert>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardContent>
          <Stack
            direction="row"
            sx={{
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: 1,
            }}
          >
            <Typography variant="h6">
              Recent Attendance
            </Typography>

            <Button
              onClick={() =>
                navigate('/learner/attendance')
              }
            >
              View All
            </Button>
          </Stack>
        </CardContent>

        <TableContainer className="adaptive-list width-760">
          <Table sx={{ minWidth: 600 }}>
            <TableHead>
              <TableRow>
                <TableCell>Date</TableCell>
                <TableCell>Batch</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Remarks</TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {(data?.recentAttendance ?? []).map(
                (record) => (
                  <TableRow
                    key={
                      record.id ??
                      `${record.attendanceDate}-${record.batch?.id}`
                    }
                    hover
                  >
                    <TableCell data-label="Date">
                      {record.attendanceDate}
                    </TableCell>

                    <TableCell data-label="Batch">
                      {record.batch?.batchName}
                    </TableCell>

                    <TableCell data-label="Status">
                      <AttendanceStatusChip
                        status={record.status}
                        leaveFraction={record.leaveFraction}
                      />
                    </TableCell>

                    <TableCell data-label="Remarks"
                      sx={{
                        maxWidth: 300,
                        overflowWrap: 'anywhere',
                      }}
                    >
                      {record.remarks || '—'}
                    </TableCell>
                  </TableRow>
                )
              )}

              {!loading &&
                !data?.recentAttendance?.length && (
                  <TableRow>
                    <TableCell
                      colSpan={4}
                      align="center"
                    >
                      No recent attendance records.
                    </TableCell>
                  </TableRow>
                )}
            </TableBody>
          </Table>
        </TableContainer>
      </Card>

      <Card>
        <CardContent>
          <Stack
            direction="row"
            sx={{
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: 1,
            }}
          >
            <Typography variant="h6">
              Recent Leave Applications
            </Typography>

            <Button
              onClick={() =>
                navigate('/learner/leaves')
              }
            >
              View All
            </Button>
          </Stack>
        </CardContent>

        <TableContainer className="adaptive-list width-760">
          <Table sx={{ minWidth: 600 }}>
            <TableHead>
              <TableRow>
                <TableCell>Leave Type</TableCell>
                <TableCell>From</TableCell>
                <TableCell>To</TableCell>
                <TableCell>Days</TableCell>
                <TableCell>Status</TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {(data?.recentLeaveApplications ?? []).map(
                (application) => (
                  <TableRow
                    key={application.id}
                    hover
                  >
                    <TableCell data-label="Leave Type">
                      {application.leaveType === 'HALF_DAY'
                        ? 'Half-day'
                        : 'Full-day'}
                    </TableCell>

                    <TableCell data-label="From">
                      {application.fromDate}
                    </TableCell>

                    <TableCell data-label="To">
                      {application.toDate}
                    </TableCell>

                    <TableCell data-label="Days">
                      {application.requestedLeaveDays}
                    </TableCell>

                    <TableCell data-label="Status">
                      <LeaveStatusChip
                        status={application.status}
                      />
                    </TableCell>
                  </TableRow>
                )
              )}

              {!loading &&
                !data?.recentLeaveApplications?.length && (
                  <TableRow>
                    <TableCell
                      colSpan={5}
                      align="center"
                    >
                      No recent leave applications.
                    </TableCell>
                  </TableRow>
                )}
            </TableBody>
          </Table>
        </TableContainer>
      </Card>

      {data?.generatedAt && (
        <Typography
          variant="caption"
          color="text.secondary"
          textAlign="right"
        >
          Last updated:
          {' '}
          {dayjs(data.generatedAt).format(
            'DD MMM YYYY, HH:mm:ss'
          )}
        </Typography>
      )}
    </Stack>
  );
}
