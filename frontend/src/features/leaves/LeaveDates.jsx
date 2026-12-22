import { useState } from 'react';
import { Alert, Box, Button, Stack, Typography } from '@mui/material';
import dayjs from 'dayjs';
import useCalendar from './useCalendar';
import { reasons, dayRanges } from './leaveDays';

const iso = date => date.format('YYYY-MM-DD');
const label = date => dayjs(date).format('D MMM YYYY');

export default function LeaveDates({ half, start, end, onChoose, disabled, version, retry }) {
  const [field, setField] = useState('start');
  const [month, setMonth] = useState(() => start ? iso(dayjs(start).startOf('month')) : '');
  const [expanded, setExpanded] = useState(true);
  const selectingEnd = !half && field === 'end' && Boolean(start);
  const selected = selectingEnd ? end : start;
  const last = month ? iso(dayjs(month).endOf('month')) : '';
  const result = useCalendar(month, last, version);
  const data = result?.data;
  const first = data && dayjs(data.from);
  const limit = selectingEnd ? iso(dayjs(start).add(365, 'day')) : '';
  const minimum = selectingEnd ? start : data?.earliest;
  const open = (part, date) => {
    setMonth(date ? iso(dayjs(date).startOf('month')) : '');
    setField(part);
    setExpanded(true);
  };
  const pick = date => {
    onChoose(selectingEnd ? 'end' : 'start', date);
    if (selectingEnd || half) setExpanded(false);
    else setField('end');
  };
  const dates = data ? Array.from({ length: first.daysInMonth() }, (_, i) => iso(first.date(i + 1))) : [];
  const unavailable = date => {
    if (date < minimum && selectingEnd) return 'Choose a date on or after the start date.';
    if (limit && date > limit) return 'Choose up to 366 calendar days.';
    return data.available.includes(date) ? '' : reasons[data.excluded[date]] || 'Unavailable';
  };
  const entries = dates.map(date => ({ date, why: unavailable(date) }));
  const hasDates = entries.some(d => !d.why);

  return (
    <Stack spacing={1}>
      <Stack direction="row" spacing={1}>
        <Button type="button" fullWidth variant={expanded && !selectingEnd ? 'contained' : 'outlined'}
          disabled={disabled} onClick={() => open('start', start)}>
          {half ? 'Date' : 'From'} · {start ? label(start) : 'Select'}
        </Button>
        {!half && (
          <Button type="button" fullWidth variant={expanded && selectingEnd ? 'contained' : 'outlined'}
            disabled={disabled || !start} onClick={() => open('end', end)}>
            To · {end ? label(end) : 'Select'}
          </Button>
        )}
      </Stack>
      {expanded && !result && <Typography role="status">Checking your schedule…</Typography>}
      {expanded && result?.failed && (
        <Alert severity="error" action={<Button disabled={disabled} onClick={retry}>Retry</Button>}>
          Could not load your schedule.
        </Alert>
      )}
      {expanded && data && (
        <Box sx={{ p: 1, border: 1, borderColor: 'divider', borderRadius: 2 }}>
          <Stack direction="row" alignItems="center" justifyContent="space-between">
            <Button aria-label="Previous month" disabled={disabled || data.from <= minimum || data.from <= '0001-01-01'}
              onClick={() => setMonth(iso(first.subtract(1, 'month')))}>‹</Button>
            <Typography fontWeight={600} aria-live="polite">{first.format('MMMM YYYY')}</Typography>
            <Button aria-label="Next month" disabled={disabled || data.to >= '9999-12-31' || Boolean(limit && data.to >= limit)}
              onClick={() => setMonth(iso(first.add(1, 'month')))}>›</Button>
          </Stack>
          <Typography variant="body2" align="center" sx={{ mb: 1 }}>
            {selectingEnd ? 'Choose an end date or keep one day.' : 'Choose a working day.'}
          </Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(7,minmax(0,1fr))', gap: 0.25 }}>
            {['Mo','Tu','We','Th','Fr','Sa','Su'].map(d =>
              <Typography variant="caption" align="center" key={d}>{d}</Typography>)}
            {entries.map(({ date, why }, i) => (
              <Box key={date} title={why} sx={{ gridColumn: i === 0 ? (first.day() + 6) % 7 + 1 : 'auto' }}>
                <Button disabled={disabled || Boolean(why)} onClick={() => pick(date)}
                  aria-label={why ? label(date) + '. ' + why : label(date)}
                  aria-pressed={date === selected}
                  variant={date === start || date === end ? 'contained' : 'text'}
                  sx={{ minWidth: 0, width: '100%', padding: 0, minHeight: 36,
                    ...(date > start && date < end && !why && { bgcolor: 'action.selected' }),
                    ...(date === data.today && { border: 1, borderColor: 'primary.main' }) }}>
                  {i + 1}
                </Button>
              </Box>
            ))}
          </Box>
          {selectingEnd && (
            <Button fullWidth disabled={disabled} onClick={() => setExpanded(false)}>
              {start === end ? 'Keep one day' : 'Keep selected dates'}
            </Button>
          )}
          {!hasDates && <Alert severity="info">No available dates this month.</Alert>}
          {Object.entries(reasons).map(([code, message]) => {
            const days = dates.filter(d => data.excluded[d] === code);
            if (!days.length) return null;
            return <Typography key={code} component="div" variant="caption" color="text.secondary" sx={{ mt: 0.5 }}>
              <strong>{days.length === dates.length ? 'All dates' : dayRanges(days)}</strong>
              {' · '}{message}
            </Typography>;
          })}
        </Box>
      )}
    </Stack>
  );
}
