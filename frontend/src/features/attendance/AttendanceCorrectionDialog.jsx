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
  Divider,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

import attendanceService
  from '@/services/attendanceService';

import { getErrorMessage } from '@/api/apiClient';

const MARKABLE_STATUSES = [
  { value: 'PRESENT', label: 'Present' },
  { value: 'ABSENT', label: 'Absent' },
  { value: 'LATE', label: 'Late' },
];

export default function AttendanceCorrectionDialog({
  record,
  onClose,
  onSaved,
}) {
  const [status, setStatus] = useState(
    MARKABLE_STATUSES.some(
      (item) => item.value === record.status
    )
      ? record.status
      : ''
  );

  const [remarks, setRemarks] = useState(
    record.remarks ?? ''
  );

  const [changeReason, setChangeReason] =
    useState('');

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const [conflict, setConflict] = useState(false);

  const correctionAllowed =
    record.id != null &&
    record.version != null &&
    record.status !== 'ON_LEAVE' &&
    Number(record.leaveFraction ?? 0) < 1;

  function validate() {
    if (!correctionAllowed) {
      return 'This attendance record cannot be corrected.';
    }

    if (
      !MARKABLE_STATUSES.some(
        (item) => item.value === status
      )
    ) {
      return 'Select a valid attendance status.';
    }

    if (!changeReason.trim()) {
      return 'Correction reason is required.';
    }

    if (changeReason.length > 1000) {
      return 'Correction reason cannot exceed 1000 characters.';
    }

    if (remarks.length > 1000) {
      return 'Remarks cannot exceed 1000 characters.';
    }

    if (
      status === record.status &&
      remarks.trim() === (record.remarks ?? '').trim()
    ) {
      return 'Change the attendance status or remarks before saving.';
    }

    return '';
  }

  async function submit(event) {
    event.preventDefault();

    if (saving || conflict) return;

    const validationError = validate();

    if (validationError) {
      setError(validationError);
      return;
    }

    setSaving(true);
    setError('');

    try {
      const updatedRecord =
        await attendanceService.correctAttendance(
          record.id,
          {
            status,
            remarks: remarks.trim() || null,
            changeReason: changeReason.trim(),
            version: record.version,
          }
        );

      onSaved(
        'Attendance corrected successfully.',
        updatedRecord
      );
    } catch (requestError) {
      if (requestError.response?.status === 409) {
        setConflict(true);

        setError(
          'This record may have changed since it was loaded. ' +
          'Close this dialog and refresh the attendance records before retrying.'
        );
      } else {
        setError(
          getErrorMessage(requestError)
        );
      }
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
      aria-labelledby="attendance-correction-title"
    >
      <Box component="form" onSubmit={submit}>
        <DialogTitle id="attendance-correction-title">
          Correct Attendance
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {error && (
              <Alert severity="error">
                {error}
              </Alert>
            )}

            {!correctionAllowed && (
              <Alert severity="warning">
                This record cannot be manually corrected.
                Approved full-day leave and unrecorded
                attendance must be handled through their
                respective workflows.
              </Alert>
            )}

            <Box
              sx={{
                p: 2,
                bgcolor: 'background.default',
                border: 1,
                borderColor: 'divider',
                borderRadius: 2,
              }}
            >
              <Stack spacing={1}>
                <Typography
                  variant="h6"
                  fontWeight={600}
                >
                  {record.learner?.fullName}
                </Typography>

                <Typography
                  variant="body2"
                  color="text.secondary"
                >
                  Learner Code: {record.learner?.learnerCode}
                </Typography>

                <Typography
                  variant="body2"
                  color="text.secondary"
                >
                  Batch: {record.batch?.batchName}
                </Typography>

                <Typography
                  variant="body2"
                  color="text.secondary"
                >
                  Date: {record.attendanceDate}
                </Typography>

                <Divider sx={{ my: 1 }} />

                <Typography
                  variant="body2"
                  fontWeight={500}
                >
                  Current Attendance Status
                </Typography>

                <AttendanceStatusChip
                  status={record.status}
                  leaveFraction={record.leaveFraction}
                />

                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Marked by: {record.markedByName || '—'}
                </Typography>
              </Stack>
            </Box>

            <TextField
              select
              label="Corrected Attendance Status"
              value={status}
              onChange={(event) =>
                setStatus(event.target.value)
              }
              required
              fullWidth
              disabled={
                saving ||
                conflict ||
                !correctionAllowed
              }
            >
              {MARKABLE_STATUSES.map((item) => (
                <MenuItem
                  key={item.value}
                  value={item.value}
                >
                  {item.label}
                </MenuItem>
              ))}
            </TextField>

            <TextField
              label="Attendance Remarks"
              value={remarks}
              onChange={(event) =>
                setRemarks(event.target.value)
              }
              multiline
              minRows={2}
              fullWidth
              disabled={
                saving ||
                conflict ||
                !correctionAllowed
              }
              helperText={`${remarks.length}/1000 characters`}
              slotProps={{
                htmlInput: {
                  maxLength: 1000,
                },
              }}
            />

            <TextField
              label="Reason for Correction"
              placeholder="Explain why this attendance record needs to be corrected."
              value={changeReason}
              onChange={(event) =>
                setChangeReason(event.target.value)
              }
              multiline
              minRows={3}
              required
              fullWidth
              disabled={
                saving ||
                conflict ||
                !correctionAllowed
              }
              helperText={`${changeReason.length}/1000 characters`}
              slotProps={{
                htmlInput: {
                  maxLength: 1000,
                },
              }}
            />

            {Number(record.leaveFraction) === 0.5 && (
              <Alert severity="info">
                This learner has approved half-day leave.
                The correction applies to attendance;
                the backend preserves the approved leave
                fraction.
              </Alert>
            )}

            <Alert severity="warning">
              Attendance corrections are recorded in
              the audit history. Your permissions and
              the applicable correction window will be
              validated by the backend.
            </Alert>
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button
            onClick={onClose}
            disabled={saving}
            color="inherit"
          >
            {conflict ? 'Close and Refresh' : 'Cancel'}
          </Button>

          <Button
            type="submit"
            variant="contained"
            disabled={
              saving ||
              conflict ||
              !correctionAllowed
            }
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
              ? 'Saving...'
              : 'Save Correction'}
          </Button>
        </DialogActions>
      </Box>
    </Dialog>
  );
}