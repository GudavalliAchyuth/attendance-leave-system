import AttendanceTrendPanel from '@/components/charts/AttendanceTrendPanel';
import { ATTENDANCE_CHART_COLORS as COLORS, formatDistributionPercentage } from '@/components/charts/attendanceChartConfig';
import AttendanceChartTooltip from '@/components/charts/AttendanceChartTooltip';
import useDashboard from '@/services/useDashboard';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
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
  PeopleOutlined,
  SchoolOutlined,
  GroupsOutlined,
  EventNoteOutlined,
  FactCheckOutlined,
  CheckCircleOutlined,
  PersonOffOutlined,
  ScheduleOutlined,
  RefreshOutlined,
  AssignmentLateOutlined,
} from '@mui/icons-material';

import {
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  LabelList,
} from 'recharts';

import { useNavigate } from 'react-router-dom';

import KpiCard from '@/components/common/KpiCard';
import dashboardService from '@/services/dashboardService';
import { useAuth } from '@/context/AuthContext';


const leaveStatusColors = {
  APPROVED: 'success',
  REJECTED: 'error',
  PENDING: 'warning',
  CANCELLED: 'default',
};

const kpiGrid = {
  display: 'grid',
  gridTemplateColumns: {
    xs: 'minmax(0, 1fr)',
    sm: 'repeat(2, minmax(0, 1fr))',
    xl: 'repeat(4, minmax(0, 1fr))',
  },
  gap: { xs: 1.5, sm: 2 },
  alignItems: 'stretch',
};

const chartGrid = {
  display: 'grid',
  gridTemplateColumns: {
    xs: 'minmax(0, 1fr)',
    lg: 'repeat(2, minmax(0, 1fr))',
  },
  gap: { xs: 2, sm: 3 },
};

function ChartEmpty({ message }) {
  return (
    <Box
      sx={{
        height: 260,
        display: 'grid',
        placeItems: 'center',
      }}
    >
      <Typography
        color="text.secondary"
        textAlign="center"
      >
        {message}
      </Typography>
    </Box>
  );
}

function ChartCard({
  title,
  subtitle,
  children,
}) {
  return (
    <Card sx={{ minWidth: 0 }}>
      <CardContent sx={{ p: { xs: 2, sm: 3 } }}>
        <Typography variant="h6">
          {title}
        </Typography>

        {subtitle && (
          <Typography
            variant="body2"
            color="text.secondary"
            sx={{ mt: 0.5, mb: 2 }}
          >
            {subtitle}
          </Typography>
        )}

        {children}
      </CardContent>
    </Card>
  );
}

function formatPercentage(value) {
  if (value === null || value === undefined) {
    return 'N/A';
  }

  const number = Number(value);

  return Number.isFinite(number)
    ? `${number.toFixed(2)}%`
    : 'N/A';
}

function formatTimestamp(value) {
  if (!value) return '—';

  const date = new Date(value);

  return Number.isNaN(date.getTime())
    ? '—'
    : date.toLocaleString('en-IN');
}

export default function AdminDashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const { data, loading, error, refresh: refreshDashboard, warnings } =
    useDashboard(dashboardService.getAdminDashboard, 'admin');

  const attendance = data?.attendanceSummary;
  const leave = data?.leaveSummary;

  const todayAttendance = [
    {
      name: 'Present',
      value: data?.todayPresent ?? 0,
      color: COLORS.present,
    },
    {
      name: 'Absent',
      value: data?.todayAbsent ?? 0,
      color: COLORS.absent,
    },
    {
      name: 'Late',
      value: data?.todayLate ?? 0,
      color: COLORS.late,
    },
    {
      name: 'On leave',
      value: data?.todayOnLeave ?? 0,
      color: COLORS.leave,
    },
    {
      name: 'Pending',
      value: data?.todayPending ?? 0,
      color: COLORS.pending,
    },
  ];

  const monthlyAttendance = [
    {
      name: 'Present',
      value: attendance?.presentDays ?? 0,
      color: COLORS.present,
    },
    {
      name: 'Absent',
      value: attendance?.absentDays ?? 0,
      color: COLORS.absent,
    },
    {
      name: 'Late',
      value: attendance?.lateDays ?? 0,
      color: COLORS.late,
    },
    {
      name: 'Full-day leave',
      value: attendance?.fullDayLeaveDays ?? 0,
      color: COLORS.leave,
    },
    {
      name: 'Pending',
      value: attendance?.pendingDays ?? 0,
      color: COLORS.pending,
    },
  ];

  const leaveDistribution = [
    {
      name: 'Approved',
      value: leave?.approvedApplications ?? 0,
      color: COLORS.present,
    },
    {
      name: 'Rejected',
      value: leave?.rejectedApplications ?? 0,
      color: COLORS.absent,
    },
    {
      name: 'Pending',
      value: leave?.pendingApplications ?? 0,
      color: COLORS.late,
    },
    {
      name: 'Cancelled',
      value: leave?.cancelledApplications ?? 0,
      color: COLORS.cancelled,
    },
  ];

  const totalToday = todayAttendance.reduce(
    (total, item) => total + item.value,
    0
  );

  const totalMonthly = monthlyAttendance.reduce(
    (total, item) => total + item.value,
    0
  );

  const totalLeave = leaveDistribution.reduce(
    (total, item) => total + item.value,
    0
  );

  const share = formatDistributionPercentage;

  const recentLeaves =
    data?.recentLeaveApplications ?? [];

  return (
    <Stack spacing={{ xs: 2, sm: 2.5, lg: 3 }} sx={{ minWidth: 0 }}>
      {/* Page heading */}

      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        spacing={2}
        sx={{
          justifyContent: 'space-between',
          alignItems: { xs: 'stretch', sm: 'center' },
          '& > .MuiButton-root': { flexShrink: 0, minHeight: 40 },
        }}
      >
        <Box>
          <Typography variant="h4">
            Admin Dashboard
          </Typography>

          <Typography
            color="text.secondary"
            sx={{ mt: 0.5 }}
          >
            Welcome, {user?.fullName || 'Administrator'}.
            Here is your academy overview.
          </Typography>

          {data?.dashboardDate && (
            <Typography
              variant="caption"
              color="text.secondary"
            >
              Reporting date: {data.dashboardDate}
            </Typography>
          )}
        </Box>

        <Button
          variant="outlined"
          startIcon={
            loading
              ? <CircularProgress size={18} />
              : <RefreshOutlined />
          }
          onClick={refreshDashboard}
          disabled={loading}
        >
          Refresh dashboard
        </Button>
      </Stack>

      {loading && <LinearProgress />}

      {warnings === null && <Alert severity="info">Attendance warnings unavailable. Refresh to retry.</Alert>}

      {warnings?.length > 0 && (
        <Alert severity="warning" role="status">
          <details>
            <summary style={{ cursor: 'pointer' }}>
              Monthly attendance · {warnings.filter(w => w.risk.level === 'LOW').length} below {warnings[0].risk.target ?? 75}%
              {' · '}{warnings.filter(w => w.risk.level === 'AT_RISK').length} at risk
            </summary>
            <Typography variant="body2" sx={{ my: 1 }}>
              Active rosters, lowest first. Pending days are excluded. At risk means one full absence would put the learner below {warnings[0].risk.target ?? 75}%.
            </Typography>
            <Box sx={{ maxHeight: 260, overflowY: 'auto' }}>
              {warnings.map(({ code, name, batch, risk }) => (
                <Box key={code + '-' + batch} sx={{ py: 1, borderTop: 1, borderColor: 'divider' }}>
                  <strong>{name} · {code} · {batch}</strong>
                  <Typography variant="body2">
                    {risk.rate}% {risk.provisional && '(provisional)'} · {risk.level === 'LOW'
                      ? 'Below target. Full days needed with no more absences — ' + risk.recoveryDays
                      : 'At risk. One absence would bring attendance to ' + risk.afterAbsence + '%'}
                  </Typography>
                </Box>
              ))}
            </Box>
          </details>
        </Alert>
      )}

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={refreshDashboard}
              disabled={loading}
            >
              Retry
            </Button>
          }
        >
          {error}
          {data && ' Previously loaded data is displayed.'}
        </Alert>
      )}

      {data && <AttendanceTrendPanel revision={data.generatedAt} />}

      {/* Academy KPIs */}

      <Typography variant="h6">
        Academy Overview
      </Typography>

      <Box sx={kpiGrid}>
        <KpiCard
          title="Total Learners"
          value={data?.totalLearners}
          subtitle={
            data
              ? `${data.activeLearners} active learners`
              : undefined
          }
          icon={PeopleOutlined}
          color="#2563eb"
          loading={loading && !data}
        />

        <KpiCard
          title="Total Trainers"
          value={data?.totalTrainers}
          subtitle={
            data
              ? `${data.activeTrainers} active trainers`
              : undefined
          }
          icon={SchoolOutlined}
          color="#7c3aed"
          loading={loading && !data}
        />

        <KpiCard
          title="Active Batches"
          value={data?.activeBatches}
          subtitle={
            data
              ? `${data.totalBatches} total batches`
              : undefined
          }
          icon={GroupsOutlined}
          color="#0284c7"
          loading={loading && !data}
        />

        <KpiCard
          title="Pending Leave Requests"
          value={data?.pendingLeaveApplications}
          subtitle="Awaiting review"
          icon={EventNoteOutlined}
          color="#d97706"
          loading={loading && !data}
        />
      </Box>

      {/* Today's attendance KPIs */}

      <Typography variant="h6">
        Today's Attendance
      </Typography>

      <Box sx={kpiGrid}>
        <KpiCard
          title="Eligible Learners"
          value={data?.todayEligibleLearners}
          subtitle="Scheduled for attendance"
          icon={FactCheckOutlined}
          color="#2563eb"
          loading={loading && !data}
        />

        <KpiCard
          title="Present"
          value={data?.todayPresent}
          subtitle="Present attendance records"
          icon={CheckCircleOutlined}
          color={COLORS.present}
          loading={loading && !data}
        />

        <KpiCard
          title="Absent"
          value={data?.todayAbsent}
          subtitle="Absent attendance records"
          icon={PersonOffOutlined}
          color={COLORS.absent}
          loading={loading && !data}
        />

        <KpiCard
          title="Late"
          value={data?.todayLate}
          subtitle="Late attendance records"
          icon={ScheduleOutlined}
          color={COLORS.late}
          loading={loading && !data}
        />

        <KpiCard
          title="On Leave"
          value={data?.todayOnLeave}
          subtitle="Full-day leave status"
          icon={EventNoteOutlined}
          color={COLORS.leave}
          loading={loading && !data}
        />

        <KpiCard
          title="Pending Attendance"
          value={data?.todayPending}
          subtitle="Unresolved attendance records"
          icon={AssignmentLateOutlined}
          color="#64748b"
          loading={loading && !data}
        />

        <KpiCard
          title="Monthly Attendance Rate"
          value={
            data
              ? formatPercentage(
                  attendance?.attendancePercentage
                )
              : undefined
          }
          subtitle={
            attendance
              ? attendance.calculationComplete
                ? 'Calculation complete'
                : 'Provisional percentage'
              : undefined
          }
          icon={FactCheckOutlined}
          color="#16a34a"
          loading={loading && !data}
        />

        <KpiCard
          title="Unassigned Learners"
          value={data?.unassignedLearners}
          subtitle={
            data
              ? `${data.unassignedTrainers} unassigned trainers`
              : undefined
          }
          icon={PeopleOutlined}
          color="#9333ea"
          loading={loading && !data}
        />
      </Box>

      {attendance &&
        !attendance.calculationComplete && (
          <Alert severity="warning">
            The monthly attendance percentage is
            provisional because some attendance records
            or leave decisions are still pending.
          </Alert>
        )}

      {/* Attendance charts */}

      <Box sx={chartGrid}>
        <ChartCard
          title="Today's Attendance Distribution"
          subtitle="Attendance status across eligible learners"
        >
          {totalToday > 0 ? (
            <>
              <Box sx={{ height: { xs: 240, sm: 270 }, minWidth: 0 }}>
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <PieChart>
                    <text x="50%" y="50%" textAnchor="middle" dominantBaseline="middle" fill="currentColor" fontSize={20} fontWeight={600}>{totalToday}</text>
                    <Pie
                      data={todayAttendance}
                      dataKey="value"
                      nameKey="name"
                      innerRadius="48%"
                      outerRadius="75%"
                      paddingAngle={2}
                      isAnimationActive={false}
                    >
                      {todayAttendance.map((item) => (
                        <Cell
                          key={item.name}
                          fill={item.color}
                        />
                      ))}
                    </Pie>

                    <Tooltip content={<AttendanceChartTooltip total={totalToday} />} />
                  </PieChart>
                </ResponsiveContainer>
              </Box>

              <Stack spacing={1}>
                {todayAttendance.map((item) => (
                  <Stack
                    key={item.name}
                    direction="row"
                    sx={{ alignItems: 'center' }}
                    spacing={1}
                  >
                    <Box
                      sx={{
                        width: 10,
                        height: 10,
                        borderRadius: '50%',
                        backgroundColor: item.color,
                      }}
                    />

                    <Typography
                      variant="body2"
                      sx={{ flexGrow: 1 }}
                    >
                      {item.name}
                    </Typography>

                    <Typography
                      variant="body2"
                      fontWeight={600}
                    >
                      {item.value} ({share(item.value, totalToday)})
                    </Typography>
                  </Stack>
                ))}
              </Stack>
            </>
          ) : (
            <ChartEmpty
              message={
                loading
                  ? 'Loading attendance...'
                  : error && !data
                    ? 'Attendance data unavailable.'
                    : 'No eligible attendance records today.'
              }
            />
          )}
        </ChartCard>

        <ChartCard
          title="Monthly Attendance Summary"
          subtitle={
            attendance
              ? `${attendance.fromDate} to ${attendance.toDate} — learner-days`
              : 'Current month attendance records'
          }
        >
          {totalMonthly > 0 ? (
            <Box sx={{ height: { xs: 280, sm: 320 }, minWidth: 0 }}>
              <ResponsiveContainer
                width="100%"
                height="100%"
              >
                <BarChart
                  data={monthlyAttendance}
                  margin={{
                    top: 28,
                    right: 10,
                    left: 0,
                    bottom: 35,
                  }}
                >
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                  />

                  <XAxis
                    dataKey="name"
                    tick={{ fontSize: 11 }}
                    interval={0}
                    angle={-25}
                    textAnchor="end"
                  />

                  <YAxis allowDecimals={false} />

                  <Tooltip content={<AttendanceChartTooltip total={totalMonthly} />} />

                  <Bar
                    dataKey="value"
                    name="Learner-days"
                    radius={[6, 6, 0, 0]}
                    isAnimationActive={false}
                  >
                    {monthlyAttendance.map((item) => (
                      <Cell
                        key={item.name}
                        fill={item.color}
                      />
                    ))}
                  <LabelList dataKey="value" position="top" fontSize={11} fill="currentColor" formatter={(value) => Number(value) > 0 ? `${value} (${share(value, totalMonthly)})` : ""} />
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </Box>
          ) : (
            <ChartEmpty
              message={
                loading
                  ? 'Loading monthly attendance...'
                  : error && !data
                    ? 'Monthly attendance unavailable.'
                    : 'No monthly attendance records available.'
              }
            />
          )}

          <Divider sx={{ my: 2 }} />

          <Stack spacing={1}>
            <Typography variant="body2">
              Approved leave days:{' '}
              <strong>
                {attendance?.approvedLeaveDays ?? '—'}
              </strong>
            </Typography>

            <Typography variant="body2">
              Half-day leave records:{' '}
              <strong>
                {attendance?.halfDayLeaveDays ?? '—'}
              </strong>
            </Typography>

            <Typography variant="body2">
              Eligible attendance days:{' '}
              <strong>
                {attendance?.eligibleAttendanceDays ?? '—'}
              </strong>
            </Typography>
          </Stack>
        </ChartCard>
      </Box>

      {/* Leave and batch summaries */}

      <Box sx={chartGrid}>
        <ChartCard
          title="Leave Applications"
          subtitle="Current month leave application status"
        >
          {totalLeave > 0 ? (
            <Box sx={{ height: { xs: 240, sm: 270 }, minWidth: 0 }}>
              <ResponsiveContainer
                width="100%"
                height="100%"
              >
                <BarChart
                  data={leaveDistribution}
                  layout="vertical"
                  margin={{
                    top: 5,
                    right: 55,
                    left: 15,
                    bottom: 5,
                  }}
                >
                  <CartesianGrid
                    strokeDasharray="3 3"
                    horizontal={false}
                  />

                  <XAxis
                    type="number"
                    allowDecimals={false}
                  />

                  <YAxis
                    type="category"
                    dataKey="name"
                    width={85}
                    tick={{ fontSize: 12 }}
                  />

                  <Tooltip content={<AttendanceChartTooltip total={totalLeave} />} />

                  <Bar
                    dataKey="value"
                    name="Applications"
                    radius={[0, 6, 6, 0]}
                    isAnimationActive={false}
                  >
                    {leaveDistribution.map((item) => (
                      <Cell
                        key={item.name}
                        fill={item.color}
                      />
                    ))}
                  <LabelList dataKey="value" position="right" fontSize={11} fill="currentColor" formatter={(value) => Number(value) > 0 ? `${value} (${share(value, totalLeave)})` : ""} />
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </Box>
          ) : (
            <ChartEmpty
              message={
                loading
                  ? 'Loading leave applications...'
                  : error && !data
                    ? 'Leave data unavailable.'
                    : 'No leave applications available.'
              }
            />
          )}
        </ChartCard>

        <ChartCard
          title="Academy Operations"
          subtitle="Account and batch status overview"
        >
          <Stack spacing={2}>
            {[
              ['Total users', data?.totalUsers],
              ['Active users', data?.activeUsers],
              ['Inactive users', data?.inactiveUsers],
              ['Active batches', data?.activeBatches],
              ['Completed batches', data?.completedBatches],
              ['Inactive batches', data?.inactiveBatches],
              ['Unassigned learners', data?.unassignedLearners],
              ['Unassigned trainers', data?.unassignedTrainers],
            ].map(([label, value]) => (
              <Box
                key={label}
                sx={{
                  display: 'grid',
                  gridTemplateColumns: 'minmax(0, 1fr) auto',
                  gap: 2,
                  alignItems: 'center',
                  fontVariantNumeric: 'tabular-nums',
                }}
              >
                <Typography
                  variant="body2"
                  color="text.secondary"
                >
                  {label}
                </Typography>

                <Typography sx={{ fontWeight: 600 }}>
                  {value ?? '—'}
                </Typography>
              </Box>
            ))}
          </Stack>
        </ChartCard>
      </Box>

      {/* Recent leave applications */}

      <Card>
        <CardContent sx={{ p: { xs: 2, sm: 3 } }}>
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            sx={{
              justifyContent: 'space-between',
              alignItems: { xs: 'stretch', sm: 'center' },
              '& > .MuiButton-root': { flexShrink: 0, minHeight: 40 },
              mb: 2,
            }}
          >
            <Box>
              <Typography variant="h6">
                Recent Leave Applications
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                Latest submitted leave requests
              </Typography>
            </Box>

            <Button
              variant="outlined"
              onClick={() => navigate('/admin/leaves')}
            >
              View all leaves
            </Button>
          </Stack>

          <TableContainer className="adaptive-list width-980">
            <Table sx={{ minWidth: 720 }}>
              <TableHead>
                <TableRow>
                  <TableCell>Learner</TableCell>
                  <TableCell>Leave Type</TableCell>
                  <TableCell>From Date</TableCell>
                  <TableCell>To Date</TableCell>
                  <TableCell>Leave Days</TableCell>
                  <TableCell>Status</TableCell>
                </TableRow>
              </TableHead>

              <TableBody>
                {recentLeaves.length === 0 ? (
                  <TableRow>
                    <TableCell
                      colSpan={6}
                      align="center"
                      sx={{ py: 5 }}
                    >
                      {loading
                        ? 'Loading leave applications...'
                        : error && !data
                          ? 'Leave applications unavailable.'
                          : 'No recent leave applications.'}
                    </TableCell>
                  </TableRow>
                ) : (
                  recentLeaves.map((application) => (
                    <TableRow
                      key={application.id}
                      hover
                    >
                      <TableCell data-label="Learner">
                        <Typography
                          variant="body2"
                          fontWeight={600}
                        >
                          {application.learner?.fullName
                            || '—'}
                        </Typography>

                        <Typography
                          variant="caption"
                          color="text.secondary"
                        >
                          {application.learner?.learnerCode}
                        </Typography>
                      </TableCell>

                      <TableCell data-label="Leave Type">
                        {application.leaveType
                          ?.replaceAll('_', ' ')}
                      </TableCell>

                      <TableCell data-label="From Date">
                        {application.fromDate}
                      </TableCell>

                      <TableCell data-label="To Date">
                        {application.toDate}
                      </TableCell>

                      <TableCell data-label="Leave Days">
                        {application.requestedLeaveDays
                          ?? '—'}
                      </TableCell>

                      <TableCell data-label="Status">
                        <Chip
                          label={application.status}
                          color={
                            leaveStatusColors[
                              application.status
                            ] || 'default'
                          }
                          size="small"
                          variant="outlined"
                        />
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </TableContainer>
        </CardContent>
      </Card>

      <Typography
        variant="caption"
        color="text.secondary"
        textAlign="right"
      >
        Last updated: {formatTimestamp(data?.generatedAt)}
      </Typography>
    </Stack>
  );
}
