import { Box, CircularProgress, Stack, Typography } from '@mui/material';

export default function AttendanceProgressRing({ percentage, threshold, provisional = false }) {
  const valid = Number.isFinite(percentage) && percentage >= 0 && percentage <= 100;
  const targetValid = Number.isFinite(threshold) && threshold >= 0 && threshold <= 100;
  const color = !targetValid ? 'primary' : percentage >= threshold ? 'success' : 'error';
  return (
    <Stack alignItems="center" spacing={1}>
      <Box sx={{ position: 'relative', display: 'inline-flex' }}>
        <CircularProgress variant="determinate" value={100} size={132} thickness={5} sx={{ color: 'action.disabledBackground' }} aria-hidden="true" />
        {valid && <CircularProgress variant="determinate" value={percentage} size={132} thickness={5} color={color} sx={{ position: 'absolute', inset: 0 }} aria-label="Attendance percentage" />}
        <Box sx={{ position: 'absolute', inset: 0, display: 'grid', placeItems: 'center' }}>
          <Typography variant="h5" fontWeight={700}>{valid ? `${percentage.toFixed(2)}%` : 'N/A'}</Typography>
        </Box>
      </Box>
      <Typography variant="body2">Attendance percentage</Typography>
      <Typography variant="body2" color="text.secondary">Target: {targetValid ? `${threshold}%` : 'N/A'}</Typography>
      {valid && targetValid && <Typography variant="caption" color={color + '.main'}>{percentage >= threshold ? 'Target met' : 'Below target'}</Typography>}
      {provisional && <Typography variant="caption" color="warning.main">Provisional: attendance records are incomplete.</Typography>}
    </Stack>
  );
}
