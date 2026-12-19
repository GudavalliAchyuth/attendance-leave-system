import { useEffect, useState } from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';

import {
  RefreshOutlined,
  GroupsOutlined,
  EventAvailableOutlined,
  VisibilityOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import dayjs from 'dayjs';

import PageHeader from '@/components/common/PageHeader';

import BatchDetailsDialog
  from '@/features/batches/BatchDetailsDialog';

import batchService from '@/services/batchService';
import assignmentService from '@/services/assignmentService';

import { getErrorMessage } from '@/api/apiClient';

const WORKING_DAYS = {
  1: 'Mon',
  2: 'Tue',
  3: 'Wed',
  4: 'Thu',
  5: 'Fri',
  6: 'Sat',
  7: 'Sun',
};

const STATUS_COLORS = {
  ACTIVE: 'success',
  INACTIVE: 'default',
  COMPLETED: 'info',
};

export default function TrainerBatchesPage() {
  const navigate = useNavigate();

  const today = dayjs().format('YYYY-MM-DD');

  const [batches, setBatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [keyword, setKeyword] = useState('');
  const [selectedBatchId, setSelectedBatchId] =
    useState(null);

  const [detailsBatch, setDetailsBatch] =
    useState(null);

  const [roster, setRoster] = useState([]);
  const [rosterLoading, setRosterLoading] =
    useState(false);

  const [rosterError, setRosterError] =
    useState('');

  const [learnerSearch, setLearnerSearch] =
    useState('');

  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadBatches() {
      setLoading(true);
      setError('');

      try {
        const result =
          await batchService.getMyBatches({
            signal: controller.signal,
          });

        if (controller.signal.aborted) return;

        const items = Array.isArray(result)
          ? result
          : result.content ?? [];

        setBatches(items);

        setSelectedBatchId((previous) =>
          items.some((item) => item.id === previous)
            ? previous
            : items[0]?.id ?? null
        );
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(getErrorMessage(requestError));
          setBatches([]);
          setSelectedBatchId(null);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadBatches();

    return () => controller.abort();
  }, [reloadKey]);

  useEffect(() => {
    const controller = new AbortController();

    async function loadRoster() {
      // Reset request-specific state before loading.
      setRoster([]);
      setRosterError('');

      if (!selectedBatchId) {
        setRosterLoading(false);
        return;
      }

      setRosterLoading(true);

      try {
        const result =
          await assignmentService.getCurrentTrainerRoster(
            selectedBatchId,
            { signal: controller.signal }
          );

        if (!controller.signal.aborted) {
          setRoster(
            Array.isArray(result)
              ? result
              : result.content ?? []
          );
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setRosterError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setRosterLoading(false);
        }
      }
    }

    loadRoster();

    return () => controller.abort();
  }, [selectedBatchId, today, reloadKey]);

  const selectedBatch = batches.find(
    (batch) => batch.id === selectedBatchId
  );

  const searchTerm = keyword.trim().toLowerCase();

  const filteredBatches = batches.filter(
    (batch) =>
      [
        batch.batchName,
        batch.batchCode,
        batch.courseName,
      ].some((value) =>
        String(value ?? '')
          .toLowerCase()
          .includes(searchTerm)
      )
  );

  const learnerTerm =
    learnerSearch.trim().toLowerCase();

  const filteredRoster = roster.filter(
    (assignment) =>
      [
        assignment.learner?.fullName,
        assignment.learner?.learnerCode,
      ].some((value) =>
        String(value ?? '')
          .toLowerCase()
          .includes(learnerTerm)
      )
  );

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  function selectBatch(batchId) {
    setLearnerSearch('');
    setSelectedBatchId(batchId);
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="My Assigned Batches"
        description="View your assigned batches, schedules and learner rosters."
        actions={
          <Button
            variant="outlined"
            startIcon={<RefreshOutlined />}
            disabled={loading || rosterLoading}
            onClick={refresh}
          >
            Refresh
          </Button>
        }
      />

      <Alert severity="info">
        Batch creation, learner assignment and
        trainer assignment are managed by
        administrators. You can view the batches
        assigned to you.
      </Alert>

      {loading && <LinearProgress />}

      {error && (
        <Alert severity="error">
          {error}
        </Alert>
      )}

      <TextField
        label="Search Assigned Batches"
        placeholder="Batch name, code or course"
        value={keyword}
        fullWidth
        onChange={(event) =>
          setKeyword(event.target.value)
        }
      />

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
        {filteredBatches.map((batch) => (
          <Card
            key={batch.id}
            sx={{
              border: 2,
              borderColor:
                selectedBatchId === batch.id
                  ? 'primary.main'
                  : 'divider',
            }}
          >
            <CardContent>
              <Stack spacing={2}>
                <Stack
                  direction="row"
                  alignItems="flex-start"
                  justifyContent="space-between"
                  spacing={1}
                >
                  <Box>
                    <Typography
                      variant="h6"
                      fontWeight={700}
                    >
                      {batch.batchName}
                    </Typography>

                    <Typography
                      variant="caption"
                      color="text.secondary"
                    >
                      {batch.batchCode}
                    </Typography>
                  </Box>

                  <Chip
                    label={batch.status}
                    color={
                      STATUS_COLORS[batch.status] ||
                      'default'
                    }
                    size="small"
                  />
                </Stack>

                <Typography
                  variant="body2"
                  color="text.secondary"
                >
                  {batch.courseName}
                </Typography>

                <Divider />

                <Typography variant="body2">
                  Start Date:
                  {' '}{batch.startDate}
                </Typography>

                <Typography variant="body2">
                  End Date:
                  {' '}{batch.endDate || 'Open-ended'}
                </Typography>

                <Stack
                  direction="row"
                  spacing={1}
                  alignItems="center"
                >
                  <GroupsOutlined color="primary" />

                  <Typography fontWeight={600}>
                    {batch.activeLearnerCount ?? 0}
                    {' '}Active Learners
                  </Typography>
                </Stack>

                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Working Days
                </Typography>

                <Stack
                  direction="row"
                  spacing={0.5}
                  useFlexGap
                  flexWrap="wrap"
                >
                  {(batch.workingDays ?? []).map(
                    (day) => (
                      <Chip
                        key={day}
                        label={WORKING_DAYS[day] ?? day}
                        size="small"
                        variant="outlined"
                      />
                    )
                  )}
                </Stack>

                <Divider />

                <Stack
                  direction="row"
                  spacing={1}
                  useFlexGap
                  flexWrap="wrap"
                >
                  <Button
                    variant={
                      selectedBatchId === batch.id
                        ? 'contained'
                        : 'outlined'
                    }
                    startIcon={<GroupsOutlined />}
                    onClick={() =>
                      selectBatch(batch.id)
                    }
                  >
                    View Learners
                  </Button>

                  <Button
                    startIcon={<VisibilityOutlined />}
                    onClick={() =>
                      setDetailsBatch(batch)
                    }
                  >
                    Details
                  </Button>
                </Stack>
              </Stack>
            </CardContent>
          </Card>
        ))}
      </Box>

      {!loading && !filteredBatches.length && (
        <Alert severity="info">
          {batches.length
            ? 'No batches match your search.'
            : 'You do not have any currently assigned batches.'}
        </Alert>
      )}

      {selectedBatch && (
        <Card>
          <CardContent>
            <Stack spacing={2}>
              <Stack
                direction={{
                  xs: 'column',
                  md: 'row',
                }}
                justifyContent="space-between"
                alignItems={{
                  xs: 'stretch',
                  md: 'center',
                }}
                spacing={2}
              >
                <Box>
                  <Typography variant="h6">
                    {selectedBatch.batchName}
                    {' — Learner Roster'}
                  </Typography>

                  <Typography
                    variant="body2"
                    color="text.secondary"
                  >
                    {roster.length} learner assignment(s)
                    {' • '}{today}
                  </Typography>
                </Box>

                <Button
                  variant="contained"
                  startIcon={<EventAvailableOutlined />}
                  onClick={() =>
                    navigate('/trainer/attendance')
                  }
                >
                  Attendance Management
                </Button>
              </Stack>

              <TextField
                label="Search Learners"
                placeholder="Learner name or code"
                value={learnerSearch}
                fullWidth
                onChange={(event) =>
                  setLearnerSearch(
                    event.target.value
                  )
                }
              />

              {rosterError && (
                <Alert severity="error">
                  {rosterError}
                </Alert>
              )}
            </Stack>
          </CardContent>

          {rosterLoading && <LinearProgress />}

          <TableContainer>
            <Table sx={{ minWidth: 700 }}>
              <TableHead>
                <TableRow>
                  <TableCell>Learner Code</TableCell>
                  <TableCell>Learner Name</TableCell>
                  <TableCell>Assigned From</TableCell>
                  <TableCell>Assigned To</TableCell>
                  <TableCell>Account Status</TableCell>
                </TableRow>
              </TableHead>

              <TableBody>
                {filteredRoster.map((assignment) => (
                  <TableRow
                    key={assignment.id}
                    hover
                  >
                    <TableCell>
                      {assignment.learner?.learnerCode}
                    </TableCell>

                    <TableCell>
                      <Typography fontWeight={600}>
                        {assignment.learner?.fullName}
                      </Typography>
                      <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
                        {assignment.email || 'Email unavailable'}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        {assignment.phone || 'Phone unavailable'}
                      </Typography>
                    </TableCell>

                    <TableCell>
                      {assignment.assignedFrom}
                    </TableCell>

                    <TableCell>
                      {assignment.assignedTo ||
                        'Open-ended'}
                    </TableCell>

                    <TableCell>
                      <Chip
                        size="small"
                        variant="outlined"
                        label={
                          assignment.learner?.active
                            ? 'Active'
                            : 'Inactive'
                        }
                        color={
                          assignment.learner?.active
                            ? 'success'
                            : 'default'
                        }
                      />
                    </TableCell>
                  </TableRow>
                ))}

                {!rosterLoading &&
                  filteredRoster.length === 0 && (
                    <TableRow>
                      <TableCell
                        colSpan={5}
                        align="center"
                        sx={{ py: 5 }}
                      >
                        {rosterError
                          ? 'Learner roster could not be loaded.'
                          : 'No learners found.'}
                      </TableCell>
                    </TableRow>
                  )}
              </TableBody>
            </Table>
          </TableContainer>
        </Card>
      )}

      {detailsBatch && (
        <BatchDetailsDialog
          batch={detailsBatch}
          onClose={() =>
            setDetailsBatch(null)
          }
        />
      )}
    </Stack>
  );
}