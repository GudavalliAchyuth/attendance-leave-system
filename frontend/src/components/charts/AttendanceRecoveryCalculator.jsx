import { Alert, Card, CardContent, Stack, Typography } from '@mui/material';

export default function AttendanceRecoveryCalculator({ summary, threshold }) {
  const eligible = summary?.eligibleAttendanceDays;
  const attended = summary?.attendedDays;
  const valid = [eligible, attended, threshold].every(Number.isFinite)
    && eligible > 0 && attended >= 0 && attended <= eligible
    && threshold > 0 && threshold < 100;
  const days = valid ? Math.max(0, Math.ceil((threshold * eligible - 100 * attended) / (100 - threshold) - 1e-9)) : null;
  return (
    <Card><CardContent><Stack spacing={1}>
      <Typography variant="h6">Attendance recovery estimate</Typography>
      <Typography variant="body2" color="text.secondary">Based on the current month and the configured attendance target.</Typography>
      {days === null ? <Typography>Not enough eligible attendance data.</Typography> : (
        <>
          <Typography variant="h4">{days} {days === 1 ? 'day' : 'days'}</Typography>
          <Typography variant="body2">{days === 0 ? 'Target already met.' : `Additional fully attended eligible days needed to reach ${threshold}%.`}</Typography>
          <Typography variant="caption" color="text.secondary">Assumes no further absences, leave or changes to existing records. This is a mathematical estimate, not a guarantee that enough working days remain this month.</Typography>
        </>
      )}
      {summary?.calculationComplete === false && <Alert severity="warning">Provisional estimate: pending attendance may change the result.</Alert>}
    </Stack></CardContent></Card>
  );
}
