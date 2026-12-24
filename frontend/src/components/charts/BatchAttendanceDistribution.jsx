import {
  Box,
  Card,
  CardContent,
  Stack,
  Typography,
  Tooltip,
} from '@mui/material';

import {
  ATTENDANCE_CHART_COLORS as COLORS,
} from './attendanceChartConfig';

const categories = [
  {
    label: 'Present',
    field: 'presentCount',
    color: COLORS.present,
  },
  {
    label: 'Absent',
    field: 'absentCount',
    color: COLORS.absent,
  },
  {
    label: 'Late',
    field: 'lateCount',
    color: COLORS.late,
  },
  {
    label: 'On Leave',
    field: 'onLeaveCount',
    color: COLORS.leave,
  },
  {
    label: 'Pending',
    field: 'pendingCount',
    color: COLORS.pending,
  },
];

function getCount(value) {
  return Number.isFinite(value) && value >= 0
    ? value
    : 0;
}

function isPercentage(value) {
  return Number.isFinite(value) &&
    value >= 0 &&
    value <= 100;
}

export default function BatchAttendanceDistribution({
  batches = [],
  threshold,
  loading = false,
  title = 'Batch-wise Attendance Distribution',
  description = "Today's attendance across academy batches.",
}) {
  const rows = batches.map((item) => {
    const segments = categories.map((category) => ({
      ...category,
      value: getCount(item[category.field]),
    }));

    const total = segments.reduce(
      (sum, segment) => sum + segment.value,
      0
    );

    return {
      ...item,
      segments,
      total,
    };
  });

  const maxTotal = Math.max(
    1,
    ...rows.map((row) => row.total)
  );

  const hasTarget = isPercentage(threshold);

  return (
    <Card sx={{ minWidth: 0 }}>
      <CardContent>
        <Stack spacing={3}>
          <Box>
            <Typography variant="h6" fontWeight={600}>
              {title}
            </Typography>

            <Typography
              variant="body2"
              color="text.secondary"
            >
              {description}
            </Typography>
          </Box>

          {rows.length === 0 && (
            <Typography
              color="text.secondary"
              textAlign="center"
              sx={{ py: 4 }}
            >
              {loading
                ? 'Loading batch attendance...'
                : 'No batch attendance data available.'}
            </Typography>
          )}

          {rows.map((row) => {
            const percentage = row.attendancePercentage;
            const valid = isPercentage(percentage);

            const percentageColor =
              !valid
                ? 'text.secondary'
                : !hasTarget
                  ? 'text.primary'
                  : percentage >= threshold
                    ? 'success.main'
                    : 'error.main';

            return (
              <Stack
                key={row.batch?.id}
                spacing={1}
                sx={{ minWidth: 0 }}
              >
                <Box
                  sx={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: 2,
                  }}
                >
                  <Box sx={{ minWidth: 0 }}>
                    <Typography
                      variant="body1"
                      fontWeight={600}
                      sx={{ overflowWrap: 'anywhere' }}
                    >
                      {row.batch?.batchName ?? 'Batch'}
                    </Typography>

                    <Typography
                      variant="caption"
                      color="text.secondary"
                    >
                      {row.batch?.batchCode ?? '—'}
                      {' · '}
                      {row.total} attendance records
                    </Typography>
                  </Box>

                  <Typography
                    variant="h6"
                    fontWeight={700}
                    color={percentageColor}
                    sx={{ flexShrink: 0 }}
                  >
                    {valid
                      ? `${percentage.toFixed(2)}%`
                      : 'N/A'}
                  </Typography>
                </Box>

                {row.total > 0 ? (
                  <Box
                    sx={{
                      display: 'flex',
                      width: '100%',
                      height: 32,
                      bgcolor: 'action.hover',
                      borderRadius: 1.5,
                      overflow: 'hidden',
                    }}
                  >
                    {row.segments
                      .filter((segment) => segment.value > 0)
                      .map((segment) => (
                        <Tooltip
                          key={segment.field}
                          title={`${segment.label}: ${segment.value}`}
                          arrow
                        >
                          <Box
                            aria-label={`${segment.label}: ${segment.value}`}
                            sx={{
                              width: `${
                                segment.value / maxTotal * 100
                              }%`,
                              bgcolor: segment.color,
                              display: 'flex',
                              alignItems: 'center',
                              justifyContent: 'center',
                              overflow: 'hidden',
                              flexShrink: 0,
                            }}
                          >
                            {segment.value / maxTotal >= 0.08 && (
                              <Typography
                                variant="body2"
                                fontWeight={700}
                                sx={{
                                  color:
                                    segment.field === 'pendingCount'
                                      ? '#0f172a'
                                      : '#ffffff',
                                }}
                              >
                                {segment.value}
                              </Typography>
                            )}
                          </Box>
                        </Tooltip>
                      ))}
                  </Box>
                ) : (
                  <Typography
                    variant="caption"
                    color="text.secondary"
                  >
                    {row.holiday
                      ? 'Holiday'
                      : row.workingDay === false
                        ? 'Non-working day'
                        : 'No attendance records available'}
                  </Typography>
                )}

                <Stack
                  direction="row"
                  spacing={1.5}
                  useFlexGap
                  flexWrap="wrap"
                >
                  {row.segments.map((segment) => (
                    <Typography
                      key={segment.field}
                      variant="caption"
                      color="text.secondary"
                    >
                      {segment.label}: {segment.value}
                    </Typography>
                  ))}
                </Stack>

                {getCount(row.halfDayLeaveCount) > 0 && (
                  <Typography
                    variant="caption"
                    color="text.secondary"
                  >
                    Half-day leave records:{' '}
                    {row.halfDayLeaveCount}
                  </Typography>
                )}

                {getCount(row.pendingCount) > 0 && (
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

          {rows.length > 0 && (
            <Box
              sx={{
                display: 'flex',
                justifyContent: 'space-between',
                borderTop: '1px solid',
                borderColor: 'divider',
                pt: 1,
              }}
            >
              <Typography
                variant="caption"
                color="text.secondary"
              >
                0 records
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
              >
                {maxTotal} records
              </Typography>
            </Box>
          )}

          <Stack
            direction="row"
            spacing={2}
            useFlexGap
            flexWrap="wrap"
            justifyContent="center"
          >
            {categories.map((category) => (
              <Stack
                key={category.field}
                direction="row"
                alignItems="center"
                spacing={0.75}
              >
                <Box
                  sx={{
                    width: 10,
                    height: 10,
                    borderRadius: 0.5,
                    bgcolor: category.color,
                  }}
                />

                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  {category.label}
                </Typography>
              </Stack>
            ))}
          </Stack>

          {hasTarget && (
            <Typography
              variant="caption"
              color="text.secondary"
              textAlign="center"
            >
              Required attendance target: {threshold}%
            </Typography>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
}