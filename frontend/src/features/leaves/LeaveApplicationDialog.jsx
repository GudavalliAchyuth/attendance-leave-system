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
import LeaveDates from './LeaveDates';
import useCalendar from './useCalendar';
import { summarize } from './leaveDays';

import leaveService
  from '@/services/leaveService';

import { getErrorMessage } from '@/api/apiClient';

export default function LeaveApplicationDialog({
  onClose,
  onSaved,
}) {
  const [leaveType, setLeaveType] =
    useState('FULL_DAY');

  const [fromDate, setFromDate] =
    useState('');

  const [toDate, setToDate] =
    useState('');

  const [file, setFile] = useState(null);
  const [reason, setReason] = useState('');

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const [version, setVersion] = useState(0);
  const half = leaveType === 'HALF_DAY';
  const preview = useCalendar(fromDate, toDate, version, Boolean(fromDate && toDate));
  const summary = summarize(preview?.data, fromDate, toDate, half);
  const ready = Boolean(summary?.days);

  function retry() {
    setVersion(previous => previous + 1);
  }

  function changeLeaveType(value) {
    setError('');
    setLeaveType(value);
    if (value === 'HALF_DAY') setToDate(fromDate);
  }

  function choose(part, date) {
    setError('');
    if (part === 'start') setFromDate(date);
    setToDate(date);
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

    if (saving || !ready) return;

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
      retry();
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
      <Box component="form" onSubmit={submit}
        sx={{ display: 'flex', flexDirection: 'column', minHeight: 0 }}>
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

            <LeaveDates key={leaveType} half={half} start={fromDate} end={toDate}
              disabled={saving} onChoose={choose} version={version} retry={retry} />

            <Box role="status" aria-live="polite" sx={{ p: 2, border: 1, borderColor: 'divider',
              borderRadius: 2, bgcolor: 'background.default' }}>
              <Typography variant="subtitle2">Leave Duration</Typography>
              {preview?.failed ? (
                <Alert severity="error" action={<Button onClick={retry}>Retry</Button>}>
                  Unable to check the selected dates.
                </Alert>
              ) : summary?.issue ? (
                <Typography variant="body2" color={fromDate ? 'error.main' : 'text.secondary'}>
                  {summary.date && dayjs(summary.date).format('D MMM YYYY') + ' · '}{summary.issue}
                </Typography>
              ) : ready ? (
                <>
                  <Typography variant="h6" color="primary.main">
                    {half ? 'Half a day' : summary.days === 1 ? '1 working day' : summary.days + ' working days'}
                  </Typography>
                  {summary.skipped.length > 0 && (
                    <Typography variant="body2" color="text.secondary">
                      Excluded dates · {summary.skipped.slice(0, 5).map(([d]) => dayjs(d).format('D MMM')).join(', ')}
                      {summary.skipped.length > 5 && ' and ' + (summary.skipped.length - 5) + ' more'}
                    </Typography>
                  )}
                </>
              ) : <Typography variant="body2">Checking dates…</Typography>}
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

            <Typography variant="body2" color="text.secondary">
              Your trainer or administrator will review your request. Approved leave updates your attendance.
            </Typography>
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
            disabled={saving || !ready}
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
