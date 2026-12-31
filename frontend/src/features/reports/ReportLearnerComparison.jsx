import { useState } from 'react';
import { Alert, Button, Card, CardContent, MenuItem, Stack, TextField, Typography } from '@mui/material';
import AttendanceComparisonChart from '@/components/charts/AttendanceComparisonChart';

export default function ReportLearnerComparison({ data, threshold }) {
  const [sort, setSort] = useState('low');
  const [filter, setFilter] = useState('all');
  const [limit, setLimit] = useState(5);
  const records = Array.isArray(data) ? data : data?.content ?? [];
  const total = Array.isArray(data) ? data.length : data?.totalElements;
  if (!records.length) return null;
  const complete = Number.isInteger(total) && total === records.length;
  const target = threshold == null ? null : Number(threshold);
  const hasTarget = target !== null && Number.isFinite(target) && target >= 0 && target <= 100;
  const rows = records.map((record, index) => {
    const value = record.attendancePercentage == null ? null : Number(record.attendancePercentage);
    return {
      id: `${record.learner?.id}-${record.batch?.id}-${index}`,
      label: [record.learner?.fullName, record.learner?.learnerCode, record.batch?.batchCode].filter(Boolean).join(' · ') || 'Learner',
      percentage: value !== null && Number.isFinite(value) && value >= 0 && value <= 100 ? value : null,
      provisional: record.calculationComplete === false,
    };
  }).filter(row => {
    if (filter === 'below' && hasTarget) return row.percentage !== null && row.percentage < target;
    if (filter === 'met' && hasTarget) return row.percentage !== null && row.percentage >= target;
    if (filter === 'provisional') return row.provisional;
    if (filter === 'unavailable') return row.percentage === null;
    return true;
  }).sort((a, b) => {
    if (sort === 'name') return a.label.localeCompare(b.label);
    if (a.percentage === null) return b.percentage === null ? a.label.localeCompare(b.label) : 1;
    if (b.percentage === null) return -1;
    return (sort === 'high' ? b.percentage - a.percentage : a.percentage - b.percentage) || a.label.localeCompare(b.label);
  });
  return (
    <Card sx={{ minWidth: 0 }}><CardContent><Stack spacing={2}>
      {complete ? (
        <Typography variant="body2" color="text.secondary">Complete filtered report · one row per learner and batch where applicable.</Typography>
      ) : (
        <Alert severity="info">Comparison, sorting and filters cover only the current table page. Change pages in the table to compare other learners.</Alert>
      )}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
        <TextField select size="small" label="Filter" value={!hasTarget && ['below', 'met'].includes(filter) ? 'all' : filter} onChange={event => { setFilter(event.target.value); setLimit(5); }} sx={{ minWidth: 180 }}>
          <MenuItem value="all">All learners</MenuItem>
          <MenuItem value="below" disabled={!hasTarget}>Below target</MenuItem>
          <MenuItem value="met" disabled={!hasTarget}>Target met</MenuItem>
          <MenuItem value="provisional">Provisional</MenuItem>
          <MenuItem value="unavailable">Unavailable</MenuItem>
        </TextField>
        <TextField select size="small" label="Sort by" value={sort} onChange={event => { setSort(event.target.value); setLimit(5); }} sx={{ minWidth: 180 }}>
          <MenuItem value="low">Lowest attendance</MenuItem>
          <MenuItem value="high">Highest attendance</MenuItem>
          <MenuItem value="name">Learner name</MenuItem>
        </TextField>
      </Stack>
      {rows.length ? <AttendanceComparisonChart rows={rows.slice(0, limit)} threshold={threshold} title={complete ? 'Learner attendance comparison' : 'Learner comparison (current page)'} /> : <Alert severity="info">No rows match this filter.</Alert>}
      <Typography variant="caption" color="text.secondary">Showing {Math.min(limit, rows.length)} of {rows.length} matching rows ({records.length} {complete ? 'report' : 'current page'} rows).</Typography>
      <Stack direction="row" spacing={1}>
        {limit < rows.length && <Button onClick={() => setLimit(value => value + 5)}>Show more</Button>}
        {limit > 5 && <Button onClick={() => setLimit(5)}>Show less</Button>}
      </Stack>
    </Stack></CardContent></Card>
  );
}
