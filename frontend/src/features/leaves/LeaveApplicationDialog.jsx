import { useState } from 'react';

import {
  Alert,
  Box,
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

import leaveService
  from '@/services/leaveService';

import { getErrorMessage } from '@/api/apiClient';

export default function LeaveApplicationDialog({
  onClose,
  onSaved,
}) {
  const today = dayjs().format('YYYY-MM-DD');

  const [leaveType, setLeaveType] =
    useState('FULL_DAY');

  const [fromDate, setFromDate] =
    useState(today);

  const [toDate, setToDate] =
    useState(today);

  const [file, setFile] = useState(null);
  const [reason, setReason] = useState('');

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const calendarDays =
    fromDate &&
    toDate &&
    toDate >= fromDate
      ? dayjs(toDate).diff(
          dayjs(fromDate),
          'day'
        ) + 1
      : 0;

  function changeLeaveType(value) {
    setLeaveType(value);

    if (value === 'HALF_DAY') {
      setToDate(fromDate);
    }
  }

  function changeFromDate(value) {
    setFromDate(value);

    if (
      leaveType === 'HALF_DAY' ||
      !toDate ||
      value > toDate
    ) {
      setToDate(value);
    }
  }

  function validate() {
    if (
      !['FULL_DAY', 'HALF_DAY'].includes(
        leaveType
      )
    ) {
      return 'Select a valid leave type.';
    }

    if (!fromDate || !toDate) {
      return 'Both leave dates are required.';
    }

    if (fromDate > toDate) {
      return 'End date cannot be before start date.';
    }

    if (
      leaveType === 'HALF_DAY' &&
      fromDate !== toDate
    ) {
      return 'Half-day leave must be for a single date.';
    }

    if (file && (!file.size || file.size > 900 * 1024 ||
        !/[.](pdf|jpe?g|png)$/i.test(file.name))) {
      return 'Select a non-empty PDF, JPG or PNG up to 900 KB.';
    }

    if (!reason.trim()) {
      return 'Leave reason is required.';
    }

    if (reason.length > 2000) {
      return 'Leave reason cannot exceed 2000 characters.';
    }

    return '';
  }

  async function submit(event) {
    event.preventDefault();

    if (saving) return;

    const validationError = validate();

    if (validationError) {
      setError(validationError);
      return;
    }

    setSaving(true);
    setError('');

    try {
      const application =
        await leaveService.applyLeave({
          leaveType,
          fromDate,
          toDate,
          reason: reason.trim(),
        }, file);

      onSaved(
        'Leave application submitted successfully.',
        application
      );
    } catch (requestError) {
      setError(
        getErrorMessage(requestError)
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <Dialog
      open
      fullWidth
      maxWidth="sm"
      disableEscapeKeyDown={saving}
      onClose={() => !saving && onClose()}
      aria-labelledby="leave-application-title"
    >
      <Box component="form" onSubmit={submit}>
        <DialogTitle id="leave-application-title">
          Apply for Leave
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {error && (
              <Alert severity="error">
                {error}
              </Alert>
            )}

            <TextField
              select
              label="Leave Type"
              value={leaveType}
              required
              fullWidth
              disabled={saving}
              onChange={(event) =>
                changeLeaveType(
                  event.target.value
                )
              }
            >
              <MenuItem value="FULL_DAY">
                Full-day Leave
              </MenuItem>

              <MenuItem value="HALF_DAY">
                Half-day Leave
              </MenuItem>
            </TextField>

            <Stack
              direction={{
                xs: 'column',
                sm: 'row',
              }}
              spacing={2}
            >
              <TextField
                type="date"
                label="From Date"
                value={fromDate}
                required
                fullWidth
                disabled={saving}
                onChange={(event) =>
                  changeFromDate(
                    event.target.value
                  )
                }
                slotProps={{
                  inputLabel: {
                    shrink: true,
                  },
                }}
              />

              <TextField
                type="date"
                label="To Date"
                value={toDate}
                required
                fullWidth
                disabled={
                  saving ||
                  leaveType === 'HALF_DAY'
                }
                onChange={(event) =>
                  setToDate(event.target.value)
                }
                slotProps={{
                  inputLabel: {
                    shrink: true,
                  },
                  htmlInput: {
                    min: fromDate,
                  },
                }}
              />
            </Stack>

            <Box
              sx={{
                p: 2,
                border: 1,
                borderColor: 'divider',
                borderRadius: 2,
                bgcolor: 'background.default',
              }}
            >
              <Typography
                variant="body2"
                color="text.secondary"
              >
                Requested Calendar Duration
              </Typography>

              <Typography
                variant="h5"
                fontWeight={700}
                color="primary.main"
              >
                {leaveType === 'HALF_DAY'
                  ? '0.5 Day'
                  : `${calendarDays} Day(s)`}
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
              >
                Actual leave days are calculated by
                the backend using batch schedules
                and holidays.
              </Typography>
            </Box>

            <TextField
              label="Reason for Leave"
              placeholder="Explain why you are requesting leave."
              value={reason}
              required
              fullWidth
              multiline
              minRows={4}
              disabled={saving}
              onChange={(event) =>
                setReason(event.target.value)
              }
              helperText={
                `${reason.length}/2000 characters`
              }
              slotProps={{
                htmlInput: {
                  maxLength: 2000,
                },
              }}
            />

            <Box>
              <Button component="label" variant="outlined" disabled={saving}>
                {file ? 'Replace document' : 'Attach supporting document'}
                <input hidden type="file" accept=".pdf,.jpg,.jpeg,.png"
                  disabled={saving} onChange={(event) => {
                    const selected = event.target.files?.[0];
                    if (selected) setFile(selected);
                    event.target.value = '';
                    setError('');
                  }} />
              </Button>
              {file && (
                <Button disabled={saving} onClick={() => setFile(null)}>Remove</Button>
              )}
              <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere', mt: 1 }}>
                {file ? file.name : 'Optional · PDF, JPG or PNG up to 900 KB'}
              </Typography>
            </Box>

            {leaveType === 'HALF_DAY' && (
              <Alert severity="info">
                Half-day leave applies to one
                scheduled working day.
              </Alert>
            )}

            {fromDate && fromDate < today && (
              <Alert severity="warning">
                Past-date leave is subject to
                the academy's leave policy.
              </Alert>
            )}

            <Alert severity="info">
              Your application will remain pending
              until reviewed by an authorized
              administrator or trainer.
              Approved leave will automatically
              update the applicable attendance
              records.
            </Alert>
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button
            color="inherit"
            disabled={saving}
            onClick={onClose}
          >
            Cancel
          </Button>

          <Button
            type="submit"
            variant="contained"
            disabled={saving}
            startIcon={
              saving
                ? (
                  <CircularProgress
                    size={18}
                    color="inherit"
                  />
                )
                : undefined
            }
          >
            {saving
              ? 'Submitting...'
              : 'Submit Application'}
          </Button>
        </DialogActions>
      </Box>
    </Dialog>
  );
}