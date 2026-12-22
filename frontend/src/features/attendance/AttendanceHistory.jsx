import { useEffect, useState } from 'react';

import {
  Alert,
  Button,
  Card,
  CardContent,
  LinearProgress,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';

import dayjs from 'dayjs';

import AttendanceSummary
  from '@/features/attendance/AttendanceSummary';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

import attendanceService
  from '@/services/attendanceService';

import { getErrorMessage } from '@/api/apiClient';

export default function AttendanceHistory({
  mode = 'own',
  batchId,
  learnerId,
}) {
  const today = dayjs().format('YYYY-MM-DD');

  const monthStart = dayjs()
    .startOf('month')
    .format('YYYY-MM-DD');

  const [fromDate, setFromDate] =
    useState(monthStart);

  const [toDate, setToDate] = useState(today);
  const [status, setStatus] = useState('');
  const [keyword, setKeyword] = useState('');
  const [period, setPeriod] = useState('month');
  const searchable = mode === 'batch' || mode === 'academy';

  const [filters, setFilters] = useState({
    fromDate: monthStart,
    toDate: today,
    status: '', keyword: '',
  });

  const [records, setRecords] = useState([]);
  const [summary, setSummary] = useState(null);

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [validationError, setValidationError] =
    useState('');

  const [reloadKey, setReloadKey] = useState(0);

  const available =
    mode === 'academy' ||
    mode === 'own' ||
    (mode === 'batch' && Boolean(batchId)) ||
    (mode === 'learner' && Boolean(learnerId));

  useEffect(() => {
    const controller = new AbortController();

    async function loadHistory() {
      if (!available) {
        setLoading(false);
        return;
      }

      setLoading(true);
      setError('');
      setRecords([]);

      const params = {
        fromDate: filters.fromDate,
        toDate: filters.toDate,
        page,
        size,
      };

      if (filters.status) params.status = filters.status;
      if (filters.keyword) params.keyword = filters.keyword;

      const config = {
        signal: controller.signal,
      };

      try {
        let result;

        if (mode === 'academy') {
          result = await attendanceService.getAcademyHistory(params, config);
        } else if (mode === 'batch') {
          result =
            await attendanceService.getBatchHistory(
              batchId,
              params,
              config
            );
        } else if (mode === 'learner') {
          result =
            await attendanceService.getLearnerHistory(
              learnerId,
              params,
              config
            );
        } else {
          result =
            await attendanceService.getOwnHistory(
              params,
              config
            );
        }

        if (!controller.signal.aborted) {
          const historyPage = result.records ?? result;
          setRecords(historyPage.content ?? []);
          setTotal(historyPage.totalElements ?? 0);
        }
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

    loadHistory();

    return () => controller.abort();
  }, [
    available,
    mode,
    batchId,
    learnerId,
    filters,
    page,
    size,
    reloadKey,
  ]);

  const [summaryLoading, setSummaryLoading] =
    useState(true);

  const [summaryError, setSummaryError] =
    useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadSummary() {
      setSummary(null);
      setSummaryError('');

      if (!available || mode === 'academy') {
        setSummaryLoading(false);
        return;
      }

      setSummaryLoading(true);

      const config = {
        signal: controller.signal,
      };

      try {
        let result;

        if (mode === 'batch') {
          result =
            await attendanceService.getBatchSummary(
              batchId,
              filters.fromDate,
              filters.toDate,
              config
            );
        } else if (mode === 'learner') {
          result =
            await attendanceService.getLearnerSummary(
              learnerId,
              filters.fromDate,
              filters.toDate,
              config
            );
        } else {
          result =
            await attendanceService.getOwnSummary(
              filters.fromDate,
              filters.toDate,
              config
            );
        }

        if (!controller.signal.aborted) {
          setSummary(result);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setSummaryError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setSummaryLoading(false);
        }
      }
    }

    loadSummary();

    return () => controller.abort();
  }, [
    available,
    mode,
    batchId,
    learnerId,
    filters.fromDate,
    filters.toDate,
    reloadKey,
  ]);

  function chooseMonth(month) {
    if (!month) {
      setFromDate('');
      setToDate('');
      return;
    }
    const first = month + '-01';
    const last = dayjs(first).endOf('month').format('YYYY-MM-DD');
    setFromDate(first);
    setToDate(last > today ? today : last);
  }

  function changePeriod(next) {
    setValidationError('');
    setPeriod(next);
    if (next === 'month') chooseMonth((fromDate || today).slice(0, 7));
    if (next === 'day') {
      setFromDate(fromDate || today);
      setToDate(fromDate || today);
    }
  }

  function resetFilters() {
    setKeyword('');
    setStatus('');
    setPeriod('month');
    setFromDate(monthStart);
    setToDate(today);
    setValidationError('');
    setPage(0);
    setFilters({ fromDate: monthStart, toDate: today, status: '', keyword: '' });
  }

  function applyFilters(event) {
    event.preventDefault();
    setValidationError('');

    if (!fromDate || !toDate) {
      setValidationError(
        'Both dates are required.'
      );
      return;
    }

    if (fromDate > toDate) {
      setValidationError(
        'Start date cannot be after end date.'
      );
      return;
    }

    if (toDate > today) {
      setValidationError(
        'Future attendance dates are not allowed.'
      );
      return;
    }

    if (
      dayjs(toDate).diff(
        dayjs(fromDate),
        'day'
      ) + 1 > 366
    ) {
      setValidationError(
        'Select a period of 366 days or less.'
      );
      return;
    }

    setPage(0);

    setFilters({
      fromDate,
      toDate,
      status,
      keyword: searchable ? keyword.trim() : '',
    });
  }

  if (!available) {
    return (
      <Alert severity="info">
        Select a batch or learner to view
        attendance history.
      </Alert>
    );
  }

  return (
    <Stack spacing={3}>
      <Card>
        <CardContent>
          <Stack
            component="form"
            spacing={2}
            onSubmit={applyFilters}
          >
            <Typography variant="h6">
              Attendance History
            </Typography>

            {validationError && (
              <Alert severity="error">
                {validationError}
              </Alert>
            )}

            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField select fullWidth label="Period" value={period}
                onChange={(event) => changePeriod(event.target.value)}>
                <MenuItem value="day">Single day</MenuItem>
                <MenuItem value="month">Month and year</MenuItem>
                <MenuItem value="range">Date range</MenuItem>
              </TextField>
              {period === 'month' ? (
                <TextField type="month" label="Month and year" fullWidth required
                  value={fromDate.slice(0, 7)} onChange={(event) => chooseMonth(event.target.value)}
                  slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: today.slice(0, 7) } }} />
              ) : (
                <TextField type="date" label={period === 'day' ? 'Date' : 'From date'}
                  fullWidth required value={fromDate}
                  onChange={(event) => {
                    setFromDate(event.target.value);
                    if (period === 'day') setToDate(event.target.value);
                  }}
                  slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: today } }} />
              )}
              {period === 'range' && (
                <TextField type="date" label="To date" fullWidth required value={toDate}
                  onChange={(event) => setToDate(event.target.value)}
                  slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: fromDate, max: today } }} />
              )}
            </Stack>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              {searchable && (
                <TextField fullWidth label="Learner name or code" value={keyword}
                  slotProps={{ htmlInput: { maxLength: 100 } }}
                  onChange={(event) => setKeyword(event.target.value)} />
              )}
              <TextField select fullWidth label="Attendance status" value={status || 'ALL'}
                onChange={(event) => setStatus(event.target.value === 'ALL' ? '' : event.target.value)}>
                  <MenuItem value="ALL">
                    All Statuses
                  </MenuItem>

                  {[
                    'PRESENT',
                    'ABSENT',
                    'LATE',
                    'ON_LEAVE',
                    'PENDING',
                  ].map((item) => (
                    <MenuItem
                      key={item}
                      value={item}
                    >
                      {item.replaceAll('_', ' ')}
                    </MenuItem>
                  ))}
              </TextField>
            </Stack>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
              <Button
                type="submit"
                variant="contained"
                sx={{ whiteSpace: 'nowrap' }}
              >
                Apply filters
              </Button>
              <Button type="button" onClick={resetFilters}>Reset filters</Button>

              <Button
                variant="outlined"
                onClick={() =>
                  setReloadKey((previous) =>
                    previous + 1
                  )
                }
              >
                Refresh
              </Button>
            </Stack>
          </Stack>
        </CardContent>
      </Card>

      {summaryError && (
        <Alert severity="error">
          {summaryError}
        </Alert>
      )}

      {mode !== 'academy' && (
        <AttendanceSummary summary={summary} loading={summaryLoading} />
      )}

      {mode !== 'academy' && (filters.status || filters.keyword) && (
        <Alert severity="info">
          Search and status narrow the records below. The summary covers the full selected period.
        </Alert>
      )}

      <Card>
        <CardContent>
          <Typography variant="h6">
            Attendance records {loading || error ? '' : '(' + total + ')'}
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
            {filters.fromDate === filters.toDate ? filters.fromDate : filters.fromDate + ' to ' + filters.toDate}
            {filters.status && ' · ' + filters.status.replaceAll('_', ' ')}
            {filters.keyword && ' · ' + filters.keyword}
          </Typography>
        </CardContent>

        {loading && <LinearProgress />}

        {error && (
          <Alert severity="error" sx={{ m: 2 }}>
            {error}
          </Alert>
        )}

        <TableContainer className="adaptive-list width-980">
          <Table sx={{ minWidth: 850 }}>
            <TableHead>
              <TableRow>
                <TableCell>Date</TableCell>

                {mode !== 'own' && (
                  <TableCell>Learner</TableCell>
                )}

                <TableCell>Batch</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Leave Fraction</TableCell>
                <TableCell>Marked By</TableCell>
                <TableCell>Remarks</TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {records.map((record) => (
                <TableRow
                  key={
                    record.id ??
                    `${record.learner?.id}-${record.attendanceDate}`
                  }
                  hover
                >
                  <TableCell data-label="Date">
                    {record.attendanceDate}
                  </TableCell>

                  {mode !== 'own' && (
                    <TableCell data-label="Learner">
                      <Typography fontWeight={600}>
                        {record.learner?.fullName}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        {record.learner?.learnerCode}
                      </Typography>
                    </TableCell>
                  )}

                  <TableCell data-label="Batch">
                    {record.batch?.batchName || '—'}
                  </TableCell>

                  <TableCell data-label="Status">
                    <AttendanceStatusChip
                      status={record.status}
                      leaveFraction={record.leaveFraction}
                    />
                  </TableCell>

                  <TableCell data-label="Leave Fraction">
                    {record.leaveFraction ?? 0}
                  </TableCell>

                  <TableCell data-label="Marked By">
                    {record.markedByName || '—'}
                  </TableCell>

                  <TableCell data-label="Remarks"
                    sx={{
                      maxWidth: 250,
                      overflowWrap: 'anywhere',
                    }}
                  >
                    {record.remarks || '—'}
                  </TableCell>
                </TableRow>
              ))}

              {!loading && !records.length && (
                <TableRow>
                  <TableCell
                    colSpan={mode === 'own' ? 6 : 7}
                    align="center"
                    sx={{ py: 5 }}
                  >
                    {error
                      ? 'Attendance could not be loaded.'
                      : 'No attendance records found.'}
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>

        <TablePagination
          component="div"
          count={total}
          page={page}
          rowsPerPage={size}
          rowsPerPageOptions={[10, 20, 50, 100]}
          onPageChange={(_, value) =>
            setPage(value)
          }
          onRowsPerPageChange={(event) => {
            setSize(Number(event.target.value));
            setPage(0);
          }}
        />
      </Card>
    </Stack>
  );
}
