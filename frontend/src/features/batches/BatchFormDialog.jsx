import { useState } from 'react';

import {
  Alert,
  Box,
  Button,
  Checkbox,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControl,
  FormControlLabel,
  FormGroup,
  FormHelperText,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  Controller,
  useForm,
  useWatch,
} from 'react-hook-form';

import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';

import batchService from '@/services/batchService';
import { getErrorMessage } from '@/api/apiClient';

const DAYS = [
  { value: 1, label: 'Monday' },
  { value: 2, label: 'Tuesday' },
  { value: 3, label: 'Wednesday' },
  { value: 4, label: 'Thursday' },
  { value: 5, label: 'Friday' },
  { value: 6, label: 'Saturday' },
  { value: 7, label: 'Sunday' },
];

const batchSchema = z.object({
  batchCode: z.string()
    .trim()
    .min(1, 'Batch code is required')
    .max(50),

  batchName: z.string()
    .trim()
    .min(1, 'Batch name is required')
    .max(150),

  courseName: z.string()
    .trim()
    .min(1, 'Course name is required')
    .max(150),

  startDate: z.string()
    .min(1, 'Start date is required'),

  endDate: z.string()
    .min(1, 'End date is required'),

  useDefaultWorkingDays: z.boolean(),

  workingDays: z.array(
    z.number().int().min(1).max(7)
  ).max(7),
})
.refine(
  (values) =>
    !values.startDate ||
    !values.endDate ||
    values.endDate >= values.startDate,
  {
    path: ['endDate'],
    message: 'End date cannot be before start date',
  }
)
.refine(
  (values) =>
    values.useDefaultWorkingDays ||
    values.workingDays.length > 0,
  {
    path: ['workingDays'],
    message: 'Select at least one working day',
  }
);

function getDefaultValues(batch) {
  return {
    batchCode: batch?.batchCode ?? '',
    batchName: batch?.batchName ?? '',
    courseName: batch?.courseName ?? '',
    startDate: batch?.startDate ?? '',
    endDate: batch?.endDate ?? '',

    useDefaultWorkingDays: !batch,

    workingDays:
      batch?.workingDays ?? [1, 2, 3, 4, 5],
  };
}

export default function BatchFormDialog({
  batch = null,
  onClose,
  onSaved,
}) {
  const editing = Boolean(batch);
  const [error, setError] = useState('');

  const {
    register,
    control,
    handleSubmit,
    formState: {
      errors,
      isSubmitting,
    },
  } = useForm({
    resolver: zodResolver(batchSchema),
    defaultValues: getDefaultValues(batch),
  });

  const useDefaultWorkingDays = useWatch({
    control,
    name: 'useDefaultWorkingDays',
  });

  const revisedEndDate = useWatch({ control, name: 'endDate' });

  function closeDialog() {
    if (!isSubmitting) {
      onClose();
    }
  }

  async function submitForm(values) {
    setError('');

    const payload = {
      batchCode: values.batchCode.toUpperCase(),
      batchName: values.batchName,
      courseName: values.courseName,
      startDate: values.startDate,
      endDate: values.endDate,
    };

    if (editing || !values.useDefaultWorkingDays) {
      payload.workingDays = [
        ...new Set(values.workingDays),
      ].sort((a, b) => a - b);
    }

    try {
      if (editing) {
        await batchService.updateBatch(
          batch.id,
          payload
        );
      } else {
        await batchService.createBatch(
          payload
        );
      }

      onSaved(
        `Batch ${editing ? 'updated' : 'created'} successfully.`
      );
    } catch (requestError) {
      setError(
        getErrorMessage(requestError)
      );
    }
  }

  function fieldProps(name) {
    const { ref, ...registration } =
      register(name);

    return {
      ...registration,
      inputRef: ref,
      error: Boolean(errors[name]),
      helperText: errors[name]?.message,
      disabled: isSubmitting,
      fullWidth: true,
    };
  }

  return (
    <Dialog
      open
      onClose={closeDialog}
      disableEscapeKeyDown={isSubmitting}
      fullWidth
      maxWidth="sm"
      aria-labelledby="batch-form-title"
    >
      <Box
        component="form"
        onSubmit={handleSubmit(submitForm)}
        noValidate
      >
        <DialogTitle id="batch-form-title">
          {editing ? 'Edit Batch' : 'Create Batch'}
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {error && (
              <Alert severity="error">
                {error}
              </Alert>
            )}

            <Typography variant="h6">
              Batch Information
            </Typography>

            <TextField
              label="Batch Code"
              placeholder="JAVA-2027-01"
              required
              {...fieldProps('batchCode')}
            />

            <TextField
              label="Batch Name"
              placeholder="Java Full Stack Batch 01"
              required
              {...fieldProps('batchName')}
            />

            <TextField
              label="Course Name"
              placeholder="Java Full Stack Development"
              required
              {...fieldProps('courseName')}
            />

            <Divider />

            <Typography variant="h6">
              Batch Schedule
            </Typography>

            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: '1fr',
                  sm: 'repeat(2, minmax(0, 1fr))',
                },
                gap: 2,
              }}
            >
              <TextField
                label="Start Date"
                type="date"
                required
                slotProps={{
                  inputLabel: {
                    shrink: true,
                  },
                }}
                {...fieldProps('startDate')}
              />

              <TextField
                label="End Date"
                type="date"
                required
                slotProps={{
                  inputLabel: {
                    shrink: true,
                  },
                }}
                {...fieldProps('endDate')}
              />
            </Box>

            <Divider />

            <Typography variant="h6">
              Working Days
            </Typography>

            {!editing && (
              <Controller
                name="useDefaultWorkingDays"
                control={control}
                render={({ field }) => (
                  <FormControlLabel
                    label="Use academy default working days"
                    control={
                      <Checkbox
                        checked={field.value}
                        onChange={(_, checked) =>
                          field.onChange(checked)
                        }
                        disabled={isSubmitting}
                      />
                    }
                  />
                )}
              />
            )}

            {useDefaultWorkingDays && !editing ? (
              <Alert severity="info">
                Working days will be determined by
                the academy's current system settings.
              </Alert>
            ) : (
              <Controller
                name="workingDays"
                control={control}
                render={({ field }) => (
                  <FormControl
                    component="fieldset"
                    error={Boolean(errors.workingDays)}
                  >
                    <FormGroup
                      sx={{
                        display: 'grid',
                        gridTemplateColumns: {
                          xs: '1fr',
                          sm: 'repeat(2, 1fr)',
                        },
                      }}
                    >
                      {DAYS.map((day) => (
                        <FormControlLabel
                          key={day.value}
                          label={day.label}
                          control={
                            <Checkbox
                              checked={
                                field.value.includes(
                                  day.value
                                )
                              }
                              disabled={isSubmitting}
                              onChange={(_, checked) => {
                                const nextDays = checked
                                  ? [
                                      ...field.value,
                                      day.value,
                                    ]
                                  : field.value.filter(
                                      (value) =>
                                        value !== day.value
                                    );

                                field.onChange(nextDays);
                              }}
                            />
                          }
                        />
                      ))}
                    </FormGroup>

                    {errors.workingDays && (
                      <FormHelperText>
                        {errors.workingDays.message}
                      </FormHelperText>
                    )}
                  </FormControl>
                )}
              />
            )}

            {editing && (
              <Alert severity="warning">
                {revisedEndDate && revisedEndDate !== batch.endDate
                  ? `Confirm end date change: ${batch.endDate} to ${revisedEndDate}. `
                  : ''}
                Existing assignment dates are not automatically changed. Shortening may be rejected if assignments or records conflict. Start dates and working days remain restricted when assignments exist.
              </Alert>
            )}

            <Typography
              variant="caption"
              color="text.secondary"
            >
              Holidays are configured separately.
              Non-working days and applicable holidays
              are excluded from attendance calculations.
            </Typography>
          </Stack>
        </DialogContent>

        <DialogActions
          sx={{
            px: 3,
            py: 2,
          }}
        >
          <Button
            onClick={closeDialog}
            disabled={isSubmitting}
            color="inherit"
          >
            Cancel
          </Button>

          <Button
            type="submit"
            variant="contained"
            disabled={isSubmitting}
            startIcon={
              isSubmitting
                ? (
                  <CircularProgress
                    size={18}
                    color="inherit"
                  />
                )
                : undefined
            }
          >
            {isSubmitting
              ? 'Saving...'
              : editing
                ? 'Save Changes'
                : 'Create Batch'}
          </Button>
        </DialogActions>
      </Box>
    </Dialog>
  );
}
