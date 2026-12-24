import { Alert, Card, CardContent, Stack, Typography } from '@mui/material';
import AttendanceComparisonChart from '@/components/charts/AttendanceComparisonChart';

export default function ReportLearnerComparison({ data, threshold }) {
  const records = Array.isArray(data) ? data : data?.content ?? [];
  const total = Array.isArray(data) ? data.length : data?.totalElements;
  if (!records.length) return null;
  const complete = Number.isInteger(total) && total === records.length;
  if (!complete || records.length > 20) return (
    <Alert severity="info">Learner comparison is available when the complete filtered report contains at most 20 rows. Use the detailed table for larger reports.</Alert>
  );
  const rows = records.map((record, index) => ({
    id: `${record.learner?.id}-${record.batch?.id}-${index}`,
    label: [record.learner?.fullName, record.learner?.learnerCode, record.batch?.batchCode].filter(Boolean).join(' · ') || 'Learner',
    percentage: record.attendancePercentage == null ? null : Number(record.attendancePercentage),
    provisional: record.calculationComplete === false,
  }));
  return (
    <Card sx={{ minWidth: 0 }}><CardContent><Stack spacing={2}>
      <Typography variant="body2" color="text.secondary">Complete filtered report · one row per learner and batch where applicable.</Typography>
      <AttendanceComparisonChart rows={rows} threshold={threshold} title="Learner attendance comparison" />
    </Stack></CardContent></Card>
  );
}
