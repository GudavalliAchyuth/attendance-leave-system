import { Alert, Box, Card, CardContent, LinearProgress, Stack, Typography, ToggleButton, ToggleButtonGroup, useTheme } from '@mui/material';
import { CartesianGrid, Line, LineChart, ReferenceLine, Tooltip, XAxis, YAxis } from 'recharts';
import { useState } from 'react';
import dayjs from 'dayjs';
import ResponsiveChartCard from './ResponsiveChartCard';
import useAttendancePeriodTrend from '@/services/useAttendancePeriodTrend';

export default function AttendanceHistoricalTrend({ monthlyData, revision }) {
  const [period, setPeriod] = useState('monthly');
  const result = useAttendancePeriodTrend(revision, period);
  const theme = useTheme();
  const data = period === 'monthly' ? monthlyData : result.data;
  const target = data?.warningTarget;
  const rows = (data?.points ?? []).map(({ month, fromDate, toDate, summary }) => ({
    label: period === 'monthly' ? dayjs(`${month}-01`).format('MMM YYYY') : dayjs(fromDate).format('D MMM'),
    range: period === 'monthly' ? dayjs(`${month}-01`).format('MMM YYYY') : `${dayjs(fromDate).format('D MMM YYYY')} – ${dayjs(toDate).format('D MMM YYYY')}`,
    percentage: summary?.attendancePercentage ?? null,
    provisional: summary?.calculationComplete === false,
  }));
  const availableRows = rows.filter(row => Number.isFinite(row.percentage));
  const unavailableRows = rows.filter(row => !Number.isFinite(row.percentage));
  const hasTarget = Number.isFinite(target) && target >= 0 && target <= 100;
  return (
    <Stack spacing={2} sx={{ minWidth: 0 }}>
      <ToggleButtonGroup exclusive value={period} onChange={(_, value) => { if (value) setPeriod(value); }} size="small" aria-label="Attendance trend period" sx={{ alignSelf: 'flex-start', maxWidth: '100%' }}>
        <ToggleButton value="daily">Daily</ToggleButton>
        <ToggleButton value="weekly">Weekly</ToggleButton>
        <ToggleButton value="monthly">Monthly</ToggleButton>
      </ToggleButtonGroup>
      {period !== 'monthly' && result.loading ? <LinearProgress aria-label="Loading historical attendance" /> : period !== 'monthly' && result.error ? <Alert severity="warning">{result.error}</Alert> : <>
      <ResponsiveChartCard
        title={`${period[0].toUpperCase()}${period.slice(1)} attendance trend`}
        description="Weighted attendance across the selected periods."
        hasData={availableRows.length > 0}
        height={250}
      >
        <LineChart
          data={rows}
          margin={{
            top: 16,
            right: 24,
            bottom: 8,
            left: 0,
          }}
        >
          <CartesianGrid
            stroke={(theme.vars ?? theme).palette.divider}
            strokeDasharray="3 3"
            vertical={false}
          />

          <XAxis
            dataKey="label"
            tick={{
              fill: (theme.vars ?? theme).palette.text.secondary,
              fontSize: 11,
            }}
            tickLine={false}
            padding={{ left: 20, right: 20 }}
          />

          <YAxis
            domain={[0, 100]}
            ticks={[0, 25, 50, 75, 100]}
            tickFormatter={(value) => `${value}%`}
            tick={{
              fill: (theme.vars ?? theme).palette.text.secondary,
              fontSize: 12,
            }}
            tickLine={false}
            width={48}
          />

          <Tooltip
            cursor={{ stroke: "var(--mui-palette-text-secondary)", strokeOpacity: 0.5 }}
            content={({ active, payload }) => {
              const row = payload?.[0]?.payload;

              if (!active || !row) {
                return null;
              }

              return (
                <Card>
                  <CardContent>
                    <Typography fontWeight={600}>
                      {row.range}
                    </Typography>

                    <Typography variant="body2">
                      Attendance:{' '}
                      {Number.isFinite(row.percentage)
                        ? `${row.percentage.toFixed(2)}%`
                        : 'N/A'}
                    </Typography>

                    {row.provisional && (
                      <Typography
                        color="warning.main"
                        variant="caption"
                      >
                        Provisional attendance
                      </Typography>
                    )}
                  </CardContent>
                </Card>
              );
            }}
          />

          {hasTarget && (
            <ReferenceLine
              y={target}
              stroke={(theme.vars ?? theme).palette.warning.main}
              strokeDasharray="5 4"
              strokeWidth={1.5}
            />
          )}

          <Line
            type="linear"
            dataKey="percentage"
            name="Attendance"
            stroke={(theme.vars ?? theme).palette.primary.main}
            strokeWidth={2.5}
            connectNulls={false}
            isAnimationActive={false}
            dot={{
              r: 5,
              fill: (theme.vars ?? theme).palette.primary.main,
              stroke: (theme.vars ?? theme).palette.background.paper,
              strokeWidth: 2,
            }}
            activeDot={{ r: 7 }}
          />
        </LineChart>
      </ResponsiveChartCard>

      <Stack
        direction="row"
        spacing={2}
        useFlexGap
        justifyContent="center"
        flexWrap="wrap"
      >
        <Stack
          direction="row"
          spacing={0.75}
          alignItems="center"
        >
          <Box
            sx={{
              width: 10,
              height: 10,
              borderRadius: '50%',
              bgcolor: 'primary.main',
            }}
          />

          <Typography variant="caption">
            Attendance
          </Typography>
        </Stack>

        {hasTarget && (
          <Stack
            direction="row"
            spacing={0.75}
            alignItems="center"
          >
            <Box
              sx={{
                width: 20,
                borderTop: '2px dashed',
                borderColor: 'warning.main',
              }}
            />

            <Typography variant="caption">
              Required target: {target}%
            </Typography>
          </Stack>
        )}
      </Stack>

      {unavailableRows.length > 0 && (
        <Typography
          variant="caption"
          color="text.secondary"
        >
          No eligible attendance data for:{' '}
          {unavailableRows.map((row) => row.label).join(', ')}.
        </Typography>
      )}

      {rows.some((row) => row.provisional) && (
        <Alert severity="info">Selected periods include unresolved attendance. Percentages may change.</Alert>
      )}

      {availableRows.length === 1 && (
        <Typography
          variant="caption"
          color="text.secondary"
        >
          Only one period has eligible attendance records.
          A trend will develop as more data becomes available.
        </Typography>
      )}

      </>}
    </Stack>
  );
}
