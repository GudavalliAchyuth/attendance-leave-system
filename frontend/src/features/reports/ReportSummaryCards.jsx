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
  LabelList,
  PieChart,
  Pie,
} from 'recharts';

import KpiCard from '@/components/common/KpiCard';
import AttendanceRecordingCompletion from '@/components/charts/AttendanceRecordingCompletion';
import AttendanceChartTooltip from '@/components/charts/AttendanceChartTooltip';
import { ATTENDANCE_CHART_COLORS, formatDistributionPercentage } from '@/components/charts/attendanceChartConfig';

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
      color: ATTENDANCE_CHART_COLORS.present,
    },
    {
      title: 'Absent',
      value: report?.absentCount,
      icon: CancelOutlined,
      color: ATTENDANCE_CHART_COLORS.absent,
    },
    {
      title: 'Late',
      value: report?.lateCount,
      icon: AccessTimeOutlined,
      color: ATTENDANCE_CHART_COLORS.late,
    },
    {
      title: 'On Leave',
      value: report?.onLeaveCount,
      icon: EventAvailableOutlined,
      color: ATTENDANCE_CHART_COLORS.leave,
    },
    {
      title: 'Pending',
      value: report?.pendingCount,
      icon: PendingActionsOutlined,
      color: ATTENDANCE_CHART_COLORS.pending,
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
      color: ATTENDANCE_CHART_COLORS.present,
    },
    {
      title: 'Absent Days',
      value: summary?.absentDays,
      icon: CancelOutlined,
      color: ATTENDANCE_CHART_COLORS.absent,
    },
    {
      title: 'Late Days',
      value: summary?.lateDays,
      icon: AccessTimeOutlined,
      color: ATTENDANCE_CHART_COLORS.late,
    },
    {
      title: 'Approved Leave Days',
      value: summary?.approvedLeaveDays,
      icon: EventAvailableOutlined,
      color: ATTENDANCE_CHART_COLORS.leave,
    },
    {
      title: 'Pending Days',
      value: summary?.pendingDays,
      icon: PendingActionsOutlined,
      color: ATTENDANCE_CHART_COLORS.pending,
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
      color: ATTENDANCE_CHART_COLORS.present,
    },
    {
      name: 'Absent',
      value: Number(report?.absentCount ?? 0),
      color: ATTENDANCE_CHART_COLORS.absent,
    },
    {
      name: 'Late',
      value: Number(report?.lateCount ?? 0),
      color: ATTENDANCE_CHART_COLORS.late,
    },
    {
      name: 'On Leave',
      value: Number(report?.onLeaveCount ?? 0),
      color: ATTENDANCE_CHART_COLORS.leave,
    },
    {
      name: 'Pending',
      value: Number(report?.pendingCount ?? 0),
      color: ATTENDANCE_CHART_COLORS.pending,
    },
  ];
}

function buildSummaryChart(summary) {
  return [
    {
      name: 'Attended',
      value: Number(summary?.attendedDays ?? 0),
      color: ATTENDANCE_CHART_COLORS.present,
    },
    {
      name: 'Absent',
      value: Number(
        summary?.absentEquivalentDays ?? 0
      ),
      color: ATTENDANCE_CHART_COLORS.absent,
    },
    {
      name: 'Approved Leave',
      value: Number(
        summary?.approvedLeaveDays ?? 0
      ),
      color: ATTENDANCE_CHART_COLORS.leave,
    },
    {
      name: 'Pending',
      value: Number(
        summary?.pendingEquivalentDays ?? 0
      ),
      color: ATTENDANCE_CHART_COLORS.pending,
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
    attendanceMetric.title = 'Weighted Attendance';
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

  const chartTotal = pieData.reduce((total, item) => total + item.value, 0);
  const share = (value) => formatDistributionPercentage(value, chartTotal);

  const calculationComplete = isDaily
    ? report?.calculationComplete
    : summary?.calculationComplete;

  const hasData = pieData.length > 0;

  if (!report && !loading) {
    return null;
  }

  return (
    <Stack
  spacing={{ xs: 2, sm: 2.5, lg: 3 }}
  sx={{ minWidth: 0, width: '100%' }}
>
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
            md: isAggregate
              ? 'repeat(3, minmax(0, 1fr))'
              : 'repeat(2, minmax(0, 1fr))',
            lg: isAggregate
              ? 'repeat(3, minmax(0, 1fr))'
              : 'repeat(4, minmax(0, 1fr))',
          },
          gap: { xs: 1.5, sm: 2 },
          alignItems: 'stretch',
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

      {report && (isDaily || summary) && (
        <Card sx={{ minWidth: 0 }}>
          <CardContent>
            <AttendanceRecordingCompletion
              total={isDaily ? chartTotal : summary.workingDays}
              pending={isDaily ? report.pendingCount : summary.pendingDays}
            />
          </CardContent>
        </Card>
      )}

      {report && !isDaily && summary && (
  <Card sx={{ minWidth: 0 }}>
    <CardContent>
      <Typography
        variant="h6"
        fontWeight={600}
        sx={{ mb: 2 }}
      >
        Additional Attendance Details
      </Typography>

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'minmax(0, 1fr)',
            sm: 'repeat(2, minmax(0, 1fr))',
            lg: 'repeat(3, minmax(0, 1fr))',
          },
          gap: 1.5,
        }}
      >
        {[
          {
            label: 'Full-day Leave',
            value: summary.fullDayLeaveDays,
          },
          {
            label: 'Half-day Leave',
            value: summary.halfDayLeaveDays,
          },
          {
            label: 'Holidays',
            value: summary.holidayDays,
          },
          {
            label: 'Non-working Days',
            value: summary.nonWorkingDays,
          },
          {
            label: 'Attended Equivalent Days',
            value: summary.attendedDays,
          },
        ].map((item) => (
          <Box
            key={item.label}
            sx={{
              p: 1.5,
              border: '1px solid',
              borderColor: 'divider',
              borderRadius: 2,
              minWidth: 0,
            }}
          >
            <Typography
              variant="body2"
              color="text.secondary"
            >
              {item.label}
            </Typography>

            <Typography
              variant="h6"
              fontWeight={600}
              sx={{ mt: 0.5 }}
            >
              {item.value ?? 0}
            </Typography>
          </Box>
        ))}
      </Box>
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
                    minWidth: 0,
                  }}
                >
                  <Box
                    sx={{
                      height: { xs: 260, sm: 300, lg: 320 },
                      width: '100%',
                      minWidth: 0,
                    }}
                  >
                    <ResponsiveContainer
                      width="100%"
                      height="100%"
                      minWidth={0}
                      minHeight={1}
                    >
                      <BarChart
                        maxBarSize={68}
                        data={chartData}
                        margin={{
                          top: 28,
                          right: 10,
                          bottom: 5,
                          left: 0,
                        }}
                      >
                        <CartesianGrid
                          strokeDasharray="3 3"
                        />

                        <XAxis
                            dataKey="name"
                            interval={0}
                            angle={-25}
                            textAnchor="end"
                            height={70}
                            tick={{ fontSize: 10 }}
                          />

                        <YAxis
                          allowDecimals={!isDaily}
                          width={32}
                        />

                        <Tooltip content={<AttendanceChartTooltip total={chartTotal} />} />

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
                          <LabelList dataKey="value" position="top" fontSize={11} fill="currentColor" formatter={(value) => Number(value) > 0 ? value : ""} />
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
                <>
                <Box
  sx={{
    height: { xs: 260, sm: 300, lg: 320 },
    width: '100%',
    minWidth: 0,
  }}
>
                  <ResponsiveContainer
                    width="100%"
                    height="100%"
                      minWidth={0}
                      minHeight={1}
                  >
                    <PieChart>
                      <text x="50%" y="50%" textAnchor="middle" dominantBaseline="middle" fill="currentColor" fontSize={20} fontWeight={600}>{Number(chartTotal.toFixed(2))}</text>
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

                      <Tooltip content={<AttendanceChartTooltip total={chartTotal} />} />
                    </PieChart>
                  </ResponsiveContainer>
                </Box>
                <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1.5, justifyContent: 'center', mt: 1 }}>
                  {pieData.map((item) => (
                    <Stack key={item.name} direction="row" spacing={0.75} alignItems="center">
                      <Box sx={{ width: 10, height: 10, borderRadius: '50%', bgcolor: item.color, flexShrink: 0 }} />
                      <Typography variant="caption">{item.name}: {item.value} ({share(item.value)})</Typography>
                    </Stack>
                  ))}
                </Box>
                </>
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
