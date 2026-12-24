import { Paper, Stack, Typography, Box } from '@mui/material';
import { formatDistributionPercentage } from './attendanceChartConfig';

export default function AttendanceChartTooltip({ active, payload, label, total }) {
  if (!active || !payload?.length) return null;
  return (
    <Paper elevation={4} sx={{ p: 1.5, border: 1, borderColor: 'divider', maxWidth: 'min(260px, calc(100vw - 32px))', overflowWrap: 'anywhere', color: 'text.primary', bgcolor: 'background.paper' }}>
      <Stack spacing={0.75}>
        {label != null && <Typography variant="subtitle2">{label}</Typography>}
        {payload.map((entry, index) => (
          <Stack key={`${entry.dataKey}-${index}`} direction="row" spacing={1} alignItems="center">
            <Box sx={{ width: 10, height: 10, flexShrink: 0, borderRadius: '50%', bgcolor: entry.color || entry.payload?.color || 'text.secondary' }} />
            <Typography variant="body2">
              {entry.name}: {entry.value ?? 'N/A'}
              {Number.isFinite(total) && ` (${formatDistributionPercentage(entry.value, total)})`}
            </Typography>
          </Stack>
        ))}
      </Stack>
    </Paper>
  );
}
