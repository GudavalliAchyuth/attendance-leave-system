import {
  useEffect,
  useRef,
  useState,
} from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  IconButton,
  LinearProgress,
  MenuItem,
  Snackbar,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';

import {
  AddOutlined,
  EditOutlined,
  DeleteOutlined,
  RefreshOutlined,
  EventOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import PageHeader
  from '@/components/common/PageHeader';

import ConfirmDialog
  from '@/components/common/ConfirmDialog';

import HolidayFormDialog
  from '@/features/holidays/HolidayFormDialog';

import holidayService
  from '@/services/holidayService';

import batchService
  from '@/services/batchService';

import { getErrorMessage } from '@/api/apiClient';

async function loadAllBatches(signal) {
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
  } while (
    page < totalPages &&
    !signal.aborted
  );

  return batches;
}

function formatDate(value) {
  return value && dayjs(value).isValid()
    ? dayjs(value).format('DD MMM YYYY')
    : '—';
}

export default function HolidayManagementPage() {
  const [holidays, setHolidays] =
    useState([]);

  const [batches, setBatches] =
    useState([]);

  const [scopeFilter, setScopeFilter] =
    useState('ALL');

  const [batchFilter, setBatchFilter] =
    useState('');

  const [page, setPage] =
    useState(0);

  const [pageSize, setPageSize] =
    useState(20);

  const [total, setTotal] =
    useState(0);

  const [loading, setLoading] =
    useState(true);

  const [batchesLoading, setBatchesLoading] =
    useState(true);

  const [error, setError] =
    useState('');

  const [batchError, setBatchError] =
    useState('');

  const [reloadKey, setReloadKey] =
    useState(0);

  const [formOpen, setFormOpen] =
    useState(false);

  const [editingHoliday, setEditingHoliday] =
    useState(null);

  const [deleteTarget, setDeleteTarget] =
    useState(null);

  const [deleting, setDeleting] =
    useState(false);

  const [deleteError, setDeleteError] =
    useState('');

  const [success, setSuccess] =
    useState('');

  const deleteLock = useRef(false);

  const today = dayjs().format('YYYY-MM-DD');

  useEffect(() => {
    const controller = new AbortController();

    async function fetchBatches() {
      setBatchesLoading(true);
      setBatchError('');

      try {
        const result = await loadAllBatches(
          controller.signal
        );

        if (!controller.signal.aborted) {
          setBatches(result);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setBatchError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setBatchesLoading(false);
        }
      }
    }

    fetchBatches();

    return () => controller.abort();
  }, [reloadKey]);

  useEffect(() => {
    const controller = new AbortController();

    async function fetchHolidays() {
      setLoading(true);
      setError('');

      if (
        scopeFilter === 'BATCH' &&
        !batchFilter
      ) {
        setHolidays([]);
        setTotal(0);
        setLoading(false);
        return;
      }

      const params = {
        page,
        size: pageSize,
      };

      if (scopeFilter === 'GLOBAL') {
        params.globalOnly = true;
      }

      if (scopeFilter === 'BATCH') {
        params.batchId = Number(batchFilter);
      }

      try {
        const result =
          await holidayService.getHolidays(
            params,
            {
              signal: controller.signal,
            }
          );

        if (controller.signal.aborted) return;

        const totalElements =
          result.totalElements ?? 0;

        const maximumPage = Math.max(
          0,
          Math.ceil(totalElements / pageSize) - 1
        );

        setTotal(totalElements);

        if (page > maximumPage) {
          setHolidays([]);
          setPage(maximumPage);
          return;
        }

        setHolidays(result.content ?? []);
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(
            getErrorMessage(requestError)
          );

          setHolidays([]);
          setTotal(0);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    fetchHolidays();

    return () => controller.abort();
  }, [
    scopeFilter,
    batchFilter,
    page,
    pageSize,
    reloadKey,
  ]);

  function refresh() {
    setReloadKey(
      (previous) => previous + 1
    );
  }

  function openCreateForm() {
    setEditingHoliday(null);
    setFormOpen(true);
  }

  function openEditForm(holiday) {
    if (holiday.holidayDate < today) return;

    setEditingHoliday(holiday);
    setFormOpen(true);
  }

  function closeForm() {
    setFormOpen(false);
    setEditingHoliday(null);
  }

  function handleSaved(message) {
    closeForm();
    setSuccess(message);
    setPage(0);
    refresh();
  }

  function openDeleteDialog(holiday) {
    if (holiday.holidayDate < today) return;

    setDeleteTarget(holiday);
    setDeleteError('');
  }

  function closeDeleteDialog() {
    if (deleting) return;

    setDeleteTarget(null);
    setDeleteError('');
  }

  async function handleDelete() {
    if (
      !deleteTarget ||
      deleteLock.current
    ) {
      return;
    }

    deleteLock.current = true;
    setDeleting(true);
    setDeleteError('');

    try {
      await holidayService.deleteHoliday(
        deleteTarget.id
      );

      setDeleteTarget(null);

      setSuccess(
        'Holiday deleted successfully.'
      );

      refresh();
    } catch (requestError) {
      setDeleteError(
        getErrorMessage(requestError)
      );
    } finally {
      deleteLock.current = false;
      setDeleting(false);
    }
  }

  const maximumPage = Math.max(
    0,
    Math.ceil(total / pageSize) - 1
  );

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Holiday Management"
        description="Manage academy-wide and batch-specific holidays."
        actions={
          <Stack
            direction="row"
            spacing={1}
            useFlexGap
            flexWrap="wrap"
          >
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              disabled={loading || deleting}
              onClick={refresh}
            >
              Refresh
            </Button>

            <Button
              variant="contained"
              startIcon={<AddOutlined />}
              disabled={
                batchesLoading ||
                Boolean(batchError)
              }
              onClick={openCreateForm}
            >
              Create Holiday
            </Button>
          </Stack>
        }
      />

      <Alert severity="info">
        Holidays are excluded from eligible
        attendance days. Changes are subject to
        existing attendance records and backend
        business rules.
      </Alert>

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              disabled={loading}
              onClick={refresh}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {batchError && (
        <Alert severity="error">
          Unable to load batches: {batchError}
        </Alert>
      )}

      <Card>
        <CardContent>
          <Stack className="filter-controls" direction="row" useFlexGap spacing={2}>
            <TextField
              select
              size="small"
              label="Holiday Scope"
              value={scopeFilter}
              disabled={loading}
              onChange={(event) => {
                setScopeFilter(event.target.value);
                setBatchFilter('');
                setPage(0);
              }}
              sx={{ minWidth: 0 }}
            >
              <MenuItem value="ALL">
                All Holidays
              </MenuItem>

              <MenuItem value="GLOBAL">
                Academy-wide Holidays
              </MenuItem>

              <MenuItem value="BATCH">
                Batch-specific Holidays
              </MenuItem>
            </TextField>

            {scopeFilter === 'BATCH' && (
              <TextField
                select
                size="small"
                label="Select Batch"
                value={batchFilter}
                disabled={
                  loading || batchesLoading
                }
                onChange={(event) => {
                  setBatchFilter(event.target.value);
                  setPage(0);
                }}
                sx={{ minWidth: 0 }}
              >
                <MenuItem value="">
                  Select a batch
                </MenuItem>

                {batches.map((batch) => (
                  <MenuItem
                    key={batch.id}
                    value={String(batch.id)}
                  >
                    {batch.batchCode}
                    {' - '}
                    {batch.batchName}
                  </MenuItem>
                ))}
              </TextField>
            )}

            <Typography
              variant="body2"
              color="text.secondary"
            >
              {total} holiday(s) found
            </Typography>
          </Stack>
        </CardContent>
      </Card>

      <Card>
        {loading && <LinearProgress />}

        <TableContainer className="adaptive-list width-1180"
          sx={{
            maxHeight: 650,
            overflowX: 'auto',
          }}
        >
          <Table
            stickyHeader
            size="small"
            sx={{ minWidth: 1050 }}
          >
            <TableHead>
              <TableRow>
                <TableCell>No.</TableCell>
                <TableCell>Holiday Name</TableCell>
                <TableCell>Date</TableCell>
                <TableCell>Scope</TableCell>
                <TableCell>Batch</TableCell>
                <TableCell>Description</TableCell>
                <TableCell>Created By</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">
                  Actions
                </TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {holidays.map((holiday, index) => {
                const past =
                  holiday.holidayDate < today;

                const isToday =
                  holiday.holidayDate === today;

                return (
                  <TableRow
                    key={holiday.id}
                    hover
                  >
                    <TableCell data-label="No.">
                      {page * pageSize + index + 1}
                    </TableCell>

                    <TableCell data-label="Holiday Name">
                      <Typography
                        variant="body2"
                        fontWeight={600}
                      >
                        {holiday.holidayName}
                      </Typography>
                    </TableCell>

                    <TableCell data-label="Date">
                      {formatDate(
                        holiday.holidayDate
                      )}
                    </TableCell>

                    <TableCell data-label="Scope">
                      <Chip
                        label={
                          holiday.globalHoliday
                            ? 'Academy-wide'
                            : 'Batch-specific'
                        }
                        color={
                          holiday.globalHoliday
                            ? 'primary'
                            : 'secondary'
                        }
                        variant="outlined"
                        size="small"
                      />
                    </TableCell>

                    <TableCell data-label="Batch">
                      {holiday.globalHoliday
                        ? 'All Batches'
                        : holiday.batch?.batchName ||
                          '—'}

                      {!holiday.globalHoliday && (
                        <Typography
                          variant="caption"
                          color="text.secondary"
                          display="block"
                        >
                          {holiday.batch?.batchCode}
                        </Typography>
                      )}
                    </TableCell>

                    <TableCell data-label="Description">
                      <Box
                        sx={{
                          maxWidth: 260,
                          minWidth: 120,
                          whiteSpace: 'pre-wrap',
                          overflowWrap: 'anywhere',
                        }}
                      >
                        {holiday.description || '—'}
                      </Box>
                    </TableCell>

                    <TableCell data-label="Created By">
                      {holiday.createdByName || '—'}
                    </TableCell>

                    <TableCell data-label="Status">
                      <Chip
                        label={
                          past
                            ? 'Past'
                            : isToday
                              ? 'Today'
                              : 'Upcoming'
                        }
                        color={
                          past
                            ? 'default'
                            : isToday
                              ? 'warning'
                              : 'success'
                        }
                        size="small"
                        variant="outlined"
                      />
                    </TableCell>

                    <TableCell data-label="Actions" align="right">
                      <Stack
                        direction="row"
                        spacing={0.5}
                        justifyContent="flex-end"
                      >
                        <Tooltip
                          title={
                            past
                              ? 'Past holidays cannot be edited'
                              : 'Edit Holiday'
                          }
                        >
                          <span>
                            <IconButton
                              size="small"
                              color="primary"
                              aria-label={
                                `Edit ${holiday.holidayName}`
                              }
                              disabled={
                                past ||
                                loading ||
                                deleting ||
                                batchesLoading ||
                                Boolean(batchError)
                              }
                              onClick={() =>
                                openEditForm(holiday)
                              }
                            >
                              <EditOutlined
                                fontSize="small"
                              />
                            </IconButton>
                          </span>
                        </Tooltip>

                        <Tooltip
                          title={
                            past
                              ? 'Past holidays cannot be deleted'
                              : 'Delete Holiday'
                          }
                        >
                          <span>
                            <IconButton
                              size="small"
                              color="error"
                              aria-label={
                                `Delete ${holiday.holidayName}`
                              }
                              disabled={
                                past ||
                                loading ||
                                deleting
                              }
                              onClick={() =>
                                openDeleteDialog(holiday)
                              }
                            >
                              <DeleteOutlined
                                fontSize="small"
                              />
                            </IconButton>
                          </span>
                        </Tooltip>
                      </Stack>
                    </TableCell>
                  </TableRow>
                );
              })}

              {holidays.length === 0 && (
                <TableRow>
                  <TableCell
                    colSpan={9}
                    align="center"
                    sx={{ py: 7 }}
                  >
                    <Stack
                      spacing={1}
                      alignItems="center"
                    >
                      <EventOutlined
                        sx={{
                          fontSize: 48,
                          color: 'text.secondary',
                        }}
                      />

                      <Typography
                        variant="h6"
                        fontWeight={600}
                      >
                        {loading
                          ? 'Loading Holidays...'
                          : 'No Holidays Found'}
                      </Typography>

                      <Typography
                        variant="body2"
                        color="text.secondary"
                      >
                        {scopeFilter === 'BATCH' &&
                        !batchFilter
                          ? 'Select a batch to view its holidays.'
                          : 'No holidays match the selected filters.'}
                      </Typography>
                    </Stack>
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>

        <TablePagination
          component="div"
          count={total}
          page={Math.min(page, maximumPage)}
          rowsPerPage={pageSize}
          rowsPerPageOptions={[10, 20, 50, 100]}
          onPageChange={(_, nextPage) => {
            if (!loading && !deleting) {
              setPage(nextPage);
            }
          }}
          onRowsPerPageChange={(event) => {
            if (!loading && !deleting) {
              setPageSize(
                Number(event.target.value)
              );

              setPage(0);
            }
          }}
          slotProps={{
            select: {
              disabled: loading || deleting,
            },
            actions: {
              previousButton: {
                disabled:
                  loading ||
                  deleting ||
                  page === 0,
              },
              nextButton: {
                disabled:
                  loading ||
                  deleting ||
                  page >= maximumPage,
              },
            },
          }}
        />
      </Card>

      {formOpen && (
        <HolidayFormDialog
          holiday={editingHoliday}
          batches={batches}
          onClose={closeForm}
          onSaved={handleSaved}
        />
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Holiday"
        message={
          `Delete "${deleteTarget?.holidayName ?? ''}" ` +
          `scheduled for ${formatDate(
            deleteTarget?.holidayDate
          )}? ` +
          'This may change attendance eligibility ' +
          'and working-day calculations.'
        }
        confirmLabel="Delete Holiday"
        confirmColor="error"
        loading={deleting}
        error={deleteError}
        onConfirm={handleDelete}
        onClose={closeDeleteDialog}
      />

      <Snackbar
        open={Boolean(success)}
        autoHideDuration={4000}
        onClose={() => setSuccess('')}
        anchorOrigin={{
          vertical: 'bottom',
          horizontal: 'right',
        }}
      >
        <Alert
          severity="success"
          variant="filled"
          onClose={() => setSuccess('')}
        >
          {success}
        </Alert>
      </Snackbar>
    </Stack>
  );
}