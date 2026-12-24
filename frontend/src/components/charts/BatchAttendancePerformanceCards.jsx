import {
  Box,
  Card,
  CardContent,
  Chip,
  Stack,
  Typography,
} from '@mui/material';

import {
  CheckCircleOutlined,
  PendingActionsOutlined,
  EventBusyOutlined,
} from '@mui/icons-material';

import {
  ATTENDANCE_CHART_COLORS as COLORS,
} from './attendanceChartConfig';

function isPercentage(value) {
  return Number.isFinite(value) && value >= 0 && value <= 100;
}

function getMarkingStatus(batch) {
  if (batch.holiday) {
    return {
      label: 'Holiday',
      color: 'info',
      icon: EventBusyOutlined,
    };
  }

  if (!batch.workingDay) {
    return {
      label: 'Non-working day',
      color: 'default',
      icon: EventBusyOutlined,
    };
  }

  if (batch.attendanceCompleted) {
    return {
      label: 'Attendance marking completed',
      color: 'success',
      icon: CheckCircleOutlined,
    };
  }

  return {
    label: 'Attendance marking pending',
    color: 'warning',
    icon: PendingActionsOutlined,
  };
}

export default function BatchAttendancePerformanceCards({
  batches = [],
  threshold,
  loading = false,
}) {
  const hasTarget = isPercentage(threshold);

  return (
    <Stack spacing={2} sx={{ minWidth: 0 }}>
      <Box>
        <Typography variant="h6" fontWeight={600}>
          Today's Batch Attendance
        </Typography>

        <Typography variant="body2" color="text.secondary">
          Attendance performance and marking status
          across assigned batches.
        </Typography>
      </Box>

      {batches.length === 0 && (
        <Card>
          <CardContent>
            <Typography
              color="text.secondary"
              textAlign="center"
              sx={{ py: 3 }}
            >
              {loading
                ? 'Loading batch attendance...'
                : 'No batch attendance information available.'}
            </Typography>
          </CardContent>
        </Card>
      )}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'minmax(0, 1fr)',
            xl: batches.length === 1
              ? 'minmax(0, 1fr)'
              : 'repeat(2, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        {batches.map((item) => {
          const percentage = item.attendancePercentage;
          const valid = isPercentage(percentage);

          const meetsTarget =
            valid && hasTarget && percentage >= threshold;

          const performanceColor =
            !valid
              ? 'text.secondary'
              : !hasTarget
                ? 'primary.main'
                : meetsTarget
                  ? 'success.main'
                  : 'error.main';

          const markingStatus = getMarkingStatus(item);
          const MarkingIcon = markingStatus.icon;

          const statistics = [
            {
              label: 'Present',
              value: item.presentCount ?? 0,
              color: COLORS.present,
            },
            {
              label: 'Absent',
              value: item.absentCount ?? 0,
              color: COLORS.absent,
            },
            {
              label: 'Late',
              value: item.lateCount ?? 0,
              color: COLORS.late,
            },
            {
              label: 'On Leave',
              value: item.onLeaveCount ?? 0,
              color: COLORS.leave,
            },
            {
              label: 'Pending',
              value: item.pendingCount ?? 0,
              color: COLORS.pending,
            },
          ];

          return (
            <Card
              key={item.batch?.id}
              sx={{
                minWidth: 0,
                height: '100%',
              }}
            >
              <CardContent>
                <Stack spacing={2.5}>
                  {/* Batch information */}

                  <Box
                    sx={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'flex-start',
                      gap: 2,
                    }}
                  >
                    <Box sx={{ minWidth: 0 }}>
                      <Typography
                        variant="subtitle1"
                        fontWeight={700}
                        sx={{ overflowWrap: 'anywhere' }}
                      >
                        {item.batch?.batchName ?? 'Batch'}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        {item.batch?.batchCode ?? '—'}
                      </Typography>

                      <Typography
                        variant="body2"
                        color="text.secondary"
                        sx={{ mt: 0.5 }}
                      >
                        {item.totalLearners ?? 0} learners
                      </Typography>
                    </Box>

                    <Box
                      sx={{
                        textAlign: 'right',
                        flexShrink: 0,
                      }}
                    >
                      <Typography
                        variant="h5"
                        fontWeight={700}
                        color={performanceColor}
                      >
                        {valid
                          ? `${percentage.toFixed(2)}%`
                          : 'N/A'}
                      </Typography>

                      <Typography
                        variant="caption"
                        color={performanceColor}
                      >
                        {!valid
                          ? 'Attendance unavailable'
                          : !hasTarget
                            ? 'Attendance rate'
                            : meetsTarget
                              ? 'Target met'
                              : 'Below target'}
                      </Typography>
                    </Box>
                  </Box>

                  {/* Attendance performance bar */}

                  <Box>
                    <Box
                      role="img"
                      aria-label={
                        valid
                          ? `Attendance ${percentage.toFixed(2)} percent`
                          : 'Attendance unavailable'
                      }
                      sx={{
                        position: 'relative',
                        height: 10,
                        borderRadius: 2,
                        bgcolor: 'action.disabledBackground',
                      }}
                    >
                      {valid && (
                        <Box
                          sx={{
                            width: `${percentage}%`,
                            height: '100%',
                            bgcolor: performanceColor,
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

                    {hasTarget && (
                      <Typography
                        variant="caption"
                        color="text.secondary"
                        sx={{ display: 'block', mt: 1 }}
                      >
                        Required target: {threshold}%
                      </Typography>
                    )}

                    {(item.pendingCount ?? 0) > 0 && (
                      <Typography
                        variant="caption"
                        color="warning.main"
                        sx={{ display: 'block', mt: 0.5 }}
                      >
                        Provisional — pending attendance
                      </Typography>
                    )}
                  </Box>

                  {/* Attendance category counts */}

                  <Box
                    sx={{
                      display: 'grid',
                      gridTemplateColumns: {
                        xs: 'repeat(2, minmax(0, 1fr))',
                        sm: 'repeat(5, minmax(0, 1fr))',
                      },
                      gap: 1,
                    }}
                  >
                    {statistics.map((stat) => (
                      <Box
                        key={stat.label}
                        sx={{
                          bgcolor: 'action.hover',
                          border: '1px solid',
                          borderColor: 'divider',
                          borderRadius: 2,
                          textAlign: 'center',
                          px: 0.5,
                          py: 1.5,
                          minWidth: 0,
                        }}
                      >
                        <Typography
                          variant="h6"
                          fontWeight={700}
                          sx={{ color: stat.color }}
                        >
                          {stat.value}
                        </Typography>

                        <Typography
                          variant="caption"
                          color="text.secondary"
                        >
                          {stat.label}
                        </Typography>
                      </Box>
                    ))}
                  </Box>

                  {/* Half-day leave information */}

                  {(item.halfDayLeaveCount ?? 0) > 0 && (
                    <Typography
                      variant="caption"
                      color="text.secondary"
                    >
                      Half-day leave records:{' '}
                      {item.halfDayLeaveCount}
                    </Typography>
                  )}

                  {/* Attendance marking status */}

                  <Box
                    sx={{
                      pt: 1.5,
                      borderTop: '1px solid',
                      borderColor: 'divider',
                    }}
                  >
                    <Chip
                      icon={<MarkingIcon />}
                      label={markingStatus.label}
                      color={markingStatus.color}
                      variant="outlined"
                      size="small"
                      sx={{
                        maxWidth: '100%',
                        height: 'auto',
                        minHeight: 28,
                        '& .MuiChip-label': {
                          whiteSpace: 'normal',
                          py: 0.5,
                        },
                      }}
                    />
                  </Box>
                </Stack>
              </CardContent>
            </Card>
          );
        })}
      </Box>
    </Stack>
  );
}