import { useEffect, useState } from 'react';

import {
  Alert,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  IconButton,
  InputAdornment,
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
  SearchOutlined,
  RefreshOutlined,
  VisibilityOutlined,
  GroupsOutlined,
  SwapHorizOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import PageHeader from '@/components/common/PageHeader';
import ConfirmDialog from '@/components/common/ConfirmDialog';

import BulkBatchDialog from '@/features/batches/BulkBatchDialog';
import BatchFormDialog from '@/features/batches/BatchFormDialog';
import BatchDetailsDialog from '@/features/batches/BatchDetailsDialog';

import batchService from '@/services/batchService';
import { getErrorMessage } from '@/api/apiClient';

const STATUS_COLORS = {
  ACTIVE: 'success',
  COMPLETED: 'info',
  INACTIVE: 'default',
};

const DAY_NAMES = [
  'Mon',
  'Tue',
  'Wed',
  'Thu',
  'Fri',
  'Sat',
  'Sun',
];

function getAvailableStatuses(status) {
  switch (status) {
    case 'ACTIVE':
      return ['INACTIVE', 'COMPLETED'];

    case 'INACTIVE':
      return ['ACTIVE', 'COMPLETED'];

    default:
      return [];
  }
}

export default function BatchManagementPage() {
  const navigate = useNavigate();

  const [batches, setBatches] = useState([]);
  const [totalElements, setTotalElements] = useState(0);

  const [keyword, setKeyword] = useState('');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(20);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  const [bulkOpen, setBulkOpen] = useState(false);
  const [form, setForm] = useState(null);
  const [details, setDetails] = useState(null);

  const [statusChange, setStatusChange] = useState(null);
  const [statusLoading, setStatusLoading] = useState(false);
  const [statusError, setStatusError] = useState('');

  const [successMessage, setSuccessMessage] = useState('');

  useEffect(() => {
    const timer = setTimeout(() => {
      setPage(0);
      setSearch(keyword.trim());
    }, 400);

    return () => clearTimeout(timer);
  }, [keyword]);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;

    async function loadBatches() {
      setLoading(true);
      setError('');
      setBatches([]);

      const params = {
        keyword: search,
        page,
        size: pageSize,
      };

      if (statusFilter !== 'ALL') {
        params.status = statusFilter;
      }

      try {
        const result = await batchService.getBatches(
          params,
          {
            signal: controller.signal,
          }
        );

        if (!active) return;

        const total = result.totalElements ?? 0;

        const lastPage = Math.max(
          0,
          Math.ceil(total / pageSize) - 1
        );

        setTotalElements(total);

        if (page > lastPage) {
          setPage(lastPage);
          return;
        }

        setBatches(result.content ?? []);
      } catch (requestError) {
        if (
          active &&
          !controller.signal.aborted
        ) {
          setError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadBatches();

    return () => {
      active = false;
      controller.abort();
    };
  }, [
    search,
    statusFilter,
    page,
    pageSize,
    reloadKey,
  ]);

  function refreshBatches() {
    setReloadKey((previous) => previous + 1);
  }

  function handleSaved(message) {
    setForm(null);
    setSuccessMessage(message);
    refreshBatches();
  }

  function openStatusDialog(batch, nextStatus) {
    setStatusError('');

    setStatusChange({
      batch,
      nextStatus,
    });
  }

  function closeStatusDialog() {
    if (!statusLoading) {
      setStatusChange(null);
      setStatusError('');
    }
  }

  async function confirmStatusChange() {
    if (!statusChange || statusLoading) {
      return;
    }

    setStatusLoading(true);
    setStatusError('');

    try {
      await batchService.updateBatchStatus(
        statusChange.batch.id,
        statusChange.nextStatus
      );

      setSuccessMessage(
        `Batch status changed to ${statusChange.nextStatus.toLowerCase()}.`
      );

      setStatusChange(null);
      refreshBatches();
    } catch (requestError) {
      setStatusError(
        getErrorMessage(requestError)
      );
    } finally {
      setStatusLoading(false);
    }
  }

  function getStatusMessage() {
    if (!statusChange) return '';

    const { batch, nextStatus } = statusChange;

    if (nextStatus === 'COMPLETED') {
      return (
        `Mark "${batch.batchName}" as completed? ` +
        'Completed batches cannot be reopened.'
      );
    }

    if (nextStatus === 'INACTIVE') {
      return (
        `Deactivate "${batch.batchName}"? ` +
        'Existing attendance and assignment records will be preserved.'
      );
    }

    return `Activate "${batch.batchName}"?`;
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Batch Management"
        description="Create batches, configure schedules and manage training operations."
        actions={
          <>
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              onClick={refreshBatches}
              disabled={loading}
            >
              Refresh
            </Button>

            <Button
              variant="contained"
              startIcon={<AddOutlined />}
              onClick={() =>
                setForm({ batch: null })
              }
            >
              Create Batch
            </Button>
            <Button variant="outlined" onClick={() => setBulkOpen(true)}>
              Bulk Add Batches
            </Button>
          </>
        }
      />

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={refreshBatches}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      <Card>
        <CardContent>
          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            spacing={2}
          >
            <TextField
              label="Search Batches"
              placeholder="Batch name, code or course"
              value={keyword}
              onChange={(event) =>
                setKeyword(event.target.value)
              }
              fullWidth
              slotProps={{
                input: {
                  startAdornment: (
                    <InputAdornment position="start">
                      <SearchOutlined />
                    </InputAdornment>
                  ),
                },
              }}
            />

            <TextField
              select
              label="Batch Status"
              value={statusFilter}
              onChange={(event) => {
                setStatusFilter(event.target.value);
                setPage(0);
              }}
              sx={{
                minWidth: {
                  sm: 180,
                },
              }}
            >
              <MenuItem value="ALL">
                All batches
              </MenuItem>

              <MenuItem value="ACTIVE">
                Active
              </MenuItem>

              <MenuItem value="COMPLETED">
                Completed
              </MenuItem>

              <MenuItem value="INACTIVE">
                Inactive
              </MenuItem>
            </TextField>

            <Button
              onClick={() => {
                setKeyword('');
                setSearch('');
                setStatusFilter('ALL');
                setPage(0);
              }}
            >
              Clear
            </Button>
          </Stack>
        </CardContent>

        {loading && <LinearProgress />}

        <TableContainer>
          <Table sx={{ minWidth: 1100 }}>
            <TableHead>
              <TableRow>
                <TableCell>Batch</TableCell>
                <TableCell>Schedule</TableCell>
                <TableCell>Working Days</TableCell>
                <TableCell align="center">
                  Learners
                </TableCell>
                <TableCell align="center">
                  Trainers
                </TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">
                  Actions
                </TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell
                    colSpan={7}
                    align="center"
                    sx={{ py: 6 }}
                  >
                    <CircularProgress size={28} />

                    <Typography
                      variant="body2"
                      color="text.secondary"
                      sx={{ mt: 2 }}
                    >
                      Loading batches...
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : batches.length === 0 ? (
                <TableRow>
                  <TableCell
                    colSpan={7}
                    align="center"
                    sx={{ py: 6 }}
                  >
                    <Typography color="text.secondary">
                      {error
                        ? 'Batches could not be loaded.'
                        : 'No batches found.'}
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                batches.map((batch) => (
                  <TableRow
                    key={batch.id}
                    hover
                  >
                    <TableCell>
                      <Typography
                        variant="body2"
                        fontWeight={600}
                      >
                        {batch.batchName}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                        display="block"
                      >
                        {batch.batchCode}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        {batch.courseName}
                      </Typography>
                    </TableCell>

                    <TableCell>
                      <Typography variant="body2">
                        {batch.startDate}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        to {batch.endDate}
                      </Typography>
                    </TableCell>

                    <TableCell>
                      <Stack
                        direction="row"
                        spacing={0.5}
                        useFlexGap
                        flexWrap="wrap"
                        sx={{ maxWidth: 200 }}
                      >
                        {DAY_NAMES.map((day, index) => (
                          <Chip
                            key={day}
                            label={day}
                            size="small"
                            color={
                              batch.workingDays?.includes(
                                index + 1
                              )
                                ? 'primary'
                                : 'default'
                            }
                            variant={
                              batch.workingDays?.includes(
                                index + 1
                              )
                                ? 'filled'
                                : 'outlined'
                            }
                            sx={{ fontSize: '0.7rem' }}
                          />
                        ))}
                      </Stack>
                    </TableCell>

                    <TableCell align="center">
                      {batch.activeLearnerCount ?? 0}
                    </TableCell>

                    <TableCell align="center">
                      {batch.activeTrainerCount ?? 0}
                    </TableCell>

                    <TableCell>
                      <Chip
                        label={batch.status}
                        color={
                          STATUS_COLORS[batch.status]
                          || 'default'
                        }
                        size="small"
                        variant="outlined"
                      />
                    </TableCell>

                    <TableCell align="right">
                      <Stack
                        direction="row"
                        spacing={0.5}
                        justifyContent="flex-end"
                        alignItems="center"
                      >
                        <Tooltip title="View batch details">
                          <IconButton
                            size="small"
                            aria-label="View batch details"
                            onClick={() =>
                              setDetails(batch)
                            }
                          >
                            <VisibilityOutlined
                              fontSize="small"
                            />
                          </IconButton>
                        </Tooltip>

                        <Tooltip title="Edit batch">
                          <IconButton
                            size="small"
                            color="primary"
                            aria-label="Edit batch"
                            onClick={() =>
                              setForm({ batch })
                            }
                          >
                            <EditOutlined fontSize="small" />
                          </IconButton>
                        </Tooltip>

                        <Tooltip title="Manage assignments">
                          <IconButton
                            size="small"
                            color="primary"
                            aria-label="Manage assignments"
                            onClick={() =>
                              navigate(
                                `/admin/assignments?batchId=${batch.id}`
                              )
                            }
                          >
                            <GroupsOutlined
                              fontSize="small"
                            />
                          </IconButton>
                        </Tooltip>

                        {getAvailableStatuses(
                          batch.status
                        ).length > 0 && (
                          <TextField
                            select
                            size="small"
                            value=""
                            onChange={(event) =>
                              openStatusDialog(
                                batch,
                                event.target.value
                              )
                            }
                            slotProps={{
                              select: {
                                displayEmpty: true,
                                renderValue: () => (
                                  <SwapHorizOutlined
                                    fontSize="small"
                                  />
                                ),
                              },
                              htmlInput: {
                                'aria-label':
                                  'Change batch status',
                              },
                            }}
                            sx={{
                              minWidth: 65,
                            }}
                          >
                            {getAvailableStatuses(
                              batch.status
                            ).map((status) => (
                              <MenuItem
                                key={status}
                                value={status}
                              >
                                {status === 'ACTIVE'
                                  ? 'Activate'
                                  : status === 'INACTIVE'
                                    ? 'Deactivate'
                                    : 'Mark completed'}
                              </MenuItem>
                            ))}
                          </TextField>
                        )}
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>

        <TablePagination
          component="div"
          count={totalElements}
          page={page}
          rowsPerPage={pageSize}
          rowsPerPageOptions={[10, 20, 50, 100]}
          onPageChange={(_, nextPage) =>
            setPage(nextPage)
          }
          onRowsPerPageChange={(event) => {
            setPageSize(
              Number(event.target.value)
            );
            setPage(0);
          }}
        />
      </Card>

      {bulkOpen && (
        <BulkBatchDialog
          onClose={() => setBulkOpen(false)}
          onSaved={(message) => {
            setBulkOpen(false);
            setKeyword('');
            setSearch('');
            setStatusFilter('ALL');
            setPage(0);
            handleSaved(message);
          }}
        />
      )}

      {form && (
        <BatchFormDialog
          key={
            form.batch
              ? `edit-${form.batch.id}`
              : 'create'
          }
          batch={form.batch}
          onClose={() => setForm(null)}
          onSaved={handleSaved}
        />
      )}

      {details && (
        <BatchDetailsDialog
          batch={details}
          onClose={() => setDetails(null)}
        />
      )}

      <ConfirmDialog
        open={Boolean(statusChange)}
        title="Change Batch Status?"
        message={getStatusMessage()}
        confirmLabel="Confirm"
        confirmColor={
          statusChange?.nextStatus === 'INACTIVE'
            ? 'error'
            : statusChange?.nextStatus === 'COMPLETED'
              ? 'warning'
              : 'primary'
        }
        loading={statusLoading}
        error={statusError}
        onClose={closeStatusDialog}
        onConfirm={confirmStatusChange}
      />

      <Snackbar
        open={Boolean(successMessage)}
        autoHideDuration={4000}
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