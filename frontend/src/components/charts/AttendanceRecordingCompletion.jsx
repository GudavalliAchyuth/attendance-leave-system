import { LinearProgress, Stack, Typography } from '@mui/material';

export default function AttendanceRecordingCompletion({ total, pending }) {
  const valid = Number.isFinite(total) && Number.isFinite(pending) && total > 0 && pending >= 0 && pending <= total;
  const completed = valid ? total - pending : null;
  const percentage = valid ? completed / total * 100 : null;
  return (
    <Stack spacing={1}>
      <Typography variant="subtitle1" fontWeight={600}>Attendance Recording Completion</Typography>
      <Typography variant="h5">{valid ? `${percentage.toFixed(2)}%` : 'N/A'}</Typography>
      {valid && <>
        <LinearProgress variant="determinate" value={percentage} color="primary" aria-label="Attendance Recording Completion" sx={{ height: 10 }} />
        <Typography variant="body2">Resolved: {completed} of {total} | Pending: {pending}</Typography>
        <Typography variant="caption" color="text.secondary">Resolved working learner-days include approved leave. This is not the attendance percentage.</Typography>
        {pending > 0 && <Typography variant="caption" color="warning.main">Attendance calculation is provisional.</Typography>}
      </>}
      {!valid && <Typography variant="body2" color="text.secondary">No valid working-day totals available.</Typography>}
    </Stack>
  );
}
