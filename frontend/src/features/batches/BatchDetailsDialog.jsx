import {
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Stack,
  Typography,
} from '@mui/material';

const DAYS = [
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday',
];

const STATUS_COLORS = {
  ACTIVE: 'success',
  COMPLETED: 'info',
  INACTIVE: 'default',
};

export default function BatchDetailsDialog({
  batch,
  onClose,
}) {
  const fields = [
    ['Batch code', batch.batchCode],
    ['Batch name', batch.batchName],
    ['Course name', batch.courseName],
    ['Start date', batch.startDate],
    ['End date', batch.endDate],
    ['Active learners', batch.activeLearnerCount],
    ['Active trainers', batch.activeTrainerCount],
    ['Created by', batch.createdByName],
  ];

  return (
    <Dialog
      open
      onClose={onClose}
      fullWidth
      maxWidth="sm"
      aria-labelledby="batch-details-title"
    >
      <DialogTitle id="batch-details-title">
        Batch Details
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={2.5}>
          <Stack
            direction="row"
            useFlexGap
            sx={{
              flexWrap: 'wrap', gap: 1.5,
              justifyContent: 'space-between', alignItems: 'center',
            }}
          >
            <Typography variant="h6" sx={{ minWidth: 0, overflowWrap: 'anywhere' }}>
              {batch.batchName}
            </Typography>

            <Chip
              label={batch.status}
              color={
                STATUS_COLORS[batch.status]
                || 'default'
              }
              size="small"
            />
          </Stack>

          <Divider />

          {fields.map(([label, value]) => (
            <Box
              key={label}
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: '1fr',
                  sm: '150px minmax(0, 1fr)',
                },
                gap: 1,
              }}
            >
              <Typography
                variant="body2"
                color="text.secondary"
              >
                {label}
              </Typography>

              <Typography
                variant="body2"
                fontWeight={500}
                sx={{ overflowWrap: 'anywhere' }}
              >
                {value ?? '—'}
              </Typography>
            </Box>
          ))}

          <Divider />

          <Typography variant="h6">
            Working Days
          </Typography>

          <Stack
            direction="row"
            spacing={1}
            useFlexGap
            data-layout="working-days"
            sx={{ flexWrap: 'wrap', minWidth: 0, rowGap: 1 }}
          >
            {DAYS.map((day, index) => {
              const working =
                batch.workingDays?.includes(index + 1);

              return (
                <Chip
                  key={day}
                  label={day}
                  color={working ? 'primary' : 'default'}
                  variant={working ? 'filled' : 'outlined'}
                  size="small"
                />
              );
            })}
          </Stack>

          <Divider />

          <Typography variant="h6">
            Assigned Trainers
          </Typography>

          {batch.trainers?.length ? (
            batch.trainers.map((trainer) => (
              <Box
                key={trainer.id}
                sx={{
                  p: 1.5,
                  border: 1,
                  borderColor: 'divider',
                  borderRadius: 2,
                }}
              >
                <Typography fontWeight={600}>
                  {trainer.fullName}
                </Typography>

                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  {trainer.trainerCode}
                </Typography>
              </Box>
            ))
          ) : (
            <Typography color="text.secondary">
              No trainers currently assigned.
            </Typography>
          )}
        </Stack>
      </DialogContent>

      <DialogActions>
        <Button onClick={onClose}>
          Close
        </Button>
      </DialogActions>
    </Dialog>
  );
}