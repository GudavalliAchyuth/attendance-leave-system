import { useEffect, useState } from 'react';

import {
  Alert,
  Autocomplete,
  Box,
  Button,
  Card,
  CardContent,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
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

import PageHeader from '@/components/common/PageHeader';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

import attendanceService
  from '@/services/attendanceService';

import batchService from '@/services/batchService';
import accountService from '@/services/accountService';

import { getErrorMessage } from '@/api/apiClient';

export default function AttendanceAuditPage() {
  const today = dayjs().format('YYYY-MM-DD');

  const [scope, setScope] = useState('batch');
  const [resourceId, setResourceId] = useState('');

  const [selectedResource, setSelectedResource] =
    useState(null);

  const [resourceOptions, setResourceOptions] =
    useState([]);

  const [resourceSearch, setResourceSearch] =
    useState('');

  const [resourceLoading, setResourceLoading] =
    useState(false);

  const [resourceError, setResourceError] =
    useState('');

  const [fromDate, setFromDate] = useState(
    dayjs().startOf('month').format('YYYY-MM-DD')
  );

  const [toDate, setToDate] = useState(today);

  const [filters, setFilters] = useState(null);

  const [records, setRecords] = useState([]);
  const [selectedRecord, setSelectedRecord] =
    useState(null);

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [validationError, setValidationError] =
    useState('');

  useEffect(() => {
    if (scope === 'attendance') return;

    const controller = new AbortController();

    const timer = setTimeout(async () => {
      setResourceLoading(true);
      setResourceError('');
      setResourceOptions([]);

      try {
        const params = {
          page: 0,
          size: 50,
          ...(resourceSearch.trim()
            ? { keyword: resourceSearch.trim() }
            : {}),
        };

        const config = {
          signal: controller.signal,
        };

        const result =
          scope === 'batch'
            ? await batchService.getBatches(
                params,
                config
              )
            : await accountService.getAccounts(
                'LEARNER',
                params,
                config
              );

        if (controller.signal.aborted) return;

        const options = (result.content ?? []).map(
          (item) => ({
            id: item.id,
            label:
              scope === 'batch'
                ? `${item.batchCode} - ${item.batchName}`
                : `${item.learnerCode} - ${item.user?.fullName ?? item.fullName ?? ''}`,
          })
        );

        setResourceOptions(options);
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setResourceError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setResourceLoading(false);
        }
      }
    }, 350);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [scope, resourceSearch]);

  useEffect(() => {
    if (!filters) return;

    const controller = new AbortController();

    async function loadAudit() {
      setLoading(true);
      setError('');
      setRecords([]);

      const params = { page, size };

      const config = {
        signal: controller.signal,
      };

      try {
        let result;

        if (filters.scope === 'batch') {
          result =
            await attendanceService.getBatchAudit(
              filters.id,
              {
                ...params,
                fromDate: filters.fromDate,
                toDate: filters.toDate,
              },
              config
            );
        } else if (filters.scope === 'learner') {
          result =
            await attendanceService.getLearnerAudit(
              filters.id,
              params,
              config
            );
        } else {
          result =
            await attendanceService.getAttendanceAudit(
              filters.id,
              params,
              config
            );
        }

        if (!controller.signal.aborted) {
          setRecords(result.content ?? []);
          setTotal(result.totalElements ?? 0);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(
            getErrorMessage(requestError)
          );

          setTotal(0);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadAudit();

    return () => controller.abort();
  }, [filters, page, size]);

  function search(event) {
    event.preventDefault();
    setValidationError('');

    const id =
      scope === 'attendance'
        ? Number(resourceId)
        : Number(selectedResource?.id);

    if (
      !Number.isSafeInteger(id) ||
      id <= 0
    ) {
      setValidationError(
        scope === 'attendance'
          ? 'Enter a valid attendance record ID.'
          : 'Select a valid batch or learner.'
      );
      return;
    }

    if (scope === 'batch') {
      if (
        !fromDate ||
        !toDate ||
        fromDate > toDate ||
        toDate > today
      ) {
        setValidationError(
          'Select a valid attendance date range.'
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
          'Select a date range of 366 days or less.'
        );
        return;
      }
    }

    setPage(0);

    setFilters({
      scope,
      id,
      fromDate,
      toDate,
    });
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Attendance Audit Logs"
        description="Inspect attendance changes and maintain accountability."
      />

      <Alert severity="info">
        Audit logs are read-only. Attendance
        corrections must be performed through
        Attendance Management.
      </Alert>

      <Card>
        <CardContent>
          <Stack
            component="form"
            spacing={2}
            onSubmit={search}
          >
            {validationError && (
              <Alert severity="error">
                {validationError}
              </Alert>
            )}

            <Stack
              direction={{
                xs: 'column',
                sm: 'row',
              }}
              spacing={2}
            >
              <TextField
                select
                fullWidth
                label="Search By"
                value={scope}
                onChange={(event) => {
                  setScope(event.target.value);
                  setResourceId('');
                  setSelectedResource(null);
                  setResourceSearch('');
                  setResourceOptions([]);
                  setResourceError('');
                  setResourceLoading(false);
                  setValidationError('');
                  setFilters(null);
                  setRecords([]);
                  setTotal(0);
                  setPage(0);
                  setError('');
                  setLoading(false);
                }}
              >
                <MenuItem value="batch">
                  Batch
                </MenuItem>

                <MenuItem value="learner">
                  Learner
                </MenuItem>

                <MenuItem value="attendance">
                  Attendance Record
                </MenuItem>
              </TextField>

              {scope === 'attendance' ? (
                <TextField
                  label="Attendance Record ID"
                  type="number"
                  value={resourceId}
                  required
                  fullWidth
                  onChange={(event) =>
                    setResourceId(event.target.value)
                  }
                  slotProps={{
                    htmlInput: {
                      min: 1,
                      step: 1,
                    },
                  }}
                />
              ) : (
                <Autocomplete
                  fullWidth
                  options={resourceOptions}
                  value={selectedResource}
                  loading={resourceLoading}
                  filterOptions={(options) => options}
                  getOptionLabel={(option) => option.label}
                  isOptionEqualToValue={(option, value) =>
                    option.id === value.id
                  }
                  onChange={(_, value) => {
                    setSelectedResource(value);
                    setValidationError('');
                  }}
                  onInputChange={(_, value, reason) => {
                    if (
                      reason === 'input' ||
                      reason === 'clear'
                    ) {
                      setResourceSearch(value);
                      setSelectedResource(null);
                    }
                  }}
                  loadingText="Searching..."
                  noOptionsText="No matching records found"
                  renderInput={(params) => (
                    <TextField
                      {...params}
                      label={
                        scope === 'batch'
                          ? 'Select Batch'
                          : 'Select Learner'
                      }
                      placeholder={
                        scope === 'batch'
                          ? 'Search batch code or name'
                          : 'Search learner code or name'
                      }
                      error={Boolean(resourceError)}
                      helperText={resourceError}
                      required
                    />
                  )}
                />
              )}
            </Stack>

            {scope === 'batch' && (
              <Stack
                direction={{
                  xs: 'column',
                  sm: 'row',
                }}
                spacing={2}
              >
                <TextField
                  label="Attendance From Date"
                  type="date"
                  fullWidth
                  required
                  value={fromDate}
                  onChange={(event) =>
                    setFromDate(event.target.value)
                  }
                  slotProps={{
                    inputLabel: { shrink: true },
                    htmlInput: { max: today },
                  }}
                />

                <TextField
                  label="Attendance To Date"
                  type="date"
                  fullWidth
                  required
                  value={toDate}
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
              </Stack>
            )}

            <Button
              type="submit"
              variant="contained"
              disabled={loading}
              sx={{ alignSelf: 'flex-start' }}
            >
              {loading
                ? 'Loading...'
                : 'Search Audit Logs'}
            </Button>
          </Stack>
        </CardContent>
      </Card>

      {error && (
        <Alert severity="error">
          {error}
        </Alert>
      )}

      {!filters && (
        <Alert severity="info">
          Select a search type and choose the required
          batch, learner or attendance record ID
          to retrieve audit records.
        </Alert>
      )}

      {filters && (
        <Card>
          <CardContent>
            <Typography variant="h6">
              Audit History
            </Typography>

            <Typography
              variant="body2"
              color="text.secondary"
            >
              {total} recorded changes
            </Typography>
          </CardContent>

          {loading && <LinearProgress />}

          <TableContainer className="adaptive-list width-1180">
            <Table sx={{ minWidth: 1100 }}>
              <TableHead>
                <TableRow>
                  <TableCell>Learner</TableCell>
                  <TableCell>Batch</TableCell>
                  <TableCell>Attendance Date</TableCell>
                  <TableCell>Previous Status</TableCell>
                  <TableCell>Updated Status</TableCell>
                  <TableCell>Changed By</TableCell>
                  <TableCell>Changed At</TableCell>
                  <TableCell>Reason</TableCell>
                  <TableCell>Details</TableCell>
                </TableRow>
              </TableHead>

              <TableBody>
                {records.map((record) => (
                  <TableRow key={record.id} hover>
                    <TableCell data-label="Learner">
                      {record.learnerName}
                    </TableCell>

                    <TableCell data-label="Batch">
                      {record.batchName}
                    </TableCell>

                    <TableCell data-label="Attendance Date">
                      {record.attendanceDate}
                    </TableCell>

                    <TableCell data-label="Previous Status">
                      {record.oldStatus ? (
                        <AttendanceStatusChip
                          status={record.oldStatus}
                        />
                      ) : '—'}
                    </TableCell>

                    <TableCell data-label="Updated Status">
                      <AttendanceStatusChip
                        status={record.newStatus}
                      />
                    </TableCell>

                    <TableCell data-label="Changed By">
                      <Typography fontWeight={500}>
                        {record.changedByName || '—'}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        {record.changedByRole}
                      </Typography>
                    </TableCell>

                    <TableCell data-label="Changed At">
                      {record.changedAt
                        ? dayjs(record.changedAt)
                            .format('DD MMM YYYY, HH:mm')
                        : '—'}
                    </TableCell>

                    <TableCell data-label="Reason"
                      sx={{
                        maxWidth: 250,
                        overflowWrap: 'anywhere',
                      }}
                    >
                      {record.changeReason || '—'}
                    </TableCell>

                    <TableCell data-label="Details">
                      <Button
                        size="small"
                        onClick={() =>
                          setSelectedRecord(record)
                        }
                      >
                        View
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}

                {!loading && !records.length && (
                  <TableRow>
                    <TableCell
                      colSpan={9}
                      align="center"
                      sx={{ py: 5 }}
                    >
                      {error
                        ? 'Audit records could not be loaded.'
                        : 'No audit records found.'}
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
      )}

      {selectedRecord && (
        <Dialog
          open
          fullWidth
          maxWidth="md"
          onClose={() => setSelectedRecord(null)}
        >
          <DialogTitle>
            Audit Record #{selectedRecord.id}
          </DialogTitle>

          <DialogContent dividers>
            <Stack spacing={2}>
              <Typography fontWeight={600}>
                {selectedRecord.learnerName}
                {' — '}
                {selectedRecord.attendanceDate}
              </Typography>

              <Typography variant="body2">
                Attendance ID:
                {' '}{selectedRecord.attendanceId}
              </Typography>

              <Typography variant="body2">
                Learner ID:
                {' '}{selectedRecord.learnerId}
              </Typography>

              <Typography variant="body2">
                Batch ID:
                {' '}{selectedRecord.batchId}
              </Typography>

              <Typography variant="body2">
                Reason:
                {' '}{selectedRecord.changeReason || '—'}
              </Typography>

              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: {
                    xs: '1fr',
                    md: '1fr 1fr',
                  },
                  gap: 2,
                }}
              >
                {[
                  [
                    'Previous Values',
                    selectedRecord.oldValues,
                  ],
                  [
                    'Updated Values',
                    selectedRecord.newValues,
                  ],
                ].map(([label, values]) => (
                  <Box key={label}>
                    <Typography
                      fontWeight={600}
                      sx={{ mb: 1 }}
                    >
                      {label}
                    </Typography>

                    <Box
                      component="pre"
                      sx={{
                        m: 0,
                        p: 2,
                        borderRadius: 2,
                        bgcolor: 'background.default',
                        border: 1,
                        borderColor: 'divider',
                        whiteSpace: 'pre-wrap',
                        overflowWrap: 'anywhere',
                        fontSize: 12,
                      }}
                    >
                      {JSON.stringify(
                        values,
                        null,
                        2
                      ) ?? 'Not available'}
                    </Box>
                  </Box>
                ))}
              </Box>
            </Stack>
          </DialogContent>

          <DialogActions>
            <Button
              onClick={() =>
                setSelectedRecord(null)
              }
            >
              Close
            </Button>
          </DialogActions>
        </Dialog>
      )}
    </Stack>
  );
}