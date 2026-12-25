import { useEffect, useState } from 'react';
import { Alert, Box, Button, Card, CardContent, LinearProgress, Stack, Typography } from '@mui/material';
import { alpha } from '@mui/material/styles';
import dayjs from 'dayjs';
import dashboardService from '@/services/dashboardService';
import { getErrorMessage } from '@/api/apiClient';

const styles = {
  PRESENT: ['Present', 'P', '#16a34a'],
  ABSENT: ['Absent', 'A', '#dc2626'],
  LATE: ['Late', 'L', '#d97706'],
  ON_LEAVE: ['Approved leave', 'OL', '#0284c7'],
  PENDING: ['Pending attendance', 'PA', '#64748b'],
  HOLIDAY: ['Holiday', 'H', '#0891b2'],
  NON_WORKING: ['Non-working', 'NW', '#64748b'],
  UNASSIGNED: ['Not assigned', 'NA', '#64748b'],
  FUTURE: ['Future working day', 'F', '#64748b'],
  UNKNOWN: ['Unavailable', '—', '#64748b'],
};

function statusOf(day) {
  if (!day) return 'UNKNOWN';
  if (day.holiday) return 'HOLIDAY';
  if (!day.assigned) return 'UNASSIGNED';
  if (!day.workingDay) return 'NON_WORKING';
  if (day.leaveStatus === 'APPROVED' && Number(day.leaveFraction) === 1) return 'ON_LEAVE';
  if (day.futureDate) return 'FUTURE';
  return Object.hasOwn(styles, day.attendanceStatus) ? day.attendanceStatus : day.attendanceStatus == null ? 'PENDING' : 'UNKNOWN';
}

export default function LearnerCalendarPreview({ dashboardDate, revision, onOpenCalendar, onTodayChange }) {
  const month = dashboardDate.slice(0, 7);
  const [result, setResult] = useState(null);
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    let active = true;
    dashboardService.getLearnerCalendar(month).then(
      (data) => { if (active) setResult({ month, revision, retry, data }); },
      (error) => { if (active) setResult({ month, revision, retry, error: getErrorMessage(error) }); },
    );
    return () => { active = false; };
  }, [month, revision, retry]);
  const current = result?.month === month && result?.revision === revision && result?.retry === retry ? result : null;
  const first = dayjs(`${month}-01`);
  const offset = (first.day() + 6) % 7;
  const days = new Map((current?.data?.days ?? []).map((day) => [day.date, day]));
  const today = days.get(dashboardDate);
  useEffect(() => {
    onTodayChange?.({ date: dashboardDate, revision, day: today ?? null });
  }, [dashboardDate, revision, today, onTodayChange]);
  const used = new Set();
  const cells = Array.from({ length: offset + first.daysInMonth() }, (_, index) => {
    const number = index - offset + 1;
    if (number < 1) return null;
    const date = first.date(number).format('YYYY-MM-DD');
    const day = days.get(date);
    const status = statusOf(day);
    used.add(status);
    return { number, date, day, status };
  });
  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ xs: 'stretch', sm: 'center' }} spacing={1}>
            <Box><Typography variant="h6">Attendance Calendar</Typography><Typography color="text.secondary" variant="body2">{first.format('MMMM YYYY')}</Typography></Box>
            <Button onClick={onOpenCalendar} variant="outlined">View full calendar</Button>
          </Stack>
          {!current && <LinearProgress />}
          {current?.error && <Alert severity="error" action={<Button color="inherit" onClick={() => setRetry((value) => value + 1)}>Retry</Button>}>{current.error}</Alert>}
          {current?.data && <>
            <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: { xs: 0.5, sm: 1 }, width: '100%', minWidth: 0 }}>
              {['Mon','Tue','Wed','Thu','Fri','Sat','Sun'].map((name) => <Typography key={name} variant="caption" textAlign="center" color="text.secondary">{name}</Typography>)}
              {cells.map((cell, index) => {
                if (!cell) return <Box key={`blank-${index}`} />;
                const [label, short, color] = styles[cell.status];
                const half = cell.day?.leaveStatus === 'APPROVED' && Number(cell.day.leaveFraction) === 0.5;
                const pendingLeave = cell.day?.leaveStatus === 'PENDING';
                const detail = `${cell.date}: ${label}${cell.day?.holidayName ? ` (${cell.day.holidayName})` : ''}${half ? ', half-day approved leave' : ''}${pendingLeave ? ', leave request pending' : ''}`;
                return <Box key={cell.date} title={detail} aria-label={detail} role="img" sx={{ minWidth: 0, minHeight: { xs: 42, sm: 54, md: 64, lg: 72 }, borderRadius: 1, border: '1px solid', borderColor: cell.date === dashboardDate ? 'primary.main' : 'divider', bgcolor: alpha(color, 0.14), display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}>
                  <Typography
                    variant="body2"
                    fontWeight={700}
                    sx={{ fontSize: { xs: '0.8rem', md: '1rem' } }}
                    >
                      {cell.number}
                    </Typography>
                  <Typography variant="caption" sx={{ fontSize: '0.65rem', lineHeight: 1.2 }}>{short}{half ? '½' : ''}{pendingLeave ? '*' : ''}</Typography>
                </Box>;
              })}
            </Box>
            <Stack direction="row" useFlexGap flexWrap="wrap" spacing={1.5}>
              {[...used].map((status) => <Stack key={status} direction="row" spacing={0.5} alignItems="center"><Box sx={{ width: 10, height: 10, borderRadius: 0.5, bgcolor: styles[status][2] }} /><Typography variant="caption">{styles[status][1]}: {styles[status][0]}</Typography></Stack>)}
            </Stack>
            <Typography variant="caption" color="text.secondary">½ = approved half-day leave; * = pending leave request. Open the full calendar for record details.</Typography>
          </>}
        </Stack>
      </CardContent>
    </Card>
  );
}
