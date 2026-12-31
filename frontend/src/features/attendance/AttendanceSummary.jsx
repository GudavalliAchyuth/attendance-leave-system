import {
  Alert,
  Box,
  Card,
  CardContent,
  LinearProgress,
  Stack,
  Typography,
} from '@mui/material';

export default function AttendanceSummary({
  summary,
  loading = false,
}) {
  if (loading) {
    return <LinearProgress />;
  }

  if (!summary) return null;

  const percentage =
    summary.attendancePercentage == null
      ? null
      : Number(summary.attendancePercentage);

  const metrics = [
    ['Working Days', summary.workingDays, '#2563eb'],
    ['Present Days', summary.presentDays, '#16a34a'],
    ['Absent Days', summary.absentDays, '#dc2626'],
    ['Late Days', summary.lateDays, '#d97706'],
    ['Pending Days', summary.pendingDays, '#64748b'],
    ['Approved Leave', summary.approvedLeaveDays, '#0284c7'],
    ['Full-day Leave', summary.fullDayLeaveDays, '#0284c7'],
    ['Half-day Leave', summary.halfDayLeaveDays, '#0284c7'],
    ['Holidays', summary.holidayDays, '#64748b'],
    ['Non-working Days', summary.nonWorkingDays, '#64748b'],
    ['Eligible Days', summary.eligibleAttendanceDays, '#2563eb'],
    ['Attended Days', summary.attendedDays, '#16a34a'],
  ];

  return (
    <Stack spacing={2}>
      <Card>
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6">
              Attendance Summary
            </Typography>

            <Typography
              variant="body2"
              color="text.secondary"
            >
              {summary.fromDate} to {summary.toDate}
            </Typography>

            <Typography
              variant="h3"
              color="primary.main"
              fontWeight={700}
            >
              {percentage == null
                ? 'Not Available'
                : `${percentage.toFixed(2)}%`}
            </Typography>

            {percentage != null && (
              <LinearProgress
                variant="determinate"
                value={Math.min(
                  100,
                  Math.max(0, percentage)
                )}
                sx={{
                  height: 10,
                  borderRadius: 5,
                }}
              />
            )}

            <Typography
              variant="body2"
              color="text.secondary"
            >
              {percentage != null && (
                <strong>
                  {summary.attendedDays} attended ÷ {summary.eligibleAttendanceDays} countable days
                  {' × 100 = '}{percentage.toFixed(2)}%.{' '}
                </strong>
              )}
              Calculated using the academy's current attendance policy. Late credit, absence eligibility and
              approved leave treatment are configurable. Holidays and non-working days are excluded.
              The unapproved portion of a half-day leave still requires an attendance mark.
            </Typography>

            {!summary.calculationComplete && (
              <Alert severity="warning">
                Provisional result. Pending attendance and leave decisions are excluded until resolved.
                {summary.pendingEquivalentDays != null && ' Pending days: ' + summary.pendingEquivalentDays + '.'}
              </Alert>
            )}

            {percentage == null && (
              <Alert severity="info">
                No countable attendance is available
                for this period.
              </Alert>
            )}
          </Stack>
        </CardContent>
      </Card>

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'repeat(2, minmax(0, 1fr))',
            sm: 'repeat(3, minmax(0, 1fr))',
            lg: 'repeat(4, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        {metrics.map(([label, value, color]) => (
          <Card key={label}>
            <CardContent>
              <Typography
                variant="body2"
                color="text.secondary"
              >
                {label}
              </Typography>

              <Typography
                variant="h5"
                fontWeight={700}
                sx={{ color, mt: 1 }}
              >
                {value ?? '—'}
              </Typography>
            </CardContent>
          </Card>
        ))}
      </Box>
    </Stack>
  );
}
