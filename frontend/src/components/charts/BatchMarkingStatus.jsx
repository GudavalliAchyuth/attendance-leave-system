import {
  Box,
  Card,
  CardContent,
  Chip,
  Divider,
  LinearProgress,
  Stack,
  Typography,
} from '@mui/material';

import {
  CheckCircleOutlined,
  PendingActionsOutlined,
  EventBusyOutlined,
} from '@mui/icons-material';

function getStatus(item) {
  if (item.holiday) {
    return {
      label: 'Holiday',
      color: 'info',
      icon: EventBusyOutlined,
      priority: 3,
    };
  }

  if (!item.workingDay) {
    return {
      label: 'Non-working day',
      color: 'default',
      icon: EventBusyOutlined,
      priority: 2,
    };
  }

  if (item.attendanceCompleted) {
    return {
      label: 'Completed',
      color: 'success',
      icon: CheckCircleOutlined,
      priority: 1,
    };
  }

  return {
    label: 'Pending',
    color: 'warning',
    icon: PendingActionsOutlined,
    priority: 0,
  };
}

export default function BatchMarkingStatus({
  batches = [],
  loading = false,
}) {
  const workingBatches = batches.filter(
    (item) => item.workingDay && !item.holiday
  );

  const completed = workingBatches.filter(
    (item) => item.attendanceCompleted
  ).length;

  const pending = workingBatches.length - completed;

  const completionRate =
    workingBatches.length > 0
      ? completed / workingBatches.length * 100
      : null;

  const rows = batches
    .map((item) => ({
      ...item,
      status: getStatus(item),
    }))
    .sort(
      (first, second) =>
        first.status.priority - second.status.priority
    );

  return (
    <Card sx={{ minWidth: 0, height: '100%' }}>
      <CardContent>
        <Stack spacing={2}>
          <Box>
            <Typography variant="h6" fontWeight={600}>
              Today's Attendance Marking
            </Typography>

            <Typography
              variant="body2"
              color="text.secondary"
            >
              Daily attendance submission status by batch.
            </Typography>
          </Box>

          {loading && <LinearProgress />}

          <Box
            sx={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              gap: 2,
            }}
          >
            <Box>
              <Typography variant="h4" fontWeight={700}>
                {completed} of {workingBatches.length}
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
              >
                Working batches completed
              </Typography>
            </Box>

            <Typography
              variant="h5"
              fontWeight={700}
              color={
                completionRate === null
                  ? 'text.secondary'
                  : pending === 0
                    ? 'success.main'
                    : 'warning.main'
              }
            >
              {completionRate === null
                ? 'N/A'
                : `${completionRate.toFixed(1)}%`}
            </Typography>
          </Box>

          {completionRate !== null && (
            <LinearProgress
              variant="determinate"
              value={completionRate}
              color={pending === 0 ? 'success' : 'warning'}
              aria-label="Batch marking completion"
              sx={{
                height: 10,
                borderRadius: 5,
              }}
            />
          )}

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: 'repeat(2, minmax(0, 1fr))',
              gap: 2,
            }}
          >
            {[
              {
                label: 'Completed',
                value: completed,
                color: 'success.main',
              },
              {
                label: 'Pending',
                value: pending,
                color: 'warning.main',
              },
            ].map((item) => (
              <Box
                key={item.label}
                sx={{
                  bgcolor: 'action.hover',
                  borderRadius: 2,
                  p: 2,
                }}
              >
                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  {item.label}
                </Typography>

                <Typography
                  variant="h5"
                  fontWeight={700}
                  color={item.color}
                >
                  {item.value}
                </Typography>
              </Box>
            ))}
          </Box>

          <Divider />

          {rows.length === 0 && (
            <Typography
              color="text.secondary"
              textAlign="center"
              sx={{ py: 2 }}
            >
              {loading
                ? 'Loading marking status...'
                : 'No batch marking information available.'}
            </Typography>
          )}

          {rows.length > 0 &&
            workingBatches.length === 0 && (
              <Typography
                variant="body2"
                color="text.secondary"
              >
                No working batches scheduled today.
              </Typography>
            )}

          {rows.map((item) => {
            const StatusIcon = item.status.icon;

            return (
              <Box
                key={item.batch?.id}
                sx={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 1.5,
                  py: 1,
                  borderBottom: '1px solid',
                  borderColor: 'divider',
                }}
              >
                <StatusIcon
                  color={item.status.color === 'default'
                    ? 'inherit'
                    : item.status.color}
                />

                <Box sx={{ flex: 1, minWidth: 0 }}>
                  <Typography
                    variant="body2"
                    fontWeight={600}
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
                </Box>

                <Chip
                  label={item.status.label}
                  color={item.status.color}
                  variant="outlined"
                  size="small"
                  sx={{
                    height: 'auto',
                    '& .MuiChip-label': {
                      whiteSpace: 'normal',
                      py: 0.5,
                    },
                  }}
                />
              </Box>
            );
          })}
        </Stack>
      </CardContent>
    </Card>
  );
}