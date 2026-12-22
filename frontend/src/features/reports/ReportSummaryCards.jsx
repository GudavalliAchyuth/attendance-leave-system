import {
  Alert,
  Box,
  Card,
  CardContent,
  Stack,
  Typography,
} from '@mui/material';

import {
  GroupsOutlined,
  CheckCircleOutlined,
  CancelOutlined,
  AccessTimeOutlined,
  EventAvailableOutlined,
  PendingActionsOutlined,
  PercentOutlined,
  CalendarMonthOutlined,
} from '@mui/icons-material';

import {
  BarChart,
  Bar,
  Cell,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Legend,
} from 'recharts';

import KpiCard from '@/components/common/KpiCard';

function formatPercentage(value) {
  return value == null
    ? 'N/A'
    : `${Number(value).toFixed(2)}%`;
}

function buildDailyMetrics(report) {
  return [
    {
      title: 'Eligible Learners',
      value: report?.totalEligibleLearners,
      icon: GroupsOutlined,
      color: '#2563eb',
    },
    {
      title: 'Present',
      value: report?.presentCount,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Absent',
      value: report?.absentCount,
      icon: CancelOutlined,
      color: '#dc2626',
    },
    {
      title: 'Late',
      value: report?.lateCount,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'On Leave',
      value: report?.onLeaveCount,
      icon: EventAvailableOutlined,
      color: '#0284c7',
    },
    {
      title: 'Pending',
      value: report?.pendingCount,
      icon: PendingActionsOutlined,
      color: '#64748b',
    },
    {
      title: 'Half-day Leave',
      value: report?.halfDayLeaveCount,
      icon: EventAvailableOutlined,
      color: '#7c3aed',
    },
    {
      title: 'Attendance Percentage',
      value: formatPercentage(
        report?.attendancePercentage
      ),
      icon: PercentOutlined,
      color: '#2563eb',
    },
  ];
}

function buildSummaryMetrics(summary) {
  return [
    {
      title: 'Working Days',
      value: summary?.workingDays,
      icon: CalendarMonthOutlined,
      color: '#2563eb',
    },
    {
      title: 'Present Days',
      value: summary?.presentDays,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Absent Days',
      value: summary?.absentDays,
      icon: CancelOutlined,
      color: '#dc2626',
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
      color: '#0284c7',
    },
    {
      title: 'Pending Days',
      value: summary?.pendingDays,
      icon: PendingActionsOutlined,
      color: '#64748b',
    },
    {
      title: 'Eligible Attendance Days',
      value: summary?.eligibleAttendanceDays,
      icon: CalendarMonthOutlined,
      color: '#7c3aed',
    },
    {
      title: 'Attendance Percentage',
      value: formatPercentage(
        summary?.attendancePercentage
      ),
      icon: PercentOutlined,
      color: '#2563eb',
    },
  ];
}

function buildDailyChart(report) {
  return [
    {
      name: 'Present',
      value: Number(report?.presentCount ?? 0),
      color: '#16a34a',
    },
    {
      name: 'Absent',
      value: Number(report?.absentCount ?? 0),
      color: '#dc2626',
    },
    {
      name: 'Late',
      value: Number(report?.lateCount ?? 0),
      color: '#d97706',
    },
    {
      name: 'On Leave',
      value: Number(report?.onLeaveCount ?? 0),
      color: '#0284c7',
    },
    {
      name: 'Pending',
      value: Number(report?.pendingCount ?? 0),
      color: '#94a3b8',
    },
  ];
}

function buildSummaryChart(summary) {
  return [
    {
      name: 'Attended',
      value: Number(summary?.attendedDays ?? 0),
      color: '#16a34a',
    },
    {
      name: 'Absent',
      value: Number(
        summary?.absentEquivalentDays ?? 0
      ),
      color: '#dc2626',
    },
    {
      name: 'Approved Leave',
      value: Number(
        summary?.approvedLeaveDays ?? 0
      ),
      color: '#0284c7',
    },
    {
      name: 'Pending',
      value: Number(
        summary?.pendingEquivalentDays ?? 0
      ),
      color: '#94a3b8',
    },
  ];
}

export default function ReportSummaryCards({
  reportType,
  report,
  loading = false,
}) {
  const isDaily = reportType === 'DAILY';
  const isAggregate =
  reportType === 'BATCH' ||
  reportType === 'MONTHLY';

  const summary =
    reportType === 'INDIVIDUAL'
      ? report?.attendanceSummary
      : report?.summary;

  const metrics = isDaily
  ? buildDailyMetrics(report)
  : buildSummaryMetrics(summary);

if (isAggregate) {
  const attendanceMetric = metrics.find(
    (metric) =>
      metric.title === 'Attendance Percentage'
  );

  if (attendanceMetric) {
    attendanceMetric.title =
      'Weighted Attendance';
  }

  metrics.push({
    title: 'Average Learner Attendance',
    value: formatPercentage(
      report?.averageLearnerAttendance
    ),
    icon: PercentOutlined,
    color: '#7c3aed',
  });
}

  const chartData = isDaily
    ? buildDailyChart(report)
    : buildSummaryChart(summary);

  const pieData = chartData.filter(
    (item) => item.value > 0
  );

  const calculationComplete = isDaily
    ? report?.calculationComplete
    : summary?.calculationComplete;

  const hasData = pieData.length > 0;

  if (!report && !loading) {
    return null;
  }

  return (
    <Stack spacing={3}>
      <Typography variant="h6" fontWeight={700}>
        Report Summary
      </Typography>

      {calculationComplete === false && (
        <Alert severity="warning">
          This attendance percentage is provisional
          because some attendance records remain
          pending.
        </Alert>
      )}

      {!isDaily &&
        reportType !== 'INDIVIDUAL' && (
          <Alert severity="info">
            Day totals represent combined learner-days.
            Weighted attendance uses total attended days
            divided by total eligible days.
            Average learner attendance gives equal weight
            to each learner with countable attendance.
          </Alert>
        )}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'minmax(0, 1fr)',
            sm: 'repeat(2, minmax(0, 1fr))',
            md: 'repeat(4, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        {metrics.map((metric) => (
          <KpiCard
            key={metric.title}
            {...metric}
            loading={loading && !report}
          />
        ))}
      </Box>

      {report && !isDaily && summary && (
        <Card>
          <CardContent>
            <Stack spacing={1}>
              <Typography variant="h6">
                Additional Attendance Details
              </Typography>

              <Typography variant="body2">
                Full-day Leave:
                {' '}{summary.fullDayLeaveDays ?? 0}
              </Typography>

              <Typography variant="body2">
                Half-day Leave:
                {' '}{summary.halfDayLeaveDays ?? 0}
              </Typography>

              <Typography variant="body2">
                Holidays:
                {' '}{summary.holidayDays ?? 0}
              </Typography>

              <Typography variant="body2">
                Non-working Days:
                {' '}{summary.nonWorkingDays ?? 0}
              </Typography>

              <Typography variant="body2">
                Attended Equivalent Days:
                {' '}{summary.attendedDays ?? 0}
              </Typography>
            </Stack>
          </CardContent>
        </Card>
      )}

      {report && (
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: {
              xs: 'minmax(0, 1fr)',
              lg: 'repeat(2, minmax(0, 1fr))',
            },
            gap: 2,
          }}
        >
          <Card sx={{ minWidth: 0 }}>
            <CardContent>
              <Typography
                variant="h6"
                sx={{ mb: 2 }}
              >
                Attendance Breakdown
              </Typography>

              {hasData ? (
                <Box
                  sx={{
                    width: '100%',
                    overflowX: 'auto',
                  }}
                >
                  <Box
                    sx={{
                      height: { xs: 280, sm: 320 },
                      minWidth: 420,
                    }}
                  >
                    <ResponsiveContainer
                      width="100%"
                      height="100%"
                    >
                      <BarChart
                        maxBarSize={68}
                        data={chartData}
                        margin={{
                          top: 10,
                          right: 10,
                          bottom: 30,
                          left: 0,
                        }}
                      >
                        <CartesianGrid
                          strokeDasharray="3 3"
                        />

                        <XAxis
                          dataKey="name"
                          interval={0}
                          angle={-15}
                          textAnchor="end"
                          height={60}
                          tick={{ fontSize: 11 }}
                        />

                        <YAxis
                          allowDecimals={!isDaily}
                        />

                        <Tooltip />

                        <Bar
                          isAnimationActive={false}
                          dataKey="value"
                          name={
                            isDaily
                              ? 'Learners'
                              : 'Equivalent Days'
                          }
                          radius={[4, 4, 0, 0]}
                        >
                          {chartData.map((item) => (
                            <Cell
                              key={item.name}
                              fill={item.color}
                            />
                          ))}
                        </Bar>
                      </BarChart>
                    </ResponsiveContainer>
                  </Box>
                </Box>
              ) : (
                <Alert severity="info">
                  No attendance data is available
                  for the selected period.
                </Alert>
              )}
            </CardContent>
          </Card>

          <Card sx={{ minWidth: 0 }}>
            <CardContent>
              <Typography
                variant="h6"
                sx={{ mb: 2 }}
              >
                Attendance Distribution
              </Typography>

              {hasData ? (
                <Box sx={{ height: { xs: 280, sm: 320 } }}>
                  <ResponsiveContainer
                    width="100%"
                    height="100%"
                  >
                    <PieChart>
                      <Pie
                        isAnimationActive={false}
                        data={pieData}
                        dataKey="value"
                        nameKey="name"
                        innerRadius="50%"
                        outerRadius="80%"
                        paddingAngle={pieData.length > 1 ? 2 : 0}
                      >
                        {pieData.map((item) => (
                          <Cell
                            key={item.name}
                            fill={item.color}
                          />
                        ))}
                      </Pie>

                      <Tooltip />
                      <Legend />
                    </PieChart>
                  </ResponsiveContainer>
                </Box>
              ) : (
                <Alert severity="info">
                  No attendance distribution
                  is available.
                </Alert>
              )}
            </CardContent>
          </Card>
        </Box>
      )}

      {isDaily &&
        Number(report?.halfDayLeaveCount) > 0 && (
          <Alert severity="info">
            Half-day leave is reported separately
            because it may overlap with a learner's
            attendance status.
          </Alert>
        )}
    </Stack>
  );
}
