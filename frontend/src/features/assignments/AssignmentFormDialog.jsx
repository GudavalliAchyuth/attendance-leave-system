import { useEffect, useState } from 'react';

import {
  Alert,
  Autocomplete,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import dayjs from 'dayjs';

import accountService from '@/services/accountService';
import assignmentService from '@/services/assignmentService';
import { getErrorMessage } from '@/api/apiClient';

export default function AssignmentFormDialog({
  mode = 'assign',
  role = 'LEARNER',
  batch,
  batches = [],
  assignment = null,
  onClose,
  onSaved,
}) {
  const isLearner = role === 'LEARNER';
  const roleName = isLearner ? 'Learner' : 'Trainer';

  const today = dayjs().format('YYYY-MM-DD');
  const tomorrow = dayjs()
    .add(1, 'day')
    .format('YYYY-MM-DD');

  const [accounts, setAccounts] = useState([]);
  const [accountSearch, setAccountSearch] = useState('');
  const [selectedAccount, setSelectedAccount] = useState(null);

  const [targetBatch, setTargetBatch] = useState(null);

  const [assignedFrom, setAssignedFrom] = useState(
    batch.startDate > today
      ? batch.startDate
      : today
  );

  const [assignedTo, setAssignedTo] = useState(
    mode === 'end'
      ? (
          assignment?.assignedFrom > today
            ? assignment.assignedFrom
            : today
        )
      : batch.endDate || ''
  );

  const [transferDate, setTransferDate] = useState(tomorrow);

  const [loadingAccounts, setLoadingAccounts] = useState(false);
  const [accountError, setAccountError] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (mode !== 'assign') return;

    const controller = new AbortController();

    const timer = setTimeout(async () => {
      setLoadingAccounts(true);
      setAccountError('');

      try {
        const result = await accountService.getAccounts(
          role,
          {
            keyword: accountSearch.trim(),
            active: true,
            page: 0,
            size: 100,
          },
          {
            signal: controller.signal,
          }
        );

        if (!controller.signal.aborted) {
          setAccounts(result.content ?? []);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setAccountError(getErrorMessage(requestError));
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoadingAccounts(false);
        }
      }
    }, 350);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [role, mode, accountSearch]);

  function getAccountLabel(account) {
    const code = isLearner
      ? account.learnerCode
      : account.trainerCode;

    return `${account.user?.fullName || ''} (${code || ''})`;
  }

  function validate() {
    if (mode === 'assign') {
      if (!selectedAccount) {
        return `Select a ${roleName.toLowerCase()}.`;
      }

      if (batch.status !== 'ACTIVE') {
        return 'Assignments require an active batch.';
      }

      if (!assignedFrom) {
        return 'Assignment start date is required.';
      }

      if (assignedFrom < batch.startDate) {
        return 'Assignment cannot start before the batch.';
      }

      if (batch.endDate && !assignedTo) {
        return 'Assignment end date is required.';
      }

      if (assignedTo && assignedTo < assignedFrom) {
        return 'End date cannot precede start date.';
      }

      if (
        batch.endDate &&
        (
          assignedFrom > batch.endDate ||
          assignedTo > batch.endDate
        )
      ) {
        return 'Assignment must be within the batch schedule.';
      }
    }

    if (mode === 'transfer') {
      if (!targetBatch) {
        return 'Select a target batch.';
      }

      if (!transferDate || transferDate <= today) {
        return 'Transfer date must be a future date.';
      }

      if (
        transferDate < targetBatch.startDate ||
        (
          targetBatch.endDate &&
          transferDate > targetBatch.endDate
        )
      ) {
        return 'Transfer date must be within the target batch schedule.';
      }
    }

    if (mode === 'end') {
      if (!assignedTo) {
        return 'Assignment end date is required.';
      }

      if (
        assignedTo < today ||
        assignedTo < assignment.assignedFrom
      ) {
        return 'End date cannot be before today or the assignment start date.';
      }

      if (
        assignment.assignedTo &&
        assignedTo > assignment.assignedTo
      ) {
        return 'End date cannot extend the existing assignment.';
      }

      if (
        batch.endDate &&
        assignedTo > batch.endDate
      ) {
        return 'End date cannot exceed the batch end date.';
      }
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
      if (mode === 'assign') {
        const payload = {
          batchId: batch.id,
          assignedFrom,
          assignedTo: assignedTo || null,
        };

        if (isLearner) {
          await assignmentService.assignLearner({
            ...payload,
            learnerId: selectedAccount.id,
          });
        } else {
          await assignmentService.assignTrainer({
            ...payload,
            trainerId: selectedAccount.id,
          });
        }

        onSaved(`${roleName} assigned successfully.`);
      }

      if (mode === 'transfer') {
        await assignmentService.transferLearner(
          assignment.learner.id,
          targetBatch.id,
          transferDate
        );

        onSaved('Learner transferred successfully.');
      }

      if (mode === 'end') {
        if (isLearner) {
          await assignmentService.endLearnerAssignment(
            assignment.id,
            assignedTo
          );
        } else {
          await assignmentService.endTrainerAssignment(
            assignment.id,
            assignedTo
          );
        }

        onSaved('Assignment end date updated successfully.');
      }
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  }

  const title =
    mode === 'transfer'
      ? 'Transfer Learner'
      : mode === 'end'
        ? `End ${roleName} Assignment`
        : `Assign ${roleName}`;

  const person = isLearner
    ? assignment?.learner
    : assignment?.trainer;

  return (
    <Dialog
      open
      fullWidth
      maxWidth="sm"
      disableEscapeKeyDown={saving}
      onClose={() => !saving && onClose()}
      aria-labelledby="assignment-form-title"
    >
      <form noValidate onSubmit={submit}>
        <DialogTitle id="assignment-form-title">
          {title}
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {error && (
              <Alert severity="error">{error}</Alert>
            )}

            <Alert severity="info">
              Batch: {batch.batchName} ({batch.batchCode})
            </Alert>

            {mode === 'assign' && (
              <>
                <Autocomplete
                  options={accounts}
                  value={selectedAccount}
                  loading={loadingAccounts}
                  disabled={saving}
                  filterOptions={(options) => options}
                  getOptionLabel={getAccountLabel}
                  isOptionEqualToValue={(a, b) => a.id === b.id}
                  onChange={(_, value) =>
                    setSelectedAccount(value)
                  }
                  onInputChange={(_, value, reason) => {
                    if (reason === 'input' || reason === 'clear') {
                      setAccountSearch(value);
                    }
                  }}
                  renderInput={(params) => (
                    <TextField
                      {...params}
                      label={`Search and select ${roleName}`}
                      required
                      helperText="Search by name, email or account code."
                    />
                  )}
                />

                {accountError && (
                  <Alert severity="error">
                    {accountError}
                  </Alert>
                )}

                <TextField
                  label="Assignment Start Date"
                  type="date"
                  value={assignedFrom}
                  onChange={(event) =>
                    setAssignedFrom(event.target.value)
                  }
                  required
                  disabled={saving}
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: {
                      min: batch.startDate,
                      max: batch.endDate || undefined,
                    },
                  }}
                />

                <TextField
                  label="Assignment End Date"
                  type="date"
                  value={assignedTo}
                  onChange={(event) =>
                    setAssignedTo(event.target.value)
                  }
                  required={Boolean(batch.endDate)}
                  disabled={saving}
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: {
                      min: assignedFrom,
                      max: batch.endDate || undefined,
                    },
                  }}
                />

                <Alert severity="info">
                  The backend checks account eligibility,
                  overlapping assignments and trainer policies.
                </Alert>
              </>
            )}

            {mode !== 'assign' && (
              <Typography fontWeight={600}>
                {roleName}: {person?.fullName}
              </Typography>
            )}

            {mode === 'transfer' && (
              <>
                <Autocomplete
                  options={batches.filter(
                    (item) =>
                      item.id !== batch.id &&
                      item.status === 'ACTIVE'
                  )}
                  value={targetBatch}
                  disabled={saving}
                  getOptionLabel={(item) =>
                    `${item.batchName} (${item.batchCode})`
                  }
                  isOptionEqualToValue={(a, b) => a.id === b.id}
                  onChange={(_, value) =>
                    setTargetBatch(value)
                  }
                  renderInput={(params) => (
                    <TextField
                      {...params}
                      label="Target Batch"
                      required
                    />
                  )}
                />

                <TextField
                  label="Transfer Effective Date"
                  type="date"
                  value={transferDate}
                  onChange={(event) =>
                    setTransferDate(event.target.value)
                  }
                  required
                  disabled={saving}
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: { min: tomorrow },
                  }}
                />

                <Alert severity="warning">
                  The previous assignment ends one day
                  before the transfer date. Historical
                  attendance records are preserved.
                </Alert>
              </>
            )}

            {mode === 'end' && (
              <>
                <TextField
                  label="Last Assigned Date"
                  type="date"
                  value={assignedTo}
                  onChange={(event) =>
                    setAssignedTo(event.target.value)
                  }
                  required
                  disabled={saving}
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: {
                      min:
                        assignment.assignedFrom > today
                          ? assignment.assignedFrom
                          : today,
                      max:
                        assignment.assignedTo ||
                        batch.endDate ||
                        undefined,
                    },
                  }}
                />

                <Alert severity="warning">
                  This assignment remains valid through
                  the selected date. Existing records
                  will not be deleted.
                </Alert>
              </>
            )}
          </Stack>
        </DialogContent>

        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button
            onClick={onClose}
            disabled={saving}
            color="inherit"
          >
            Cancel
          </Button>

          <Button
            type="submit"
            variant="contained"
            color={mode === 'end' ? 'error' : 'primary'}
            disabled={saving}
            startIcon={
              saving
                ? <CircularProgress size={18} color="inherit" />
                : undefined
            }
          >
            {saving ? 'Processing...' : title}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}