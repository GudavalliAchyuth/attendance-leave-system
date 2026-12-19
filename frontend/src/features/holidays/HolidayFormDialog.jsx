import { useRef, useState } from 'react';

import {
  Alert,
  Autocomplete,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import dayjs from 'dayjs';

import holidayService
  from '@/services/holidayService';

import { getErrorMessage } from '@/api/apiClient';

export default function HolidayFormDialog({
  holiday = null,
  batches = [],
  onClose,
  onSaved,
}) {
  const editing = Boolean(holiday);

  const today = dayjs().format('YYYY-MM-DD');

  const [holidayName, setHolidayName] =
    useState(holiday?.holidayName ?? '');

  const [holidayDate, setHolidayDate] =
    useState(holiday?.holidayDate ?? today);

  const [scope, setScope] = useState(
    holiday?.batch ? 'BATCH' : 'GLOBAL'
  );

  const [batchId, setBatchId] = useState(
    holiday?.batch?.id ?? null
  );

  const [description, setDescription] =
    useState(holiday?.description ?? '');

  const [errors, setErrors] =
    useState({});

  const [serverError, setServerError] =
    useState('');

  const [saving, setSaving] =
    useState(false);

  const submitLock = useRef(false);

  const availableBatches = [
    ...batches.filter(
      (batch) =>
        batch.status === 'ACTIVE' ||
        batch.id === holiday?.batch?.id
    ),
  ];

  if (
    holiday?.batch &&
    !availableBatches.some(
      (batch) => batch.id === holiday.batch.id
    )
  ) {
    availableBatches.push(holiday.batch);
  }

  const selectedBatch =
    availableBatches.find(
      (batch) => batch.id === batchId
    ) ?? null;

  const minimumDate =
    scope === 'BATCH' &&
    selectedBatch?.startDate &&
    selectedBatch.startDate > today
      ? selectedBatch.startDate
      : today;

  const maximumDate =
    scope === 'BATCH'
      ? selectedBatch?.endDate
      : undefined;

  function validate() {
    const nextErrors = {};

    if (!holidayName.trim()) {
      nextErrors.holidayName =
        'Holiday name is required.';
    } else if (
      holidayName.trim().length > 150
    ) {
      nextErrors.holidayName =
        'Holiday name cannot exceed 150 characters.';
    }

    if (
      !holidayDate ||
      !dayjs(holidayDate).isValid()
    ) {
      nextErrors.holidayDate =
        'Select a valid holiday date.';
    } else if (holidayDate < today) {
      nextErrors.holidayDate =
        'Past holidays cannot be created or modified.';
    }

    if (
      scope === 'BATCH' &&
      !selectedBatch
    ) {
      nextErrors.batchId =
        'Select a batch.';
    }

    if (
      scope === 'BATCH' &&
      selectedBatch
    ) {
      if (
        selectedBatch.startDate &&
        holidayDate < selectedBatch.startDate
      ) {
        nextErrors.holidayDate =
          'Holiday cannot be before the batch start date.';
      }

      if (
        selectedBatch.endDate &&
        holidayDate > selectedBatch.endDate
      ) {
        nextErrors.holidayDate =
          'Holiday cannot be after the batch end date.';
      }
    }

    if (description.length > 1000) {
      nextErrors.description =
        'Description cannot exceed 1000 characters.';
    }

    setErrors(nextErrors);

    return Object.keys(nextErrors).length === 0;
  }

  async function handleSubmit(event) {
    event.preventDefault();

    if (submitLock.current) return;

    setServerError('');

    if (!validate()) return;

    submitLock.current = true;
    setSaving(true);

    const payload = {
      holidayName: holidayName.trim(),
      holidayDate,
      batchId:
        scope === 'GLOBAL'
          ? null
          : Number(batchId),
      description:
        description.trim() || null,
    };

    try {
      const result = editing
        ? await holidayService.updateHoliday(
            holiday.id,
            payload
          )
        : await holidayService.createHoliday(
            payload
          );

      onSaved(
        editing
          ? 'Holiday updated successfully.'
          : 'Holiday created successfully.',
        result
      );
    } catch (requestError) {
      setServerError(
        getErrorMessage(requestError)
      );
    } finally {
      submitLock.current = false;
      setSaving(false);
    }
  }

  return (
    <Dialog
      open
      fullWidth
      maxWidth="sm"
      disableEscapeKeyDown={saving}
      onClose={() => {
        if (!saving) onClose();
      }}
    >
      <form onSubmit={handleSubmit} noValidate>
        <DialogTitle>
          {editing
            ? 'Edit Holiday'
            : 'Create Holiday'}
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {serverError && (
              <Alert severity="error">
                {serverError}
              </Alert>
            )}

            <Alert severity="info">
              Holidays affect attendance eligibility
              and working-day calculations. Existing
              attendance records may prevent holiday
              creation or modification.
            </Alert>

            <TextField
              label="Holiday Name"
              value={holidayName}
              required
              fullWidth
              disabled={saving}
              error={Boolean(errors.holidayName)}
              helperText={errors.holidayName}
              onChange={(event) =>
                setHolidayName(event.target.value)
              }
              slotProps={{
                htmlInput: {
                  maxLength: 150,
                },
              }}
            />

            <TextField
              select
              label="Holiday Scope"
              value={scope}
              fullWidth
              disabled={saving}
              onChange={(event) => {
                setScope(event.target.value);
                setBatchId(null);
                setErrors({});
              }}
            >
              <MenuItem value="GLOBAL">
                Academy-wide Holiday
              </MenuItem>

              <MenuItem value="BATCH">
                Batch-specific Holiday
              </MenuItem>
            </TextField>

            {scope === 'GLOBAL' && (
              <Typography
                variant="body2"
                color="text.secondary"
              >
                This holiday applies to all batches.
              </Typography>
            )}

            {scope === 'BATCH' && (
              <Autocomplete
                options={availableBatches}
                value={selectedBatch}
                disabled={saving}
                isOptionEqualToValue={
                  (option, value) =>
                    option.id === value.id
                }
                getOptionLabel={(batch) =>
                  `${batch.batchCode} - ${batch.batchName}`
                }
                onChange={(_, batch) =>
                  setBatchId(batch?.id ?? null)
                }
                renderInput={(params) => (
                  <TextField
                    {...params}
                    label="Select Batch"
                    required
                    error={Boolean(errors.batchId)}
                    helperText={
                      errors.batchId ||
                      'Select the batch affected by this holiday.'
                    }
                  />
                )}
              />
            )}

            <TextField
              type="date"
              label="Holiday Date"
              value={holidayDate}
              required
              fullWidth
              disabled={saving}
              error={Boolean(errors.holidayDate)}
              helperText={errors.holidayDate}
              onChange={(event) =>
                setHolidayDate(event.target.value)
              }
              slotProps={{
                inputLabel: {
                  shrink: true,
                },
                htmlInput: {
                  min: minimumDate,
                  max: maximumDate,
                },
              }}
            />

            <TextField
              label="Description"
              value={description}
              multiline
              minRows={3}
              maxRows={6}
              fullWidth
              disabled={saving}
              error={Boolean(errors.description)}
              helperText={
                errors.description ||
                `${description.length}/1000 characters`
              }
              onChange={(event) =>
                setDescription(event.target.value)
              }
              slotProps={{
                htmlInput: {
                  maxLength: 1000,
                },
              }}
            />
          </Stack>
        </DialogContent>

        <DialogActions sx={{ p: 2 }}>
          <Button
            onClick={onClose}
            disabled={saving}
          >
            Cancel
          </Button>

          <Button
            type="submit"
            variant="contained"
            disabled={saving}
            startIcon={
              saving
                ? <CircularProgress size={18} />
                : undefined
            }
          >
            {saving
              ? 'Saving...'
              : editing
                ? 'Save Changes'
                : 'Create Holiday'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}