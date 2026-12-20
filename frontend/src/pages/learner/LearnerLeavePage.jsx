import { useEffect, useState } from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Snackbar,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  AddOutlined,
  RefreshOutlined,
  EventAvailableOutlined,
  AccessTimeOutlined,
  CalendarMonthOutlined,
  CheckCircleOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import PageHeader from '@/components/common/PageHeader';
import KpiCard from '@/components/common/KpiCard';
import ConfirmDialog from '@/components/common/ConfirmDialog';

import LeaveApplicationDialog
  from '@/features/leaves/LeaveApplicationDialog';

import LeaveApplicationsTable
  from '@/features/leaves/LeaveApplicationsTable';

import LeaveDetailsDialog
  from '@/features/leaves/LeaveDetailsDialog';

import leaveService from '@/services/leaveService';

import { getErrorMessage } from '@/api/apiClient';

export default function LearnerLeavePage() {
  const today = dayjs().format('YYYY-MM-DD');

  const yearStart = dayjs()
    .startOf('year')
    .format('YYYY-MM-DD');

  const yearEnd = dayjs()
    .endOf('year')
    .format('YYYY-MM-DD');

  const [applications, setApplications] = useState([]);

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [balance, setBalance] = useState(null);
  const [balanceLoading, setBalanceLoading] = useState(true);
  const [balanceError, setBalanceError] = useState('');

  const [fromDate, setFromDate] = useState(yearStart);
  const [toDate, setToDate] = useState(yearEnd);

  const [balancePeriod, setBalancePeriod] = useState({
    fromDate: yearStart,
    toDate: yearEnd,
  });

  const [periodError, setPeriodError] = useState('');

  const [applicationOpen, setApplicationOpen] =
    useState(false);

  const [selectedApplication, setSelectedApplication] =
    useState(null);

  const [cancelTarget, setCancelTarget] =
    useState(null);

  const [cancelling, setCancelling] = useState(false);
  const [cancelError, setCancelError] = useState('');

  const [reloadKey, setReloadKey] = useState(0);
  const [successMessage, setSuccessMessage] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadApplications() {
      setLoading(true);
      setError('');
      setApplications([]);

      try {
        const result =
          await leaveService.getOwnApplications(
            { page, size },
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
  }, [page, size, reloadKey]);

  useEffect(() => {
    const controller = new AbortController();

    async function loadBalance() {
      setBalanceLoading(true);
      setBalanceError('');
      setBalance(null);

      try {
        const result =
          await leaveService.getOwnBalance(
            balancePeriod.fromDate,
            balancePeriod.toDate,
            { signal: controller.signal }
          );

        if (!controller.signal.aborted) {
          setBalance(result);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setBalanceError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setBalanceLoading(false);
        }
      }
    }

    loadBalance();

    return () => controller.abort();
  }, [balancePeriod, reloadKey]);

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  function applyBalancePeriod(event) {
    event.preventDefault();
    setPeriodError('');

    if (!fromDate || !toDate) {
      setPeriodError('Both dates are required.');
      return;
    }

    if (fromDate > toDate) {
      setPeriodError(
        'From date cannot be after to date.'
      );
      return;
    }

    if (
      dayjs(toDate).diff(dayjs(fromDate), 'day') + 1
      > 366
    ) {
      setPeriodError(
        'Select a period of 366 days or less.'
      );
      return;
    }

    setBalancePeriod({ fromDate, toDate });
  }

  function handleApplicationSaved(message) {
    setApplicationOpen(false);
    setSuccessMessage(message);
    setPage(0);
    refresh();
  }

  function requestCancellation(application) {
    if (
      application.status !== 'PENDING' ||
      !application.cancellable
    ) {
      return;
    }

    setCancelError('');
    setCancelTarget(application);
  }

  async function cancelApplication() {
    if (!cancelTarget || cancelling) return;

    setCancelling(true);
    setCancelError('');

    try {
      await leaveService.cancelLeave(
        cancelTarget.id
      );

      setCancelTarget(null);

      setSuccessMessage(
        'Leave application cancelled successfully.'
      );

      refresh();
    } catch (requestError) {
      setCancelError(
        getErrorMessage(requestError)
      );
    } finally {
      setCancelling(false);
    }
  }

  const metrics = [
    {
      title: 'Approved Leave Days',
      value: balance?.totalApprovedLeave,
      icon: EventAvailableOutlined,
      color: '#16a34a',
    },
    {
      title: 'Pending Leave Days',
      value: balance?.totalPendingLeave,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'Approved Full-day Leave',
      value: balance?.approvedFullDayLeave,
      icon: CalendarMonthOutlined,
      color: '#2563eb',
    },
    {
      title: 'Approved Half-day Leave',
      value: balance?.approvedHalfDayLeave,
      icon: CalendarMonthOutlined,
      color: '#0284c7',
    },
    {
      title: 'Approved Applications',
      value: balance?.approvedApplications,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Pending Applications',
      value: balance?.pendingApplications,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
  ];

  return (
    <Stack spacing={3}>
      <PageHeader
        title="My Leave Applications"
        description="Apply for leave, track approval decisions and manage your pending applications."
        actions={
          <Stack
            direction="row"
            spacing={1}
            useFlexGap
            flexWrap="wrap"
            sx={{ '& > button': { flexShrink: 0, whiteSpace: 'nowrap' } }}
          >
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              disabled={loading || balanceLoading}
              onClick={refresh}
            >
              Refresh
            </Button>

            <Button
              variant="contained"
              startIcon={<AddOutlined />}
              onClick={() =>
                setApplicationOpen(true)
              }
            >
              Apply for Leave
            </Button>
          </Stack>
        }
      />

      <Card>
        <CardContent>
          <Stack
            component="form"
            spacing={2}
            onSubmit={applyBalancePeriod}
          >
            <Typography variant="h6">
              Leave Summary Period
            </Typography>

            {periodError && (
              <Alert severity="error">
                {periodError}
              </Alert>
            )}

            <Stack
              useFlexGap
              spacing={2}
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: 'minmax(0, 1fr)',
                  sm: 'repeat(2, minmax(0, 1fr))',
                  lg: 'repeat(2, minmax(0, 1fr)) auto auto',
                },
                '& > *': { minWidth: 0 },
              }}
            >
              <TextField
                type="date"
                label="From Date"
                value={fromDate}
                fullWidth
                required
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
                required
                onChange={(event) =>
                  setToDate(event.target.value)
                }
                slotProps={{
                  inputLabel: { shrink: true },
                  htmlInput: { min: fromDate },
                }}
              />

              <Button
                type="submit"
                variant="contained"
                sx={{ whiteSpace: 'nowrap' }}
              >
                Apply Period
              </Button>

              <Button
                onClick={() => {
                  setFromDate(yearStart);
                  setToDate(today);
                  setPeriodError('');

                  setBalancePeriod({
                    fromDate: yearStart,
                    toDate: today,
                  });
                }}
                sx={{ whiteSpace: 'nowrap' }}
              >
                Year to Date
              </Button>
            </Stack>
          </Stack>
        </CardContent>
      </Card>

      {balanceError && (
        <Alert severity="error">
          {balanceError}
        </Alert>
      )}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'repeat(2, minmax(0, 1fr))',
            md: 'repeat(3, minmax(0, 1fr))',
            xl: 'repeat(6, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        {metrics.map((metric) => (
          <KpiCard
            key={metric.title}
            {...metric}
            loading={balanceLoading}
          />
        ))}
      </Box>

      <Alert severity="info">
        Leave totals represent approved and pending
        leave for the selected summary period.
        They are not a remaining leave entitlement.
        Your application history below includes all
        submitted applications.
      </Alert>

      <LeaveApplicationsTable
        applications={applications}
        role="LEARNER"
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
        onCancel={requestCancellation}
      />

      {applicationOpen && (
        <LeaveApplicationDialog
          onClose={() =>
            setApplicationOpen(false)
          }
          onSaved={handleApplicationSaved}
        />
      )}

      {selectedApplication && (
        <LeaveDetailsDialog
          application={selectedApplication}
          onClose={() =>
            setSelectedApplication(null)
          }
        />
      )}

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel Leave Application?"
        message={
          `Cancel leave application #${cancelTarget?.id ?? ''} ` +
          `for ${cancelTarget?.fromDate ?? ''} to ` +
          `${cancelTarget?.toDate ?? ''}? ` +
          'This action cannot be undone.'
        }
        confirmLabel="Cancel Application"
        cancelLabel="Keep Application"
        confirmColor="error"
        loading={cancelling}
        error={cancelError}
        onConfirm={cancelApplication}
        onClose={() => {
          if (!cancelling) {
            setCancelTarget(null);
            setCancelError('');
            refresh();
          }
        }}
      />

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