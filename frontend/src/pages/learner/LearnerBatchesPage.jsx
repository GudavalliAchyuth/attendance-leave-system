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
  Typography,
} from '@mui/material';

import {
  SchoolOutlined,
  RefreshOutlined,
  CalendarMonthOutlined,
  PersonOutlined,
  FactCheckOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import PageHeader from '@/components/common/PageHeader';
import batchService from '@/services/batchService';

import { getErrorMessage } from '@/api/apiClient';

const WORKING_DAYS = {
  1: 'Monday',
  2: 'Tuesday',
  3: 'Wednesday',
  4: 'Thursday',
  5: 'Friday',
  6: 'Saturday',
  7: 'Sunday',
};

const STATUS_COLORS = {
  ACTIVE: 'success',
  COMPLETED: 'info',
  INACTIVE: 'default',
};

export default function LearnerBatchesPage() {
  const navigate = useNavigate();

  const [batches, setBatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadBatches() {
      setLoading(true);
      setError('');
      setBatches([]);

      try {
        const result =
          await batchService.getMyBatches({
            signal: controller.signal,
          });

        if (!controller.signal.aborted) {
          setBatches(
            Array.isArray(result)
              ? result
              : result?.content ?? []
          );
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

    loadBatches();

    return () => controller.abort();
  }, [reloadKey]);

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="My Batches"
        description="View your current batch, course schedule and assigned trainers."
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

      {loading && <LinearProgress />}

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              onClick={refresh}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {!loading && !error && batches.length === 0 && (
        <Alert severity="info">
          You do not have a currently assigned batch.
          Please contact your administrator for
          assignment information.
        </Alert>
      )}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: 'minmax(0, 1fr)',
            lg: 'repeat(2, minmax(0, 1fr))',
          },
          gap: 3,
        }}
      >
        {batches.map((batch) => (
          <Card key={batch.id} sx={{ minWidth: 0, overflowWrap: 'anywhere' }}>
            <CardContent>
              <Stack spacing={3}>
                <Stack
                  direction="row"
                  useFlexGap
                  sx={{ flexWrap: 'wrap', alignItems: 'flex-start',
                    justifyContent: 'space-between', overflowWrap: 'anywhere',
                    '& > :first-child': { minWidth: 0, flex: '1 1 180px' } }}
                  spacing={2}
                >
                  <Stack
                    direction="row"
                    alignItems="center"
                    spacing={2}
                  >
                    <SchoolOutlined
                      color="primary"
                      sx={{ fontSize: 40 }}
                    />

                    <Box>
                      <Typography
                        variant="h6"
                        fontWeight={700}
                      >
                        {batch.batchName}
                      </Typography>

                      <Typography
                        variant="body2"
                        color="text.secondary"
                      >
                        {batch.batchCode}
                      </Typography>
                    </Box>
                  </Stack>

                  <Chip
                    label={batch.status}
                    color={
                      STATUS_COLORS[batch.status] ??
                      'default'
                    }
                    size="small"
                  />
                </Stack>

                <Divider />

                <Box>
                  <Typography
                    variant="caption"
                    color="text.secondary"
                  >
                    Course
                  </Typography>

                  <Typography fontWeight={600}>
                    {batch.courseName}
                  </Typography>
                </Box>

                <Box
                  sx={{
                    display: 'grid',
                    gridTemplateColumns: {
                      xs: 'minmax(0, 1fr)',
                      sm: '1fr 1fr',
                    },
                    gap: 2,
                  }}
                >
                  <Box>
                    <Typography
                      variant="caption"
                      color="text.secondary"
                    >
                      Start Date
                    </Typography>

                    <Typography>
                      {batch.startDate}
                    </Typography>
                  </Box>

                  <Box>
                    <Typography
                      variant="caption"
                      color="text.secondary"
                    >
                      End Date
                    </Typography>

                    <Typography>
                      {batch.endDate || 'Open-ended'}
                    </Typography>
                  </Box>
                </Box>

                <Divider />

                <Box>
                  <Typography
                    variant="subtitle1"
                    fontWeight={600}
                    sx={{ mb: 1.5 }}
                  >
                    Working Days
                  </Typography>

                  <Stack
                    direction="row"
                    spacing={1}
                    useFlexGap
                    data-layout="working-days"
                    sx={{ flexWrap: 'wrap', minWidth: 0, rowGap: 1 }}
                  >
                    {(batch.workingDays ?? []).map(
                      (day) => (
                        <Chip
                          key={day}
                          label={WORKING_DAYS[day] ?? day}
                          color="primary"
                          variant="outlined"
                          size="small"
                        />
                      )
                    )}

                    {!batch.workingDays?.length && (
                      <Typography
                        variant="body2"
                        color="text.secondary"
                      >
                        No working days available.
                      </Typography>
                    )}
                  </Stack>
                </Box>

                <Divider />

                <Box>
                  <Typography
                    variant="subtitle1"
                    fontWeight={600}
                    sx={{ mb: 2 }}
                  >
                    Assigned Trainers
                  </Typography>

                  <Stack spacing={1.5}>
                    {(batch.trainers ?? []).map(
                      (trainer) => (
                        <Stack
                          key={trainer.id}
                          direction="row"
                          useFlexGap
                          spacing={1.5}
                          sx={{
                            flexWrap: 'wrap',
                            alignItems: 'center',
                            p: 1.5,
                            border: 1,
                            borderColor: 'divider',
                            borderRadius: 2,
                          }}
                        >
                          <PersonOutlined color="primary" />

                          <Box sx={{ minWidth: 0, flex: '1 1 120px' }}>
                            <Typography fontWeight={600}>
                              {trainer.fullName}
                            </Typography>

                            <Typography
                              variant="caption"
                              color="text.secondary"
                            >
                              {trainer.trainerCode}
                              {' • '}
                              {trainer.specialization ||
                                'Trainer'}
                            </Typography>
                          </Box>

                          <Chip
                            label={
                              trainer.active
                                ? 'Active'
                                : 'Inactive'
                            }
                            color={
                              trainer.active
                                ? 'success'
                                : 'default'
                            }
                            size="small"
                            variant="outlined"
                          />
                        </Stack>
                      )
                    )}

                    {!batch.trainers?.length && (
                      <Alert severity="info">
                        No trainer information available.
                      </Alert>
                    )}
                  </Stack>
                </Box>

                <Divider />

                <Stack
                  direction="row"
                  spacing={1}
                  useFlexGap
                  sx={{
                    flexWrap: 'wrap',
                    '& > button': { flex: '1 1 160px', minWidth: 0 },
                  }}
                >
                  <Button
                    variant="contained"
                    startIcon={<FactCheckOutlined />}
                    onClick={() =>
                      navigate('/learner/attendance')
                    }
                  >
                    My Attendance
                  </Button>

                  <Button
                    variant="outlined"
                    startIcon={<CalendarMonthOutlined />}
                    onClick={() =>
                      navigate('/learner/calendar')
                    }
                  >
                    View Calendar
                  </Button>
                </Stack>
              </Stack>
            </CardContent>
          </Card>
        ))}
      </Box>
    </Stack>
  );
}