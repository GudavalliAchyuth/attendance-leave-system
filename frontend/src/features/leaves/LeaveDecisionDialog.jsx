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
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import LeaveStatusChip
  from '@/features/leaves/LeaveStatusChip';

import leaveService
  from '@/services/leaveService';

import { getErrorMessage } from '@/api/apiClient';

export default function LeaveDecisionDialog({
  application,
  decision,
  onClose,
  onSaved,
}) {
  const [remarks, setRemarks] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [conflict, setConflict] = useState(false);

  const approving = decision === 'APPROVED';

  const validDecision =
    ['APPROVED', 'REJECTED'].includes(decision);

  const reviewAllowed =
    validDecision &&
    application.status === 'PENDING' &&
    application.version != null;

  function validate() {
    if (!reviewAllowed) {
      return 'This application cannot be reviewed.';
    }

    if (!approving && !remarks.trim()) {
      return 'Rejection reason is required.';
    }

    if (remarks.length > 1000) {
      return 'Remarks cannot exceed 1000 characters.';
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
      const result = await leaveService.decideLeave(
        application.id,
        {
          decision,
          remarks: remarks.trim() || null,
          version: application.version,
        }
      );

      onSaved(
        approving
          ? 'Leave application approved successfully.'
          : 'Leave application rejected successfully.',
        result
      );
    } catch (requestError) {
      if (requestError.response?.status === 409) {
        setConflict(true);

        setError(
          'The application may have been modified. ' +
          'Close this dialog and refresh before retrying.'
        );
      } else {
        setError(getErrorMessage(requestError));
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
      aria-labelledby="leave-decision-title"
    >
      <Box component="form" onSubmit={submit}>
        <DialogTitle id="leave-decision-title">
          {approving
            ? 'Approve Leave Application'
            : 'Reject Leave Application'}
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {error && (
              <Alert severity="error">
                {error}
              </Alert>
            )}

            {!reviewAllowed && (
              <Alert severity="warning">
                Only pending leave applications
                can be reviewed.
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
                  {application.learner?.fullName}
                </Typography>

                <Typography
                  variant="body2"
                  color="text.secondary"
                >
                  Learner Code:
                  {' '}{application.learner?.learnerCode}
                </Typography>

                <Typography variant="body2">
                  Leave Type:
                  {' '}
                  {application.leaveType === 'HALF_DAY'
                    ? 'Half-day Leave'
                    : 'Full-day Leave'}
                </Typography>

                <Typography variant="body2">
                  Period: {application.fromDate}
                  {' to '}{application.toDate}
                </Typography>

                <Typography variant="body2">
                  Requested Leave Days:
                  {' '}{application.requestedLeaveDays}
                </Typography>

                <LeaveStatusChip
                  status={application.status}
                />

                <Divider />

                <Typography fontWeight={600}>
                  Leave Reason
                </Typography>

                <Typography
                  variant="body2"
                  sx={{
                    whiteSpace: 'pre-wrap',
                    overflowWrap: 'anywhere',
                  }}
                >
                  {application.reason}
                </Typography>
              </Stack>
            </Box>

            <TextField
              label={
                approving
                  ? 'Approval Remarks (Optional)'
                  : 'Rejection Reason'
              }
              value={remarks}
              required={!approving}
              fullWidth
              multiline
              minRows={3}
              disabled={
                saving ||
                conflict ||
                !reviewAllowed
              }
              onChange={(event) =>
                setRemarks(event.target.value)
              }
              helperText={`${remarks.length}/1000 characters`}
              slotProps={{
                htmlInput: {
                  maxLength: 1000,
                },
              }}
            />

            {approving ? (
              <Alert severity="info">
                Approval will automatically
                synchronize the applicable attendance
                records with the approved leave.
              </Alert>
            ) : (
              <Alert severity="warning">
                Rejected leave will not count as
                approved leave. Attendance must be
                recorded according to the normal rules.
              </Alert>
            )}

            <Alert severity="warning">
              This decision will be recorded with
              your reviewer identity and timestamp.
              It cannot be changed through this dialog.
            </Alert>
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button
            color="inherit"
            disabled={saving}
            onClick={onClose}
          >
            {conflict ? 'Close and Refresh' : 'Cancel'}
          </Button>

          <Button
            type="submit"
            variant="contained"
            color={approving ? 'success' : 'error'}
            disabled={
              saving ||
              conflict ||
              !reviewAllowed ||
              (!approving && !remarks.trim())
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
              ? 'Processing...'
              : approving
                ? 'Confirm Approval'
                : 'Confirm Rejection'}
          </Button>
        </DialogActions>
      </Box>
    </Dialog>
  );
}