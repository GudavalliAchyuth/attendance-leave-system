import { useEffect, useState } from 'react';

import {
  Alert,
  Autocomplete,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  Snackbar,
  Stack,
  Tab,
  Tabs,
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
  HistoryOutlined,
  RefreshOutlined,
  SwapHorizOutlined,
  EventBusyOutlined,
} from '@mui/icons-material';

import { useSearchParams } from 'react-router-dom';
import dayjs from 'dayjs';

import PageHeader from '@/components/common/PageHeader';

import BatchRosterDialog from '@/features/assignments/bulk/BatchRosterDialog';
import './roster.css';
import BulkAssignmentDialog from '@/features/assignments/bulk/BulkAssignmentDialog';
import AssignmentFormDialog
  from '@/features/assignments/AssignmentFormDialog';

import batchService from '@/services/batchService';
import assignmentService from '@/services/assignmentService';

import { getErrorMessage } from '@/api/apiClient';

async function loadAllBatches(signal) {
  const batches = [];
  let page = 0;

  while (true) {
    const result = await batchService.getBatches(
      { page, size: 100 },
      { signal }
    );

    batches.push(...(result.content ?? []));

    page += 1;

    if (page >= (result.totalPages ?? 1)) {
      return batches;
    }
  }
}

function AssignmentHistoryDialog({
  role,
  person,
  onClose,
}) {
  const [records, setRecords] = useState([]);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadHistory() {
      setLoading(true);
      setError('');

      try {
        const params = { page, size };
        const config = { signal: controller.signal };

        const result = role === 'LEARNER'
          ? await assignmentService.getLearnerHistory(
              person.id, params, config
            )
          : await assignmentService.getTrainerHistory(
              person.id, params, config
            );

        if (!controller.signal.aborted) {
          setRecords(result.content ?? []);
          setTotal(result.totalElements ?? 0);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadHistory();

    return () => controller.abort();
  }, [role, person.id, page, size]);

  return (
    <Dialog
      open
      fullWidth
      maxWidth="md"
      onClose={onClose}
    >
      <DialogTitle>
        Assignment History — {person.fullName}
      </DialogTitle>

      <DialogContent dividers>
        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}

        {loading ? (
          <Box sx={{ textAlign: 'center', py: 4 }}>
            <CircularProgress size={28} />
          </Box>
        ) : (
          <>
            <TableContainer className="adaptive-list width-760">
              <Table sx={{ minWidth: 600 }}>
                <TableHead>
                  <TableRow>
                    <TableCell>Batch</TableCell>
                    <TableCell>From</TableCell>
                    <TableCell>To</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Assigned By</TableCell>
                  </TableRow>
                </TableHead>

                <TableBody>
                  {records.map((record) => (
                    <TableRow key={record.id}>
                      <TableCell data-label="Batch">
                        {record.batch?.batchName}
                      </TableCell>

                      <TableCell data-label="From">
                        {record.assignedFrom}
                      </TableCell>

                      <TableCell data-label="To">
                        {record.assignedTo || 'Open-ended'}
                      </TableCell>

                      <TableCell data-label="Status">
                        <Chip
                          size="small"
                          label={
                            record.currentlyAssigned
                              ? 'Current'
                              : record.assignedFrom >
                                dayjs().format('YYYY-MM-DD')
                                ? 'Scheduled'
                                : 'Ended'
                          }
                          color={
                            record.currentlyAssigned
                              ? 'success'
                              : 'default'
                          }
                        />
                      </TableCell>

                      <TableCell data-label="Assigned by">
                        {record.assignedByName || '—'}
                      </TableCell>
                    </TableRow>
                  ))}

                  {!records.length && (
                    <TableRow>
                      <TableCell colSpan={5} align="center">
                        No assignment history found.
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
              onPageChange={(_, value) => setPage(value)}
              onRowsPerPageChange={(event) => {
                setSize(Number(event.target.value));
                setPage(0);
              }}
            />
          </>
        )}
      </DialogContent>

      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  );
}

export default function AssignmentManagementPage() {
  const [searchParams, setSearchParams] = useSearchParams();

  const selectedBatchId = searchParams.get('batchId');

  const today = dayjs().format('YYYY-MM-DD');

  const [batches, setBatches] = useState([]);
  const [batchLoading, setBatchLoading] = useState(true);
  const [batchError, setBatchError] = useState('');

  const [date, setDate] = useState(today);
  const [role, setRole] = useState('LEARNER');

  const [learners, setLearners] = useState([]);
  const [trainers, setTrainers] = useState([]);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  const [keyword, setKeyword] = useState('');

  const [target, setTarget] = useState(null);
  const [bulkOpen, setBulkOpen] = useState(false);
  const [form, setForm] = useState(null);
  const [history, setHistory] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  const selectedBatch = batches.find(
    (batch) => String(batch.id) === selectedBatchId
  ) ?? null;

  const batchId = selectedBatch?.id;

  const isLearner = role === 'LEARNER';
  const roleName = isLearner ? 'Learner' : 'Trainer';

  useEffect(() => {
    const controller = new AbortController();

    async function loadBatches() {
      setBatchLoading(true);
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
          setBatchError(getErrorMessage(requestError));
        }
      } finally {
        if (!controller.signal.aborted) {
          setBatchLoading(false);
        }
      }
    }

    loadBatches();

    return () => controller.abort();
  }, [reloadKey]);

  useEffect(() => {
    const controller = new AbortController();

    async function loadRoster() {
      setLearners([]);
      setTrainers([]);
      setError('');

      if (!batchId || !date) {
        setLoading(false);
        return;
      }

      setLoading(true);

      try {
        const config = { signal: controller.signal };

        const [learnerResult, trainerResult] =
          await Promise.all([
            assignmentService.getBatchLearners(
              batchId, date, config
            ),
            assignmentService.getBatchTrainers(
              batchId, date, config
            ),
          ]);

        if (!controller.signal.aborted) {
          setLearners(learnerResult ?? []);
          setTrainers(trainerResult ?? []);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadRoster();

    return () => controller.abort();
  }, [batchId, date, reloadKey]);

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  function handleBulkSaved(_result, draft) {
    if (!draft) {
      setSuccessMessage(_result.created + ' learner assignments saved.');
      refresh();
      return;
    }
    const params = new URLSearchParams(searchParams);
    params.set('batchId', String(draft.batches[0].id));
    setSearchParams(params);
    setDate(draft.assignedFrom);
    setRole(draft.role);
    setKeyword('');
    refresh();
  }

  function handleSaved(message) {
    setForm(null);
    setSuccessMessage(message);
    refresh();
  }

  const records = isLearner ? learners : trainers;

  const filteredRecords = records.filter((record) => {
    const person = isLearner
      ? record.learner
      : record.trainer;

    const code = isLearner
      ? person?.learnerCode
      : person?.trainerCode;

    return `${person?.fullName || ''} ${code || ''}`
      .toLowerCase()
      .includes(keyword.trim().toLowerCase());
  });

  return (
    <Stack className="academy-rosters" spacing={3}>
      <PageHeader
        title="Assignment Management"
        description="Manage one roster here. Use Across batches for a file import or a shared trainer."
        actions={
          <>
            <Button
              variant="outlined"
              startIcon={<AddOutlined />}
              onClick={() => setBulkOpen(true)}
            >
              Across batches
            </Button>
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              onClick={refresh}
              disabled={loading || batchLoading}
            >
              Refresh
            </Button>
          </>
        }
      />

      {batchError && (
        <Alert severity="error">{batchError}</Alert>
      )}

      <Card>
        <CardContent>
          <Stack
            className="filter-controls"
            direction="row"
            spacing={2}
            useFlexGap
          >
            <Autocomplete
              sx={{ minWidth: 0 }}
              fullWidth
              options={batches}
              value={selectedBatch}
              loading={batchLoading}
              getOptionLabel={(batch) =>
                `${batch.batchName} (${batch.batchCode})`
              }
              isOptionEqualToValue={(a, b) => a.id === b.id}
              onChange={(_, batch) => {
                setSearchParams(
                  batch
                    ? { batchId: String(batch.id) }
                    : {}
                );

                setKeyword('');
              }}
              renderInput={(params) => (
                <TextField
                  {...params}
                  label="Select Batch"
                />
              )}
            />

            <TextField
              label="Roster Date"
              type="date"
              value={date}
              onChange={(event) =>
                setDate(event.target.value)
              }
              slotProps={{
                inputLabel: { shrink: true },
              }}
              sx={{ minWidth: 180 }}
            />
            {selectedBatch?.status === 'ACTIVE' && (
              <Button variant="contained" onClick={() => setTarget(selectedBatch)}
                sx={{ whiteSpace: 'nowrap', flexShrink: 0, px: 2, minHeight: 44 }}>
                Manage assignments
              </Button>
            )}
          </Stack>
        </CardContent>
      </Card>

      {!selectedBatch && (
        <Alert severity="info">
          Select a batch to view and manage its assignments.
        </Alert>
      )}

      {selectedBatch && (
        <>
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: {
                xs: '1fr',
                sm: 'repeat(3, minmax(0, 1fr))',
              },
              gap: 2,
            }}
          >
            <Card>
              <CardContent>
                <Typography color="text.secondary">
                  Batch Status
                </Typography>

                <Chip
                  label={selectedBatch.status}
                  color={
                    selectedBatch.status === 'ACTIVE'
                      ? 'success'
                      : 'default'
                  }
                  sx={{ mt: 1 }}
                />
              </CardContent>
            </Card>

            <Card>
              <CardContent>
                <Typography color="text.secondary">
                  Assigned Learners
                </Typography>

                <Typography variant="h4">
                  {loading || error ? '—' : learners.length}
                </Typography>
              </CardContent>
            </Card>

            <Card>
              <CardContent>
                <Typography color="text.secondary">
                  Assigned Trainers
                </Typography>

                <Typography variant="h4">
                  {loading || error ? '—' : trainers.length}
                </Typography>
              </CardContent>
            </Card>
          </Box>

          {error && (
            <Alert severity="error">{error}</Alert>
          )}

          <Card>
            <Tabs
              value={role}
              onChange={(_, value) => {
                setRole(value);
                setKeyword('');
              }}
              variant="fullWidth"
            >
              <Tab
                value="LEARNER"
                label={`Learners (${learners.length})`}
              />

              <Tab
                value="TRAINER"
                label={`Trainers (${trainers.length})`}
              />
            </Tabs>

            <CardContent>
              <Stack className="filter-controls" direction="row" useFlexGap spacing={2}>
                <TextField
                  fullWidth
                  label={`Search ${roleName.toLowerCase()}s`}
                  value={keyword}
                  onChange={(event) =>
                    setKeyword(event.target.value)
                  }
                />

                <Button
                  variant="outlined"
                  startIcon={<AddOutlined />}
                  disabled={selectedBatch.status !== 'ACTIVE'}
                  onClick={() =>
                    setForm({
                      mode: 'assign',
                      role,
                      assignment: null,
                    })
                  }
                  sx={{ whiteSpace: 'nowrap' }}
                >
                  Assign {roleName}
                </Button>
              </Stack>
            </CardContent>

            {loading ? (
              <Box sx={{ textAlign: 'center', py: 5 }}>
                <CircularProgress size={28} />
              </Box>
            ) : (
              <TableContainer className="roster-wrap">
                <Table className="roster-list">
                  <TableHead>
                    <TableRow>
                      <TableCell>{roleName}</TableCell>
                      <TableCell>Code</TableCell>
                      <TableCell>Assigned From</TableCell>
                      <TableCell>Assigned To</TableCell>
                      <TableCell>Assigned By</TableCell>
                      <TableCell align="right">
                        Actions
                      </TableCell>
                    </TableRow>
                  </TableHead>

                  <TableBody>
                    {filteredRecords.map((record) => {
                      const person = isLearner
                        ? record.learner
                        : record.trainer;

                      const canEnd =
                        selectedBatch.status !== 'COMPLETED' &&
                        (
                          !record.assignedTo ||
                          record.assignedTo >= today
                        );

                      return (
                        <TableRow className="roster-entry" key={record.id} hover>
                          <TableCell data-field="Name">
                            <Typography fontWeight={600}>
                              {person?.fullName}
                            </Typography>
                          </TableCell>

                          <TableCell data-field="Code">
                            {isLearner
                              ? person?.learnerCode
                              : person?.trainerCode}
                          </TableCell>

                          <TableCell data-field="From">
                            {record.assignedFrom}
                          </TableCell>

                          <TableCell data-field="To">
                            {record.assignedTo || 'Open-ended'}
                          </TableCell>

                          <TableCell data-field="Assigned by">
                            {record.assignedByName || '—'}
                          </TableCell>

                          <TableCell align="right">
                            <Tooltip title="Assignment history">
                              <IconButton
                                size="small"
                                aria-label="Assignment history"
                                onClick={() =>
                                  setHistory({ person, role })
                                }
                              >
                                <HistoryOutlined fontSize="small" />
                              </IconButton>
                            </Tooltip>

                            {isLearner &&
                              record.currentlyAssigned && (
                                <Tooltip title="Transfer learner">
                                  <IconButton
                                    size="small"
                                    color="primary"
                                    aria-label="Transfer learner"
                                    onClick={() =>
                                      setForm({
                                        mode: 'transfer',
                                        role,
                                        assignment: record,
                                      })
                                    }
                                  >
                                    <SwapHorizOutlined
                                      fontSize="small"
                                    />
                                  </IconButton>
                                </Tooltip>
                              )}

                            {canEnd && (
                              <Tooltip title="End assignment">
                                <IconButton
                                  size="small"
                                  color="error"
                                  aria-label="End assignment"
                                  onClick={() =>
                                    setForm({
                                      mode: 'end',
                                      role,
                                      assignment: record,
                                    })
                                  }
                                >
                                  <EventBusyOutlined
                                    fontSize="small"
                                  />
                                </IconButton>
                              </Tooltip>
                            )}
                          </TableCell>
                        </TableRow>
                      );
                    })}

                    {!filteredRecords.length && (
                      <TableRow>
                        <TableCell
                          colSpan={6}
                          align="center"
                          sx={{ py: 5 }}
                        >
                          {error
                            ? 'Roster could not be loaded.'
                            : `No matching ${roleName.toLowerCase()} assignments for this date.`}
                        </TableCell>
                      </TableRow>
                    )}
                  </TableBody>
                </Table>
              </TableContainer>
            )}
          </Card>
        </>
      )}

      {target && (
        <BatchRosterDialog batch={target} date={date} onClose={() => setTarget(null)}
          onSaved={(payload, message) => {
            setTarget(null);
            setDate(payload.assignedFrom);
            setRole(payload.learnerIds.length ? 'LEARNER' : 'TRAINER');
            setKeyword('');
            handleSaved(message);
          }} />
      )}

      <BulkAssignmentDialog
        open={bulkOpen}
        onClose={() => setBulkOpen(false)}
        onSuccess={handleBulkSaved}
      />

      {form && selectedBatch && (
        <AssignmentFormDialog
          mode={form.mode}
          role={form.role}
          assignment={form.assignment}
          batch={selectedBatch}
          batches={batches}
          onClose={() => setForm(null)}
          onSaved={handleSaved}
        />
      )}

      {history && (
        <AssignmentHistoryDialog
          role={history.role}
          person={history.person}
          onClose={() => setHistory(null)}
        />
      )}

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
