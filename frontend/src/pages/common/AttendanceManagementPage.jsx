import { useSearchParams } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { Tabs, Tab } from '@mui/material';

import AttendanceHistory
  from '@/features/attendance/AttendanceHistory';
import {
  Alert,
  Autocomplete,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Snackbar,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  RefreshOutlined,
  GroupsOutlined,
  CheckCircleOutlined,
  CancelOutlined,
  AccessTimeOutlined,
  EventAvailableOutlined,
  PendingOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';
import KpiCard from '@/components/common/KpiCard';
import ConfirmDialog from '@/components/common/ConfirmDialog';

import DailyAttendanceTable
  from '@/features/attendance/DailyAttendanceTable';

import AttendanceCorrectionDialog
  from '@/features/attendance/AttendanceCorrectionDialog';

import attendanceService
  from '@/services/attendanceService';

import { accountService } from '@/services/accountService';
import batchService from '@/services/batchService';

import apiClient, {
  unwrapResponse,
  getErrorMessage,
} from '@/api/apiClient';

async function loadAvailableBatches(role, signal) {
  if (role === 'TRAINER') {
    const response = await apiClient.get(
      '/batches/me',
      { signal }
    );

    return unwrapResponse(response);
  }

  if (role !== 'ADMIN') {
    throw new Error(
      'Attendance management access is restricted.'
    );
  }

  const batches = [];
  let page = 0;

  while (true) {
    const result = await batchService.getBatches(
      {
        page,
        size: 100,
      },
      { signal }
    );

    batches.push(...(result.content ?? []));

    page += 1;

    if (
      page >= (result.totalPages ?? 1) ||
      !result.content?.length
    ) {
      return batches;
    }
  }
}

function LearnerHistoryLookup() {
  const label = (item) => (item.user?.fullName ?? 'Learner') + ' · ' + item.learnerCode;
  const [query, setQuery] = useState('');
  const [learner, setLearner] = useState(null);
  const [matches, setMatches] = useState([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const keyword = query.trim();
    if (!keyword || learner) return;
    const controller = new AbortController();
    const { signal } = controller;
    const timer = window.setTimeout(async () => {
      try {
        const result = await accountService.getAccounts(
          'LEARNER', { keyword, page: 0, size: 20 }, { signal }
        );
        if (!signal.aborted) setMatches(result.content ?? []);
      } catch (reason) {
        if (!signal.aborted) setError(getErrorMessage(reason));
      } finally {
        if (!signal.aborted) setLoading(false);
      }
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [query, learner]);

  return (
    <Stack spacing={2}>
      <Card>
        <CardContent>
          <Autocomplete
            value={learner}
            inputValue={learner ? label(learner) : query}
            options={learner ? [learner] : matches}
            loading={loading}
            filterOptions={(items) => items}
            getOptionKey={(item) => item.id}
            getOptionLabel={label}
            noOptionsText={query.trim() ? 'No learners found' : 'Type a name or learner code'}
            clearOnBlur={false}
            onChange={(_, next) => {
              setLearner(next);
              setQuery('');
              setMatches([]);
              setLoading(false);
              setError('');
            }}
            onInputChange={(_, value, reason) => {
              if (reason !== 'input') return;
              setLearner(null);
              setQuery(value);
              setMatches([]);
              setLoading(Boolean(value.trim()));
              setError('');
            }}
            renderInput={(props) => (
              <TextField {...props} label="Find a learner" error={Boolean(error)}
                helperText={error || 'Search by name or unique learner code. Narrow your search if more than 20 learners match.'} />
            )}
          />
        </CardContent>
      </Card>
      {learner && <AttendanceHistory key={learner.id} mode="learner" learnerId={learner.id} />}
    </Stack>
  );
}

export default function AttendanceManagementPage() {
  const { user } = useAuth();
  const role = user?.role;
  const [params, setParams] = useSearchParams();
  const requestedId = role === 'TRAINER' ? params.get('batchId') : null;
  const [activeTab, setActiveTab] = useState(0);

  const today = dayjs().format('YYYY-MM-DD');

  const [batches, setBatches] = useState([]);
  const [batchId, setBatchId] = useState(null);

  const [date, setDate] = useState(today);

  const [batchLoading, setBatchLoading] = useState(true);
  const [batchError, setBatchError] = useState('');

  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [drafts, setDrafts] = useState({});
  const [reloadKey, setReloadKey] = useState(0);

  const [pendingEntries, setPendingEntries] =
    useState(null);

  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState('');

  const [correction, setCorrection] = useState(null);

  const [successMessage, setSuccessMessage] =
    useState('');

  const selectedBatch = batches.find(
    (batch) => batch.id === batchId
  ) ?? null;

  const hasDrafts = Object.values(drafts).some(
    (draft) =>
      Boolean(draft.status || draft.remarks?.trim())
  );

  useEffect(() => {
    if (!role) return;

    const controller = new AbortController();

    async function loadBatches() {
      setBatchLoading(true);
      setBatchError('');

      try {
        const result = await loadAvailableBatches(
          role,
          controller.signal
        );

        if (controller.signal.aborted) return;

        setBatches(result ?? []);
        const requested = result?.find((item) => String(item.id) === requestedId);
        if (requestedId && !requested) {
          setBatchError('This batch is unavailable for your account today. Choose an assigned batch.');
        }

        setBatchId((previous) => {
          if (requestedId) return requested?.id ?? null;
          if (
            result?.some(
              (batch) => batch.id === previous
            )
          ) {
            return previous;
          }

          return result?.length === 1
            ? result[0].id
            : null;
        });
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setBatchError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setBatchLoading(false);
        }
      }
    }

    loadBatches();

    return () => controller.abort();
  }, [role, reloadKey, requestedId]);

  useEffect(() => {
    const controller = new AbortController();

    async function loadAttendance() {
      setOverview(null);
      setDrafts({});
      setError('');

      if (
      activeTab !== 0 ||
      !batchId ||
      !date ||
      !role
      ) {
      setLoading(false);
      return;
      }

      setLoading(true);

      try {
        const result =
          await attendanceService.getDailyOverview(
            role,
            batchId,
            date,
            {
              signal: controller.signal,
            }
          );

        if (!controller.signal.aborted) {
          setOverview(result);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadAttendance();

    return () => controller.abort();
  }, [role, batchId, date, reloadKey, activeTab]);

  useEffect(() => {
    if (!hasDrafts) return;

    function preventAccidentalExit(event) {
      event.preventDefault();
      event.returnValue = '';
    }

    window.addEventListener(
      'beforeunload',
      preventAccidentalExit
    );

    return () =>
      window.removeEventListener(
        'beforeunload',
        preventAccidentalExit
      );
  }, [hasDrafts]);

  function confirmDiscardDrafts() {
    return (
      !hasDrafts ||
      window.confirm(
        'Unsaved attendance selections will be discarded. Continue?'
      )
    );
  }

  function refresh(force = false) {
    if (!force && !confirmDiscardDrafts()) {
      return;
    }

    setDrafts({});
    setReloadKey((previous) => previous + 1);
  }

  function changeBatch(batch) {
    if (!confirmDiscardDrafts()) return;

    setDrafts({});
    setOverview(null);
    setBatchId(batch?.id ?? null);
    if (requestedId) {
      const next = new URLSearchParams(params);
      if (batch) next.set('batchId', String(batch.id));
      else next.delete('batchId');
      setParams(next, { replace: true });
    }
  }

  function changeDate(value) {
    if (value && value > today) return;

    if (!confirmDiscardDrafts()) return;

    setDrafts({});
    setOverview(null);
    setDate(value);
  }

  function requestSave(entries) {
    if (
      saving ||
      !overview?.markingAllowed ||
      !entries.length
    ) {
      return;
    }

    if (entries.length > 1000) {
      setError(
        'A maximum of 1000 attendance entries can be saved at once.'
      );
      return;
    }

    setSaveError('');
    setPendingEntries(entries);
  }

  async function saveAttendance() {
    if (
      saving ||
      !pendingEntries?.length ||
      !overview?.markingAllowed
    ) {
      return;
    }

    setSaving(true);
    setSaveError('');

    try {
      const result =
        await attendanceService.markBulkAttendance(
          batchId,
          date,
          pendingEntries
        );

      setSuccessMessage(
        `Attendance saved. ` +
        `${result.createdCount ?? 0} created, ` +
        `${result.updatedCount ?? 0} updated, ` +
        `${result.unchangedCount ?? 0} unchanged.`
      );

      setPendingEntries(null);
      setDrafts({});
      refresh(true);
    } catch (requestError) {
      setSaveError(
        getErrorMessage(requestError)
      );
    } finally {
      setSaving(false);
    }
  }

  function openCorrection(record) {
    if (!confirmDiscardDrafts()) return;

    setDrafts({});
    setCorrection(record);
  }

  function closeCorrection() {
    setCorrection(null);
    refresh(true);
  }

  function handleCorrectionSaved(message) {
    setCorrection(null);
    setSuccessMessage(message);
    refresh(true);
  }

  const markingAllowed = Boolean(
    overview?.markingAllowed &&
    overview?.workingDay &&
    !overview?.holiday &&
    date <= today
  );

  const correctionAllowed = Boolean(
    overview?.workingDay &&
    !overview?.holiday &&
    date <= today
  );

  const kpis = [
    {
      title: 'Total Learners',
      value: overview?.totalLearners,
      icon: GroupsOutlined,
      color: '#2563eb',
    },
    {
      title: 'Present',
      value: overview?.presentCount,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Absent',
      value: overview?.absentCount,
      icon: CancelOutlined,
      color: '#dc2626',
    },
    {
      title: 'Late',
      value: overview?.lateCount,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'On Leave',
      value: overview?.onLeaveCount,
      icon: EventAvailableOutlined,
      color: '#0284c7',
    },
    {
      title: 'Pending',
      value: overview?.pendingCount,
      icon: PendingOutlined,
      color: '#64748b',
    },
  ];
  function handleTabChange(_, newTab) {
    if (saving || !confirmDiscardDrafts()) {
      return;
    }

    setDrafts({});
    setActiveTab(newTab);

    if (newTab === 0) {
      refresh(true);
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Attendance Management"
        description="Mark daily attendance or search past records."
        actions={activeTab === 0 && (
          <Button
            variant="outlined"
            startIcon={<RefreshOutlined />}
            disabled={
              loading ||
              batchLoading ||
              saving
            }
            onClick={() => refresh()}
          >
            Refresh
          </Button>
        )}
      />

      {activeTab < 2 && batchError && (
        <Alert severity="error">
          {batchError}
        </Alert>
      )}

      <Card>
        <Tabs
          value={activeTab}
          onChange={handleTabChange}
          variant="scrollable"
          scrollButtons="auto"
          aria-label="Attendance management sections"
        >
          <Tab label="Daily Attendance" />
          <Tab label="Batch history" />
          {role === 'ADMIN' && <Tab label="By learner" />}
          {role === 'ADMIN' && <Tab label="All batches" />}
        </Tabs>
      </Card>

      {role === 'ADMIN' && activeTab === 2 && <LearnerHistoryLookup />}
      {role === 'ADMIN' && activeTab === 3 && <AttendanceHistory mode="academy" />}

      {activeTab < 2 && (
        <Card>
        <CardContent>
          <Stack
            useFlexGap
            spacing={2}
            sx={{
              display: 'grid',
              gridTemplateColumns: activeTab === 1 ? 'minmax(0, 1fr)' : {
                xs: 'minmax(0, 1fr)',
                sm: 'minmax(0, 1fr) auto',
                lg: 'minmax(0, 1fr) minmax(200px, 240px) auto',
              },
              alignItems: 'start',
            }}
          >
            <Autocomplete
              sx={{ minWidth: 0, gridColumn: { xs: '1 / -1', lg: 'auto' } }}
              fullWidth
              options={batches}
              value={selectedBatch}
              loading={batchLoading}
              disabled={saving}
              getOptionLabel={(batch) =>
                `${batch.batchName} (${batch.batchCode})`
              }
              isOptionEqualToValue={(a, b) =>
                a.id === b.id
              }
              onChange={(_, batch) =>
                changeBatch(batch)
              }
              renderInput={(params) => (
                <TextField
                  {...params}
                  label="Select Batch"
                  helperText={selectedBatch
                    ? `${selectedBatch.batchCode} · ${selectedBatch.batchName}`
                    : undefined}
                  sx={{ '& .MuiFormHelperText-root': { overflowWrap: 'anywhere' } }}
                />
              )}
            />

            {activeTab === 0 && <TextField
              type="date"
              label="Attendance Date"
              value={date}
              disabled={saving}
              onChange={(event) =>
                changeDate(event.target.value)
              }
              slotProps={{
                inputLabel: {
                  shrink: true,
                },
                htmlInput: {
                  max: today,
                },
              }}
              sx={{
                minWidth: 0,
              }}
            />}

            {activeTab === 0 && <Button
              variant="outlined"
              sx={{ minHeight: 56 }}
              disabled={saving || date === today}
              onClick={() => changeDate(today)}
            >
              Today
            </Button>}
          </Stack>
        </CardContent>
      </Card>
      )}

      {activeTab === 1 && batchId && (
        <AttendanceHistory
          key={`history-${batchId}-${reloadKey}`}
          mode="batch"
          batchId={batchId}
        />
      )}

      {activeTab < 2 && !batchId && (
        <Alert severity="info">
          Select a batch to manage attendance.
        </Alert>
      )}

      {activeTab === 0 && batchId && !date && (
        <Alert severity="info">
          Select an attendance date.
        </Alert>
      )}

      {activeTab === 0 && error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={() => refresh()}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {activeTab === 0 && loading && (
        <Box
          sx={{
            textAlign: 'center',
            py: 6,
          }}
        >
          <CircularProgress size={30} />

          <Typography
            color="text.secondary"
            sx={{ mt: 2 }}
          >
            Loading attendance...
          </Typography>
        </Box>
      )}

      {activeTab === 0 && !loading && overview && (
        <>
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
            {kpis.map((kpi) => (
              <KpiCard
                key={kpi.title}
                {...kpi}
              />
            ))}
          </Box>

          {overview.holiday ? (
            <Alert severity="info">
              The selected date is a holiday.
              Attendance marking is unavailable.
            </Alert>
          ) : !overview.workingDay ? (
            <Alert severity="info">
              The selected date is not a scheduled
              working day.
            </Alert>
          ) : !markingAllowed ? (
            <Alert severity="warning">
              New attendance marking is unavailable
              for the selected batch and date.
            </Alert>
          ) : (
            <Alert severity="success">
              Attendance marking is available for
              {' '}{overview.attendanceDate}.
            </Alert>
          )}

          {overview.halfDayLeaveCount > 0 && (
            <Alert severity="info">
              {overview.halfDayLeaveCount}
              {' '}learner(s) have approved half-day leave.
              The backend accounts for the approved
              leave fraction.
            </Alert>
          )}

          {hasDrafts && (
            <Alert severity="warning">
              You have unsaved attendance selections.
              Save them before leaving this page.
            </Alert>
          )}

          <DailyAttendanceTable
            key={`${batchId}-${date}`}
            records={overview.attendance ?? []}
            markingAllowed={markingAllowed}
            correctionAllowed={correctionAllowed}
            drafts={drafts}
            onDraftsChange={setDrafts}
            onSave={requestSave}
            onCorrect={openCorrection}
            saving={saving}
          />
        </>
      )}

      <ConfirmDialog
        open={Boolean(pendingEntries)}
        title="Save Attendance?"
        message={
          `Save attendance for ` +
          `${pendingEntries?.length ?? 0} learner(s) ` +
          `in ${selectedBatch?.batchName ?? 'this batch'} ` +
          `on ${date}?`
        }
        confirmLabel="Save Attendance"
        confirmColor="primary"
        loading={saving}
        error={saveError}
        onClose={() => {
          if (!saving) {
            setPendingEntries(null);
            setSaveError('');
          }
        }}
        onConfirm={saveAttendance}
      />

      {correction && (
        <AttendanceCorrectionDialog
          key={`${correction.id}-${correction.version}`}
          record={correction}
          onClose={closeCorrection}
          onSaved={handleCorrectionSaved}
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
