import { useEffect, useState } from 'react';

import {
  Alert,
  Autocomplete,
  Box,
  Button,
  Card,
  CardContent,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  AssessmentOutlined,
  RestartAltOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import reportService from '@/services/reportService';
import batchService from '@/services/batchService';
import accountService from '@/services/accountService';

import { getErrorMessage } from '@/api/apiClient';

const REPORT_TYPES = {
  ADMIN: [
    { value: 'DAILY', label: 'Daily Attendance' },
    { value: 'MONTHLY', label: 'Monthly Attendance' },
    { value: 'BATCH', label: 'Batch-wise Report' },
    { value: 'INDIVIDUAL', label: 'Individual Report' },
  ],

  TRAINER: [
    { value: 'DAILY', label: 'Daily Attendance' },
    { value: 'MONTHLY', label: 'Monthly Attendance' },
    { value: 'BATCH', label: 'Batch-wise Report' },
  ],

  LEARNER: [
    { value: 'INDIVIDUAL', label: 'My Attendance Report' },
  ],
};

async function loadAdminBatches(signal) {
  const batches = [];

  let page = 0;
  let totalPages;

  do {
    const result = await batchService.getBatches(
      {
        page,
        size: 100,
      },
      { signal }
    );

    batches.push(...(result.content ?? []));

    totalPages = result.totalPages ?? 1;

    page += 1;
  } while (page < totalPages);

  return batches;
}

function isValidDate(value) {
  return (
    /^\d{4}-\d{2}-\d{2}$/.test(value) &&
    dayjs(value).isValid() &&
    dayjs(value).format('YYYY-MM-DD') === value
  );
}

export default function ReportFilters({
  role,
  learnerId = null,
  onApply,
  loading = false,
}) {
  const today = dayjs().format('YYYY-MM-DD');

  const monthStart = dayjs()
    .startOf('month')
    .format('YYYY-MM-DD');

  const currentMonth = dayjs().format('YYYY-MM');

  const availableTypes = REPORT_TYPES[role] ?? [];

  const defaultType =
    role === 'LEARNER'
      ? 'INDIVIDUAL'
      : 'DAILY';

  const [reportType, setReportType] =
    useState(defaultType);

  const [date, setDate] = useState(today);

  const [month, setMonth] =
    useState(currentMonth);

  const trainerMonth = role === 'TRAINER' && reportType === 'MONTHLY' ? month : null;

  const [fromDate, setFromDate] =
    useState(monthStart);

  const [toDate, setToDate] =
    useState(today);

  const [batches, setBatches] = useState([]);

  const [selectedBatch, setSelectedBatch] =
    useState(null);

  const [selectedLearner, setSelectedLearner] =
    useState(null);

  const [learnerOptions, setLearnerOptions] =
    useState([]);

  const [learnerSearch, setLearnerSearch] =
    useState('');

  const [batchLoading, setBatchLoading] =
    useState(false);

  const [learnerLoading, setLearnerLoading] =
    useState(false);

  const [batchError, setBatchError] =
    useState('');

  const [learnerError, setLearnerError] =
    useState('');

  const [validationError, setValidationError] =
    useState('');

  const [reloadKey, setReloadKey] =
    useState(0);

  useEffect(() => {
    if (role === 'LEARNER') return;

    const controller = new AbortController();

    async function loadBatches() {
      setBatches([]);
      setBatchLoading(true);
      setBatchError('');

      try {
        const result =
          role === 'ADMIN'
            ? await loadAdminBatches(
                controller.signal
              )
            : trainerMonth !== null
              ? trainerMonth
                ? await reportService.getTrainerMonthlyBatches(trainerMonth, controller.signal)
                : []
              : await batchService.getMyBatches({ signal: controller.signal });

        if (!controller.signal.aborted) {
          setBatches(result ?? []);
        }
      } catch (error) {
        if (!controller.signal.aborted) {
          setBatchError(getErrorMessage(error));
        }
      } finally {
        if (!controller.signal.aborted) {
          setBatchLoading(false);
        }
      }
    }

    loadBatches();

    return () => controller.abort();
  }, [role, reloadKey, trainerMonth]);

  useEffect(() => {
    if (
      role !== 'ADMIN' ||
      reportType !== 'INDIVIDUAL'
    ) {
      return;
    }

    const controller = new AbortController();

    const timer = setTimeout(async () => {
      setLearnerLoading(true);
      setLearnerError('');

      try {
        const result =
          await accountService.getLearners(
            {
              keyword: learnerSearch.trim(),
              page: 0,
              size: 50,
            },
            {
              signal: controller.signal,
            }
          );

        if (!controller.signal.aborted) {
          setLearnerOptions(
            result.content ?? []
          );
        }
      } catch (error) {
        if (!controller.signal.aborted) {
          setLearnerError(
            getErrorMessage(error)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setLearnerLoading(false);
        }
      }
    }, 350);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [role, reportType, learnerSearch, reloadKey]);

  function changeReportType(value) {
    setReportType(value);
    setSelectedBatch(null);
    setSelectedLearner(null);
    setLearnerSearch('');
    setValidationError('');
  }

  function resetFilters() {
    setReportType(defaultType);
    setDate(today);
    setMonth(currentMonth);
    setFromDate(monthStart);
    setToDate(today);
    setSelectedBatch(null);
    setSelectedLearner(null);
    setLearnerSearch('');
    setValidationError('');
  }

  function handleSubmit(event) {
    event.preventDefault();

    setValidationError('');

    if (
      !availableTypes.some(
        (type) => type.value === reportType
      )
    ) {
      setValidationError(
        'This report is not available for your role.'
      );

      return;
    }

    let start = fromDate;
    let end = toDate;

    if (reportType === 'DAILY') {
      start = date;
      end = date;
    }

    if (reportType === 'MONTHLY') {
      if (
        !/^\d{4}-(0[1-9]|1[0-2])$/.test(month) ||
        month > currentMonth
      ) {
        setValidationError(
          'Select a valid current or previous month.'
        );

        return;
      }

      start = dayjs(`${month}-01`)
        .startOf('month')
        .format('YYYY-MM-DD');

      end = dayjs(`${month}-01`)
        .endOf('month')
        .format('YYYY-MM-DD');
    }

    if (
      !isValidDate(start) ||
      !isValidDate(end)
    ) {
      setValidationError(
        'Select valid report dates.'
      );

      return;
    }

    if (start > end) {
      setValidationError(
        'End date cannot be before start date.'
      );

      return;
    }

    if (
      start > today ||
      (
        reportType !== 'MONTHLY' &&
        end > today
      )
    ) {
      setValidationError(
        'Future attendance dates are not allowed.'
      );

      return;
    }

    if (
      dayjs(end).diff(dayjs(start), 'day') > 365
    ) {
      setValidationError(
        'Report period cannot exceed 366 days.'
      );

      return;
    }

    const requiresBatch =
      reportType === 'BATCH' ||
      (
        role === 'TRAINER' &&
        reportType !== 'INDIVIDUAL'
      );

    if (trainerMonth && (batchLoading || batchError ||
        !batches.some(batch => batch.id === selectedBatch?.id))) {
      setValidationError('Choose a batch assigned to you in the selected month.');
      return;
    }

    if (requiresBatch && !selectedBatch) {
      setValidationError(
        'Please select a batch.'
      );

      return;
    }

    if (
      role === 'ADMIN' &&
      reportType === 'INDIVIDUAL' &&
      !selectedLearner
    ) {
      setValidationError(
        'Please select a learner.'
      );

      return;
    }

    const filters = {
      fromDate: start,
      toDate: end,
    };

    if (
      reportType !== 'INDIVIDUAL' &&
      selectedBatch
    ) {
      filters.batchId = selectedBatch.id;
    }

    if (reportType === 'INDIVIDUAL') {
      const targetLearnerId =
        role === 'LEARNER'
          ? learnerId
          : selectedLearner?.id;

      if (targetLearnerId != null) {
        filters.learnerId = targetLearnerId;
      }
    }

    onApply({
      reportType,
      filters,
    });
  }

  const showBatch =
    reportType !== 'INDIVIDUAL' &&
    role !== 'LEARNER';

  const showLearner =
    reportType === 'INDIVIDUAL' &&
    role === 'ADMIN';

  const showDateRange =
    reportType === 'BATCH' ||
    reportType === 'INDIVIDUAL';

  const batchRequired =
    role === 'TRAINER' ||
    reportType === 'BATCH';

  return (
    <Card>
      <CardContent>
        <Stack
          component="form"
          spacing={3}
          onSubmit={handleSubmit}
        >
          <Typography
            variant="h6"
            fontWeight={600}
          >
            Report Filters
          </Typography>

          {validationError && (
            <Alert severity="error">
              {validationError}
            </Alert>
          )}

          {showBatch && batchError && (
            <Alert
              severity="error"
              action={
                <Button
                  color="inherit"
                  onClick={() =>
                    setReloadKey((value) => value + 1)
                  }
                >
                  Retry
                </Button>
              }
            >
              {batchError}
            </Alert>
          )}

          {showLearner && learnerError && (
            <Alert
              severity="error"
              action={
                <Button
                  color="inherit"
                  onClick={() =>
                    setReloadKey((value) => value + 1)
                  }
                >
                  Retry
                </Button>
              }
            >
              {learnerError}
            </Alert>
          )}

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: {
                xs: '1fr',
                md: 'repeat(2, minmax(0, 1fr))',
                xl: 'repeat(3, minmax(0, 1fr))',
              },
              gap: 2,
            }}
          >
            <TextField
              select
              fullWidth
              label="Report Type"
              value={reportType}
              disabled={loading}
              onChange={(event) =>
                changeReportType(event.target.value)
              }
            >
              {availableTypes.map((type) => (
                <MenuItem
                  key={type.value}
                  value={type.value}
                >
                  {type.label}
                </MenuItem>
              ))}
            </TextField>

            {reportType === 'MONTHLY' && (
              <TextField
                fullWidth
                required
                type="month"
                label="Report Month"
                value={month}
                disabled={loading}
                onChange={(event) => {
                  if (role === 'TRAINER') {
                    setSelectedBatch(null);
                    setBatches([]);
                  }
                  setMonth(event.target.value);
                  setValidationError('');
                }}
                slotProps={{
                  inputLabel: { shrink: true },
                  htmlInput: { max: currentMonth },
                }}
              />
            )}

            {showBatch && (
              <Autocomplete
                options={batches}
                value={selectedBatch}
                loading={batchLoading}
                disabled={loading || batchLoading || trainerMonth === ''}
                noOptionsText={trainerMonth ? 'No matching batch for this month' : 'No matches'}
                getOptionLabel={(batch) =>
                  `${batch.batchCode} - ${batch.batchName}`
                }
                isOptionEqualToValue={
                  (option, value) =>
                    option.id === value.id
                }
                onChange={(_, value) =>
                  setSelectedBatch(value)
                }
                renderInput={(params) => (
                  <TextField
                    {...params}
                    label={
                      batchRequired
                        ? 'Select Batch'
                        : 'Batch (Optional)'
                    }
                    helperText={
                      trainerMonth !== null
                        ? 'Only batches assigned to you in this month are listed.'
                        : batchRequired
                          ? 'Select an available batch'
                          : 'Leave empty for all batches'
                    }
                  />
                )}
              />
            )}

            {showLearner && (
              <Autocomplete
                options={learnerOptions}
                value={selectedLearner}
                loading={learnerLoading}
                disabled={loading}
                filterOptions={(options) => options}
                getOptionLabel={(learner) =>
                  `${learner.learnerCode} - ` +
                  `${learner.user?.fullName ?? ''}`
                }
                isOptionEqualToValue={
                  (option, value) =>
                    option.id === value.id
                }
                onChange={(_, value) =>
                  setSelectedLearner(value)
                }
                onInputChange={(_, value, reason) => {
                  if (
                    reason === 'input' ||
                    reason === 'clear'
                  ) {
                    setLearnerSearch(value);
                  }
                }}
                renderInput={(params) => (
                  <TextField
                    {...params}
                    label="Select Learner"
                    helperText="Search by name or learner code"
                  />
                )}
              />
            )}

            {reportType === 'DAILY' && (
              <TextField
                fullWidth
                required
                type="date"
                label="Report Date"
                value={date}
                disabled={loading}
                onChange={(event) =>
                  setDate(event.target.value)
                }
                slotProps={{
                  inputLabel: { shrink: true },
                  htmlInput: { max: today },
                }}
              />
            )}



            {showDateRange && (
              <>
                <TextField
                  fullWidth
                  required
                  type="date"
                  label="From Date"
                  value={fromDate}
                  disabled={loading}
                  onChange={(event) =>
                    setFromDate(event.target.value)
                  }
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: { max: today },
                  }}
                />

                <TextField
                  fullWidth
                  required
                  type="date"
                  label="To Date"
                  value={toDate}
                  disabled={loading}
                  onChange={(event) =>
                    setToDate(event.target.value)
                  }
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: {
                      min: fromDate,
                      max: today,
                    },
                  }}
                />
              </>
            )}
          </Box>

          {trainerMonth && !batchLoading && !batchError && !batches.length && (
            <Alert severity="info">
              No batch assignments found for this month. Choose another month.
            </Alert>
          )}

          {reportType === 'MONTHLY' &&
            month === currentMonth && (
              <Alert severity="info">
                The current month's attendance report
                includes attendance calculated up to
                the current date.
              </Alert>
            )}

          <Stack
            direction="row"
            spacing={2}
            useFlexGap
            flexWrap="wrap"
          >
            <Button
              type="submit"
              variant="contained"
              startIcon={<AssessmentOutlined />}
              disabled={
                loading ||
                (trainerMonth !== null && (!selectedBatch || Boolean(batchError))) ||
                (showBatch && batchLoading)
              }
            >
              {loading
                ? 'Generating...'
                : 'Generate Report'}
            </Button>

            <Button
              type="button"
              variant="outlined"
              startIcon={<RestartAltOutlined />}
              disabled={loading}
              onClick={resetFilters}
            >
              Reset Filters
            </Button>
          </Stack>
        </Stack>
      </CardContent>
    </Card>
  );
}
