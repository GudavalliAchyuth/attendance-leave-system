import AttendanceRecoveryCalculator from './AttendanceRecoveryCalculator';
import { Alert, Box, Card, CardContent, LinearProgress, Stack, Typography } from '@mui/material';
import { CartesianGrid, Line, LineChart, ReferenceLine, Tooltip, XAxis, YAxis } from 'recharts';
import ResponsiveChartCard from './ResponsiveChartCard';
import AttendanceProgressRing from './AttendanceProgressRing';
import AttendanceRecordingCompletion from './AttendanceRecordingCompletion';
import AttendanceComparisonChart from './AttendanceComparisonChart';
import useAttendanceTrend from '@/services/useAttendanceTrend';

export default function AttendanceTrendPanel({ revision, comparisonRows, showRecovery = false }) {
  const { data, loading, error } = useAttendanceTrend(revision);
  if (loading) return <LinearProgress aria-label="Loading attendance analytics" />;
  if (error) return <Alert severity="warning">Historical analytics unavailable: {error}</Alert>;
  const points = data?.points ?? [];
  const target = data?.warningTarget;
  const latest = points.at(-1)?.summary;
  const rows = points.map(({ month, summary }) => ({
    month: String(month), percentage: summary?.attendancePercentage ?? null,
    provisional: summary?.calculationComplete === false,
  }));
  return (
    <Stack spacing={2} sx={{ minWidth: 0 }}>
      <Typography variant="h6">Monthly attendance analytics</Typography>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, minmax(0, 1fr))' }, gap: 2 }}>
        <Card><CardContent><AttendanceProgressRing percentage={latest?.attendancePercentage} threshold={target} provisional={latest?.calculationComplete === false} /></CardContent></Card>
        <Card><CardContent><AttendanceRecordingCompletion total={latest?.workingDays} pending={latest?.pendingDays} /></CardContent></Card>
      </Box>
      <ResponsiveChartCard title="Attendance trend" description="Weighted attendance by month. Pending days are excluded; incomplete months are provisional." hasData={rows.some(row => Number.isFinite(row.percentage))}>
        <LineChart data={rows} margin={{ top: 12, right: 16, bottom: 8, left: 0 }}>
          <CartesianGrid stroke="var(--mui-palette-divider)" strokeDasharray="3 3" />
          <XAxis dataKey="month" tick={{ fill: 'var(--mui-palette-text-secondary)', fontSize: 12 }} />
          <YAxis domain={[0, 100]} tickFormatter={value => `${value}%`} tick={{ fill: 'var(--mui-palette-text-secondary)', fontSize: 12 }} width={48} />
          <Tooltip content={({ active, payload }) => {
            const row = payload?.[0]?.payload;
            return active && row ? <Card><CardContent><Typography>{row.month}: {row.percentage?.toFixed(2) ?? 'N/A'}%</Typography>{row.provisional && <Typography color="warning.main" variant="caption">Provisional</Typography>}</CardContent></Card> : null;
          }} />
          {Number.isFinite(target) && <ReferenceLine y={target} stroke="var(--mui-palette-warning-main)" strokeDasharray="5 4" />}
          <Line type="linear" dataKey="percentage" stroke="var(--mui-palette-primary-main)" strokeWidth={3} connectNulls={false} isAnimationActive={false} />
        </LineChart>
      </ResponsiveChartCard>
      {showRecovery && <AttendanceRecoveryCalculator summary={latest} threshold={target} />}
      {comparisonRows && (
        <Card><CardContent>
          <AttendanceComparisonChart rows={comparisonRows} threshold={target} title="Assigned batch attendance today" />
          <Typography variant="caption" color="text.secondary">Current dashboard date; not a historical batch comparison.</Typography>
        </CardContent></Card>
      )}
      {rows.some(row => row.provisional) && <Alert severity="info">One or more months have unresolved attendance records.</Alert>}
    </Stack>
  );
}
