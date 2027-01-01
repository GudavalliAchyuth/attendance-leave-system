import { useEffect, useState } from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  IconButton,
  LinearProgress,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';

import {
  ChevronLeft,
  ChevronRight,
  RefreshOutlined,
  CalendarTodayOutlined,
  PercentOutlined,
  CheckCircleOutlined,
  CancelOutlined,
  AccessTimeOutlined,
  EventAvailableOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import PageHeader from '@/components/common/PageHeader';
import KpiCard from '@/components/common/KpiCard';

import AttendanceCalendar
  from '@/features/attendance/AttendanceCalendar';

import dashboardService
  from '@/services/dashboardService';

import { getErrorMessage } from '@/api/apiClient';

export default function LearnerCalendarPage() {
  const currentMonth =
    dayjs().format('YYYY-MM');

  const [month, setMonth] =
    useState(currentMonth);

  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [reloadKey, setReloadKey] =
    useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadCalendar() {
      setLoading(true);
      setError('');
      setData(null);

      try {
        const result =
          await dashboardService.getLearnerCalendar(
            month
          );

        if (!controller.signal.aborted) {
          setData(result);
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

    loadCalendar();

    return () => controller.abort();
  }, [month, reloadKey]);

  function changeMonth(value) {
    if (value === month) return;

    if (!/^\d{4}-\d{2}$/.test(value)) {
      return;
    }

    const [year, monthNumber] =
      value.split('-').map(Number);

    if (
      year < 1900 ||
      year > 9999 ||
      monthNumber < 1 ||
      monthNumber > 12
    ) {
      return;
    }

    setData(null);
    setLoading(true);
    setMonth(value);
  }

  function moveMonth(amount) {
    const nextMonth = dayjs(`${month}-01`)
      .add(amount, 'month')
      .format('YYYY-MM');

    changeMonth(nextMonth);
  }

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  const summary = data?.summary;

  const metrics = [
    {
      title: 'Attendance Percentage',
      value:
        summary?.attendancePercentage == null
          ? '—'
          : `${Number(
              summary.attendancePercentage
            ).toFixed(2)}%`,
      icon: PercentOutlined,
      color: '#2563eb',
    },
    {
      title: 'Present Days',
      value: summary?.presentDays,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Absent Days',
      value: summary?.absentDays,
      icon: CancelOutlined,
      color: '#dc2626',
    },
    {
      title: 'Late Days',
      value: summary?.lateDays,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'Approved Leave Days',
      value: summary?.approvedLeaveDays,
      icon: EventAvailableOutlined,
      color: '#0284c7',
    },
    {
      title: 'Pending Days',
      value: summary?.pendingDays,
      icon: CalendarTodayOutlined,
      color: '#64748b',
    },
  ];

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Attendance Calendar"
        description="View your monthly attendance, approved leave, holidays and working days."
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

      <Card>
        <CardContent>
          <Stack
            direction={{
              xs: 'column',
              md: 'row',
            }}
            useFlexGap
            sx={{ flexWrap: 'wrap' }}
            justifyContent="space-between"
            alignItems={{
              xs: 'stretch',
              md: 'center',
            }}
            spacing={2}
          >
            <Stack
              direction="row"
              alignItems="center"
              justifyContent="space-between"
              spacing={1}
            >
              <Tooltip title="Previous month">
                <IconButton
                  aria-label="Previous month"
                  onClick={() => moveMonth(-1)}
                >
                  <ChevronLeft />
                </IconButton>
              </Tooltip>

              <Typography
                variant="h6"
                fontWeight={700}
                textAlign="center"
              >
                {dayjs(`${month}-01`).format(
                  'MMMM YYYY'
                )}
              </Typography>

              <Tooltip title="Next month">
                <IconButton
                  aria-label="Next month"
                  onClick={() => moveMonth(1)}
                >
                  <ChevronRight />
                </IconButton>
              </Tooltip>
            </Stack>

            <Stack
              direction={{
                xs: 'column',
                sm: 'row',
              }}
              spacing={1}
            >
              <TextField
                type="month"
                label="Select Month"
                value={month}
                size="small"
                onChange={(event) =>
                  changeMonth(event.target.value)
                }
                slotProps={{
                  inputLabel: {
                    shrink: true,
                  },
                }}
              />

              <Button
                variant="outlined"
                startIcon={<CalendarTodayOutlined />}
                onClick={() =>
                  changeMonth(currentMonth)
                }
              >
                Current Month
              </Button>
            </Stack>
          </Stack>
        </CardContent>
      </Card>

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
        {metrics.map((metric) => (
          <KpiCard
            key={metric.title}
            {...metric}
            loading={loading}
          />
        ))}
      </Box>

      {summary?.calculationComplete === false && (
        <Alert severity="warning">
          Attendance calculation is provisional
          because some records remain pending.
        </Alert>
      )}

      {data && (
        <>
          <Alert severity="info">
            Select a date in the calendar to view
            its attendance status, leave details,
            batch information and remarks.
          </Alert>

          <AttendanceCalendar
            key={month}
            month={month}
            days={data.days ?? []}
          />
        </>
      )}
    </Stack>
  );
}