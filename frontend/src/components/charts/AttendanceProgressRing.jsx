import { Box, Stack, Typography, useTheme } from '@mui/material';

function isPercentage(value) {
  return Number.isFinite(value) && value >= 0 && value <= 100;
}

export default function AttendanceProgressRing({
  percentage,
  threshold,
  provisional = false,
}) {
  const theme = useTheme();
  const valid = isPercentage(percentage);
  const targetValid = isPercentage(threshold);

  const difference =
    valid && targetValid ? percentage - threshold : null;

  const color =
    difference === null
      ? 'primary.main'
      : difference >= 0
        ? 'success.main'
        : 'error.main';

  const radius = 49;
  const circumference = 2 * Math.PI * radius;

  return (
    <Stack
      direction={{ xs: 'column', sm: 'row' }}
      alignItems="center"
      spacing={3}
      sx={{ width: '100%', minWidth: 0 }}
    >
      <Box
        sx={{
          width: 144,
          height: 144,
          flexShrink: 0,
          color,
        }}
      >
        <svg
          viewBox="0 0 120 120"
          width="100%"
          height="100%"
          role="img"
          aria-label={
            valid
              ? `Attendance ${percentage.toFixed(2)} percent`
              : 'Attendance unavailable'
          }
        >
          <Box
            component="circle"
            cx="60"
            cy="60"
            r={radius}
            fill="none"
            strokeWidth="9"
            stroke={(theme.vars ?? theme).palette.divider}
          />

          {valid && percentage > 0 && (
            <circle
              cx="60"
              cy="60"
              r={radius}
              fill="none"
              stroke="currentColor"
              strokeWidth="9"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={
                circumference * (1 - percentage / 100)
              }
              transform="rotate(-90 60 60)"
            />
          )}

          <Box
            component="text"
            x="60"
            y="57"
            textAnchor="middle"
            fontSize="19"
            fontWeight="700"
            fill={(theme.vars ?? theme).palette.text.primary} style={{ fill: (theme.vars ?? theme).palette.text.primary }}
          >
            {valid ? `${percentage.toFixed(2)}%` : 'N/A'}
          </Box>

          <Box
            component="text"
            x="60"
            y="73"
            textAnchor="middle"
            fontSize="10"
            fill={(theme.vars ?? theme).palette.text.secondary} style={{ fill: (theme.vars ?? theme).palette.text.secondary }}
          >
            Attendance
          </Box>
        </svg>
      </Box>

      <Stack
        spacing={0.75}
        sx={{
          flex: 1,
          minWidth: 0,
          textAlign: { xs: 'center', sm: 'left' },
        }}
      >
        <Typography variant="subtitle1" fontWeight={700}>
          Attendance performance
        </Typography>

        <Typography variant="body2" color="text.secondary">
          Required target: {targetValid ? `${threshold}%` : 'N/A'}
        </Typography>

        {difference !== null && (
          <>
            <Typography variant="body2" color={color} fontWeight={600}>
              {difference > 0
                ? 'Above required target'
                : difference === 0
                  ? 'Required target met'
                  : 'Below required target'}
            </Typography>
          </>
        )}

        {!valid && (
          <Typography variant="body2" color="text.secondary">
            No eligible attendance records available.
          </Typography>
        )}

        {provisional && (
          <Typography variant="caption" color="warning.main">
            Provisional — attendance records are incomplete.
          </Typography>
        )}
      </Stack>
    </Stack>
  );
}