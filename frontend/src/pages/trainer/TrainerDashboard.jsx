import AttendanceTrendPanel from '@/components/charts/AttendanceTrendPanel';
import { ATTENDANCE_CHART_COLORS as COLORS } from '@/components/charts/attendanceChartConfig';
import AttendanceChartTooltip from '@/components/charts/AttendanceChartTooltip';
import useDashboard from '@/services/useDashboard';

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

import {
  BarChart,
  Bar,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  Legend,
  ResponsiveContainer,
  LabelList,
} from 'recharts';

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

  const chartData = batches.map((item) => ({
    name: item.batch?.batchCode ?? 'Batch',
    Present: item.presentCount ?? 0,
    Absent: item.absentCount ?? 0,
    Late: item.lateCount ?? 0,
    'On Leave': item.onLeaveCount ?? 0,
    Pending: item.pendingCount ?? 0,
  }));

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
    <Stack spacing={3}>
      <PageHeader
        title={`Welcome, ${data?.trainer?.fullName || user?.fullName || 'Trainer'}`}
        description="Manage your assigned batches, attendance and learner activities."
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

      {data?.pendingAttendanceBatches > 0 && (
        <Alert severity="warning" action={
          <Button color="inherit" onClick={() => navigate('/trainer/attendance')}>Review</Button>
        }>Batches with pending attendance today · {data.pendingAttendanceBatches}</Alert>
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

      {data?.dashboardDate && (
        <Typography
          variant="body2"
          color="text.secondary"
        >
          Dashboard Date:
          {' '}
          {dayjs(data.dashboardDate).format(
            'DD MMMM YYYY'
          )}
        </Typography>
      )}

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
                '& > button': { width: { xs: '100%', sm: 'auto' } },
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

      <Card>
        <CardContent>
          <Typography
            variant="h6"
            sx={{ mb: 2 }}
          >
            Today's Batch Attendance
          </Typography>

          {chartData.length > 0 ? (
            <Box
              sx={{
                overflowX: 'auto',
                width: '100%',
              }}
            >
              <Box
                sx={{
                  height: { xs: 280, sm: 320 },
                  minWidth: Math.max(
                    320,
                    chartData.length * 116
                  ),
                }}
              >
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <BarChart data={chartData} maxBarSize={64}>
                    <CartesianGrid
                      strokeDasharray="3 3"
                    />

                    <XAxis dataKey="name" minTickGap={12} tick={{ fontSize: 12 }} />

                    <YAxis width={42} allowDecimals={false} />

                    <Tooltip content={<AttendanceChartTooltip />} />
                    <Legend />

                    <Bar
                      isAnimationActive={false}
                      dataKey="Present"
                      stackId="attendance"
                      fill={COLORS.present}>
                      <LabelList position="center" fill="#ffffff" fontSize={11} formatter={(value) => Number(value) > 0 ? value : ""} />
                    </Bar>

                    <Bar
                      isAnimationActive={false}
                      dataKey="Absent"
                      stackId="attendance"
                      fill={COLORS.absent}>
                      <LabelList position="center" fill="#ffffff" fontSize={11} formatter={(value) => Number(value) > 0 ? value : ""} />
                    </Bar>

                    <Bar
                      isAnimationActive={false}
                      dataKey="Late"
                      stackId="attendance"
                      fill={COLORS.late}>
                      <LabelList position="center" fill="#ffffff" fontSize={11} formatter={(value) => Number(value) > 0 ? value : ""} />
                    </Bar>

                    <Bar
                      isAnimationActive={false}
                      dataKey="On Leave"
                      stackId="attendance"
                      fill={COLORS.leave}>
                      <LabelList position="center" fill="#ffffff" fontSize={11} formatter={(value) => Number(value) > 0 ? value : ""} />
                    </Bar>

                    <Bar
                      isAnimationActive={false}
                      dataKey="Pending"
                      stackId="attendance"
                      fill={COLORS.pending}>
                      <LabelList position="center" fill="#ffffff" fontSize={11} formatter={(value) => Number(value) > 0 ? value : ""} />
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </Box>
            </Box>
          ) : (
            <Alert severity="info">
              {loading
                ? 'Loading batch attendance...'
                : 'No batch attendance information is available.'}
            </Alert>
          )}
          {batches.length > 0 && (
            <Stack spacing={0.75} sx={{ mt: 2 }}>
              {batches.map((item) => (
                <Stack key={item.batch?.id} direction="row" justifyContent="space-between" gap={1}>
                  <Typography variant="body2">{item.batch?.batchCode}</Typography>
                  <Typography variant="body2" fontWeight={600}>
                    {item.attendancePercentage == null ? 'N/A' : `${Number(item.attendancePercentage).toFixed(2)}%`}
                  </Typography>
                </Stack>
              ))}
              <Typography variant="caption" color="text.secondary">Official attendance percentage by batch</Typography>
            </Stack>
          )}
        </CardContent>
      </Card>

      {data && (
        <AttendanceTrendPanel
          revision={data.generatedAt}
          comparisonRows={batches.map(item => ({
            id: item.batch?.id,
            label: item.batch?.batchCode ?? 'Batch',
            percentage: item.attendancePercentage ?? null,
            provisional: (item.pendingCount ?? 0) > 0,
          }))}
        />
      )}

      <Card>
        <CardContent>
          <Typography variant="h6">
            Assigned Batch Overview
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

                    <TableCell data-label="Present"
                      sx={{ color: 'success.main' }}
                    >
                      {item.presentCount}
                    </TableCell>

                    <TableCell data-label="Absent"
                      sx={{ color: 'error.main' }}
                    >
                      {item.absentCount}
                    </TableCell>

                    <TableCell data-label="Late">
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
                          Half-day:
                          {' '}{item.halfDayLeaveCount}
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
