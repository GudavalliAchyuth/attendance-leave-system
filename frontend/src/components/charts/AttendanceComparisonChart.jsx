import { Box, Stack, Typography } from '@mui/material';

function isPercentage(value) {
  return Number.isFinite(value) && value >= 0 && value <= 100;
}

export default function AttendanceComparisonChart({ rows = [], threshold, title = 'Attendance comparison' }) {
  const hasTarget = isPercentage(threshold);
  return (
    <Stack spacing={2}>
      <Typography variant="h6" component="h2">{title}</Typography>
      {hasTarget && <Typography variant="caption" color="text.secondary">Dashed line: target {threshold}%</Typography>}
      {rows.length === 0 && <Typography color="text.secondary">No data available</Typography>}
      <Stack spacing={2} sx={{ maxHeight: 420, overflowY: 'auto', pr: 1 }}>
        {rows.map((row) => {
          const valid = isPercentage(row.percentage);
          const color = !hasTarget ? 'primary.main' : row.percentage >= threshold ? 'success.main' : 'error.main';
          return (
            <Stack key={row.id} spacing={0.5}>
              <Stack direction="row" justifyContent="space-between" spacing={1}>
                <Typography variant="body2" sx={{ overflowWrap: 'anywhere' }}>{row.label}</Typography>
                <Typography variant="body2" fontWeight={600} sx={{ flexShrink: 0 }}>{valid ? `${row.percentage.toFixed(2)}%` : 'N/A'}</Typography>
              </Stack>
              <Box sx={{ position: 'relative', height: 12, bgcolor: 'action.disabledBackground', borderRadius: 1 }}>
                {valid && <Box sx={{ width: `${row.percentage}%`, height: '100%', bgcolor: color, borderRadius: 1 }} />}
                {hasTarget && <Box sx={{ position: 'absolute', left: `${threshold}%`, top: -2, bottom: -2, borderLeft: '2px dashed', borderColor: 'text.primary' }} />}
              </Box>
              {row.provisional && <Typography variant="caption" color="warning.main">Provisional</Typography>}
            </Stack>
          );
        })}
      </Stack>
    </Stack>
  );
}
