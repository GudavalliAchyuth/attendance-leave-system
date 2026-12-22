export const reasons = {
  NO_BATCH: 'You are not in a batch on this date.',
  OUTSIDE_BATCH: 'This date is outside your batch period.',
  DAY_OFF: 'Your batch has no class on this day.',
  HOLIDAY: 'This date is a holiday.',
  BEFORE_ENROLLMENT: 'This date is before your enrollment.',
  PAST: 'Your academy does not accept leave for past dates.',
  PENDING: 'You already have a pending leave request on this date.',
  APPROVED: 'You already have approved leave on this date.',
};

export function summarize(calendar, start, end, half) {
  if (!start || !end) return { issue: 'Choose an available working day.' };
  const total = (Date.parse(end) - Date.parse(start)) / 86400000 + 1;
  if (!Number.isInteger(total) || total < 1 || total > 366 || (half && total !== 1)) {
    return { issue: 'Choose a valid date range of up to 366 days.' };
  }
  if (!calendar?.excluded || calendar.from > start || calendar.to < end) return null;
  const skipped = Object.entries(calendar.excluded).filter(([d]) => d >= start && d <= end);
  const conflict = skipped.find(([, code]) => ['APPROVED', 'PENDING', 'BEFORE_ENROLLMENT', 'PAST'].includes(code));
  const blocked = conflict || skipped.find(([date]) => date === start || date === end);
  if (blocked) return { date: blocked[0], issue: reasons[blocked[1]] || 'Choose another date.' };
  const working = calendar.available.filter(date => date >= start && date <= end);
  if (!working.length || working.length + skipped.length !== total) {
    return { issue: 'Unable to confirm all dates. Choose your dates again.' };
  }
  return { days: half ? 0.5 : working.length, skipped };
}

export function dayRanges(dates) {
  const ranges = [];
  for (const date of dates) {
    const day = Number(date.slice(-2));
    const last = ranges.at(-1);
    if (last && last.end + 1 === day) last.end = day;
    else ranges.push({ start: day, end: day });
  }
  return ranges.map(({ start, end }) => start === end ? String(start) : start + '–' + end).join(', ');
}
