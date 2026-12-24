import { Box, Stack, Typography } from '@mui/material';

function isPercentage(value) {
  return Number.isFinite(value) && value >= 0 && value <= 100;
}

export default function AttendanceComparisonChart({
  rows = [],
  threshold,
  title = 'Attendance comparison',
}) {
  const hasTarget = isPercentage(threshold);

  return (
    <Stack spacing={2} sx={{ minWidth: 0 }}>
      <Typography variant="h6" component="h2">
        {title}
      </Typography>

      {hasTarget && (
        <Typography variant="caption" color="text.secondary">
          Dashed marker: required attendance {threshold}%
        </Typography>
      )}

      {rows.length === 0 && (
        <Typography color="text.secondary">
          No attendance data available.
        </Typography>
      )}

      <Stack spacing={2.5}>
        {rows.map((row) => {
          const valid = isPercentage(row.percentage);

          const color = !hasTarget
            ? 'primary.main'
            : row.percentage >= threshold
              ? 'success.main'
              : 'error.main';

          return (
            <Stack key={row.id} spacing={0.75}>
              <Box
                sx={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'baseline',
                  gap: 2,
                  minWidth: 0,
                }}
              >
                <Typography
                  variant="body2"
                  fontWeight={500}
                  sx={{ overflowWrap: 'anywhere' }}
                >
                  {row.label}
                </Typography>

                <Typography
                  variant="body2"
                  fontWeight={700}
                  color={valid ? color : 'text.secondary'}
                  sx={{ flexShrink: 0 }}
                >
                  {valid
                    ? `${row.percentage.toFixed(2)}%`
                    : 'N/A'}
                </Typography>
              </Box>

              <Box
                role="img"
                aria-label={`${row.label}: ${
                  valid ? `${row.percentage}%` : 'No data'
                }`}
                sx={{
                  position: 'relative',
                  height: 10,
                  bgcolor: 'action.disabledBackground',
                  borderRadius: 2,
                }}
              >
                {valid && (
                  <Box
                    sx={{
                      width: `${row.percentage}%`,
                      height: '100%',
                      bgcolor: color,
                      borderRadius: 2,
                    }}
                  />
                )}

                {hasTarget && (
                  <Box
                    sx={{
                      position: 'absolute',
                      left: `${threshold}%`,
                      top: -3,
                      bottom: -3,
                      borderLeft: '2px dashed',
                      borderColor: 'text.primary',
                    }}
                  />
                )}
              </Box>

              {row.provisional && (
                <Typography
                  variant="caption"
                  color="warning.main"
                >
                  Provisional — pending attendance
                </Typography>
              )}
            </Stack>
          );
        })}
      </Stack>
    </Stack>
  );
}