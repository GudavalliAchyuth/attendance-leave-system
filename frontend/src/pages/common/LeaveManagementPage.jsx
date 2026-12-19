import { useEffect, useState } from 'react';

import {
  Alert,
  Button,
  Card,
  CardContent,
  MenuItem,
  Snackbar,
  Stack,
  TextField,
} from '@mui/material';

import { RefreshOutlined } from '@mui/icons-material';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';

import LeaveApplicationsTable
  from '@/features/leaves/LeaveApplicationsTable';

import LeaveDetailsDialog
  from '@/features/leaves/LeaveDetailsDialog';

import LeaveDecisionDialog
  from '@/features/leaves/LeaveDecisionDialog';

import leaveService from '@/services/leaveService';
import dashboardService from '@/services/dashboardService';

import { getErrorMessage } from '@/api/apiClient';

export default function LeaveManagementPage() {
  const { user } = useAuth();
  const role = user?.role;
  const isAdmin = role === 'ADMIN';

  const [applications, setApplications] = useState([]);
  const [status, setStatus] = useState('PENDING');

  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  const [batch, setBatch] = useState('');
  const [learner, setLearner] = useState('');
  const [filters, setFilters] = useState({
    status: 'PENDING',
  });

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filterError, setFilterError] = useState('');

  const [reloadKey, setReloadKey] = useState(0);

  const [trainerApprovalEnabled, setTrainerApprovalEnabled] =
    useState(false);

  const [policyLoading, setPolicyLoading] =
    useState(false);

  const [policyError, setPolicyError] = useState('');

  const [selectedApplication, setSelectedApplication] =
    useState(null);

  const [review, setReview] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  const canReview =
    isAdmin ||
    (
      role === 'TRAINER' &&
      trainerApprovalEnabled &&
      !policyLoading &&
      !policyError
    );

  useEffect(() => {
    if (role !== 'TRAINER') return;

    const controller = new AbortController();

    async function loadPolicy() {
      setPolicyLoading(true);
      setPolicyError('');
      setTrainerApprovalEnabled(false);

      try {
        const result =
          await dashboardService.getTrainerDashboard({
            signal: controller.signal,
          });

        if (!controller.signal.aborted) {
          setTrainerApprovalEnabled(
            result.leaveApprovalEnabled === true
          );
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setPolicyError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setPolicyLoading(false);
        }
      }
    }

    loadPolicy();

    return () => controller.abort();
  }, [role, reloadKey]);

  useEffect(() => {
    if (!['ADMIN', 'TRAINER'].includes(role)) {
      return;
    }

    const controller = new AbortController();

    async function loadApplications() {
      setLoading(true);
      setError('');
      setApplications([]);

      const params = { page, size };

      if (filters.status) {
        params.status = filters.status;
      }

      if (isAdmin) {
        if (filters.batch) params.batch = filters.batch;
        if (filters.learner) params.learner = filters.learner;
        if (filters.fromDate) {
          params.fromDate = filters.fromDate;
        }

        if (filters.toDate) {
          params.toDate = filters.toDate;
        }
      }

      try {
        const result =
          await leaveService.getApplications(
            params,
            { signal: controller.signal }
          );

        if (controller.signal.aborted) return;

        const count = result.totalElements ?? 0;

        setTotal(count);

        const lastPage = Math.max(
          0,
          Math.ceil(count / size) - 1
        );

        if (page > lastPage) {
          setPage(lastPage);
          return;
        }

        setApplications(result.content ?? []);
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(getErrorMessage(requestError));
          setTotal(0);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadApplications();

    return () => controller.abort();
  }, [
    role,
    isAdmin,
    filters,
    page,
    size,
    reloadKey,
  ]);

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  function applyFilters(event) {
    event.preventDefault();
    setFilterError('');

    if (isAdmin) {
      if (Boolean(fromDate) !== Boolean(toDate)) {
        setFilterError(
          'Provide both dates or leave both empty.'
        );
        return;
      }

      if (fromDate && toDate && fromDate > toDate) {
        setFilterError(
          'From date cannot be after to date.'
        );
        return;
      }
    }

    setPage(0);

    setFilters({
      status,
      batch: isAdmin ? batch.trim() : '',
      learner: isAdmin ? learner.trim() : '',
      fromDate: isAdmin ? fromDate : '',
      toDate: isAdmin ? toDate : '',
    });
  }

  function clearFilters() {
    setStatus('');
    setFromDate('');
    setBatch('');
    setLearner('');
    setToDate('');
    setFilterError('');
    setPage(0);

    setFilters({
      status: '',
      fromDate: '',
      toDate: '',
    });
  }

  function openDecision(application, decision) {
    if (
      !canReview ||
      application.status !== 'PENDING'
    ) {
      return;
    }

    setReview({ application, decision });
  }

  function closeDecision() {
    setReview(null);
    refresh();
  }

  function handleDecisionSaved(message) {
    setReview(null);
    setSuccessMessage(message);
    refresh();
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Leave Management"
        description={
          isAdmin
            ? 'Review and manage learner leave applications across the academy.'
            : 'View leave applications from your assigned learners.'
        }
        actions={
          <Button
            variant="outlined"
            startIcon={<RefreshOutlined />}
            disabled={loading || policyLoading}
            onClick={refresh}
          >
            Refresh
          </Button>
        }
      />

      {role === 'TRAINER' && !policyLoading && (
        <Alert
          severity={canReview ? 'success' : 'info'}
        >
          {canReview
            ? 'Trainer leave approval is enabled.'
            : 'Leave review actions are currently unavailable. You can view applications permitted by your role.'}
        </Alert>
      )}

      {policyError && (
        <Alert severity="warning">
          Unable to load the trainer approval policy.
          {' '}{policyError}
        </Alert>
      )}

      <Card>
        <CardContent>
          <Stack
            component="form"
            spacing={2}
            onSubmit={applyFilters}
          >
            {isAdmin && (
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField fullWidth label="Batch name or code" value={batch}
                  helperText="Matches assignments during the leave period"
                  slotProps={{ htmlInput: { maxLength: 120 } }}
                  onChange={(event) => setBatch(event.target.value)} />
                <TextField fullWidth label="Learner name or code" value={learner}
                  slotProps={{ htmlInput: { maxLength: 120 } }}
                  onChange={(event) => setLearner(event.target.value)} />
              </Stack>
            )}
            {filterError && (
              <Alert severity="error">
                {filterError}
              </Alert>
            )}

            <Stack
              direction={{ xs: 'column', md: 'row' }}
              spacing={2}
            >
              <TextField
                select
                fullWidth
                label="Leave Status"
                value={status}
                onChange={(event) =>
                  setStatus(event.target.value)
                }
              >
                <MenuItem value="">
                  All Statuses
                </MenuItem>

                <MenuItem value="PENDING">
                  Pending
                </MenuItem>

                <MenuItem value="APPROVED">
                  Approved
                </MenuItem>

                <MenuItem value="REJECTED">
                  Rejected
                </MenuItem>

                <MenuItem value="CANCELLED">
                  Cancelled
                </MenuItem>
              </TextField>

              {isAdmin && (
                <>
                  <TextField
                    type="date"
                    label="From Date"
                    value={fromDate}
                    fullWidth
                    onChange={(event) =>
                      setFromDate(event.target.value)
                    }
                    slotProps={{
                      inputLabel: { shrink: true },
                    }}
                  />

                  <TextField
                    type="date"
                    label="To Date"
                    value={toDate}
                    fullWidth
                    onChange={(event) =>
                      setToDate(event.target.value)
                    }
                    slotProps={{
                      inputLabel: { shrink: true },
                      htmlInput: {
                        min: fromDate || undefined,
                      },
                    }}
                  />
                </>
              )}

              <Button
                type="submit"
                variant="contained"
                sx={{ whiteSpace: 'nowrap' }}
              >
                Apply Filters
              </Button>

              <Button onClick={clearFilters}>
                Clear
              </Button>
            </Stack>
          </Stack>
        </CardContent>
      </Card>

      <LeaveApplicationsTable
        applications={applications}
        role={role}
        canReview={canReview}
        loading={loading}
        error={error}
        page={page}
        size={size}
        total={total}
        onPageChange={setPage}
        onSizeChange={(value) => {
          setSize(value);
          setPage(0);
        }}
        onView={setSelectedApplication}
        onDecision={openDecision}
      />

      {selectedApplication && (
        <LeaveDetailsDialog
          application={selectedApplication}
          onClose={() =>
            setSelectedApplication(null)
          }
        />
      )}

      {review && (
        <LeaveDecisionDialog
          key={`${review.application.id}-${review.decision}`}
          application={review.application}
          decision={review.decision}
          onClose={closeDecision}
          onSaved={handleDecisionSaved}
        />
      )}

      <Snackbar
        open={Boolean(successMessage)}
        autoHideDuration={5000}
        onClose={() => setSuccessMessage('')}
        anchorOrigin={{
          vertical: 'bottom',
          horizontal: 'right',
        }}
      >
        <Alert
          severity="success"
          variant="filled"
          onClose={() => setSuccessMessage('')}
        >
          {successMessage}
        </Alert>
      </Snackbar>
    </Stack>
  );
}