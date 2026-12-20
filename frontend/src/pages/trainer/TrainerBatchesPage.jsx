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

import TrainerRosterDialog from '@/features/assignments/TrainerRosterDialog';
import TrainerChecks from '@/features/assignments/TrainerChecks.jsx';

import PageHeader from '@/components/common/PageHeader';

import BatchDetailsDialog
  from '@/features/batches/BatchDetailsDialog';

import batchService from '@/services/batchService';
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

  const [batches, setBatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [keyword, setKeyword] = useState('');
  const [rosterBatch, setRosterBatch] = useState(null);

  const [detailsBatch, setDetailsBatch] =
    useState(null);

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
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(getErrorMessage(requestError));
          setBatches([]);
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

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  function openAttendance(batch) {
    navigate('/trainer/attendance?batchId=' + encodeURIComponent(batch.id));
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
            disabled={loading}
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
              borderColor: 'divider',
            }}
          >
            <CardContent>
              <Stack spacing={2}>
                <Stack
                  direction="row"
                  useFlexGap
                  sx={{ flexWrap: 'wrap', alignItems: 'flex-start',
                    justifyContent: 'space-between', overflowWrap: 'anywhere',
                    '& > :first-child': { minWidth: 0, flex: '1 1 180px' } }}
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
                    variant="contained"
                    startIcon={<GroupsOutlined />}
                    onClick={() => setRosterBatch(batch)}
                  >
                    View Learners
                  </Button>

                  <Button
                    startIcon={<EventAvailableOutlined />}
                    onClick={() => openAttendance(batch)}
                  >
                    Attendance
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

      {!loading && !error && !filteredBatches.length && (
        <Alert severity="info">
          {batches.length
            ? 'No batches match your search.'
            : 'You do not have any currently assigned batches.'}
        </Alert>
      )}

      {import.meta.env.DEV && <TrainerChecks batches={batches} />}

      {rosterBatch && (
        <TrainerRosterDialog
          key={rosterBatch.id}
          batch={rosterBatch}
          onClose={() => setRosterBatch(null)}
          onAttendance={() => openAttendance(rosterBatch)}
        />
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