import { useState } from 'react';

import {
  Box,
  Button,
  ButtonBase,
  Card,
  CardContent,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  Typography,
} from '@mui/material';

import { alpha } from '@mui/material/styles';

import dayjs from 'dayjs';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

import LeaveStatusChip
  from '@/features/leaves/LeaveStatusChip';

const WEEKDAYS = [
  'Mon',
  'Tue',
  'Wed',
  'Thu',
  'Fri',
  'Sat',
  'Sun',
];

const DAY_STYLES = {
  PRESENT: {
    label: 'Present',
    short: 'P',
    color: '#16a34a',
  },
  ABSENT: {
    label: 'Absent',
    short: 'A',
    color: '#dc2626',
  },
  LATE: {
    label: 'Late',
    short: 'L',
    color: '#d97706',
  },
  ON_LEAVE: {
    label: 'On Leave',
    short: 'OL',
    color: '#0284c7',
  },
  PENDING: {
    label: 'Pending Attendance',
    short: 'PA',
    color: '#64748b',
  },
  PENDING_LEAVE: {
    label: 'Pending Leave',
    short: 'PL',
    color: '#9333ea',
  },
  HOLIDAY: {
    label: 'Holiday',
    short: 'H',
    color: '#0891b2',
  },
  NON_WORKING: {
    label: 'Non-working Day',
    short: 'NW',
    color: '#94a3b8',
  },
  UNASSIGNED: {
    label: 'Not Assigned',
    short: 'NA',
    color: '#64748b',
  },
  FUTURE: {
    label: 'Future Working Day',
    short: 'F',
    color: '#64748b',
  },
  UNKNOWN: {
    label: 'Unavailable',
    short: '—',
    color: '#94a3b8',
  },
};

function resolveDayStyle(day) {
  if (!day) return DAY_STYLES.UNKNOWN;

  if (day.holiday) {
    return DAY_STYLES.HOLIDAY;
  }

  if (!day.assigned) {
    return DAY_STYLES.UNASSIGNED;
  }

  if (!day.workingDay) {
    return DAY_STYLES.NON_WORKING;
  }

  if (day.leaveStatus === 'PENDING') {
    return DAY_STYLES.PENDING_LEAVE;
  }

  if (
    day.leaveStatus === 'APPROVED' &&
    Number(day.leaveFraction) === 1
  ) {
    return DAY_STYLES.ON_LEAVE;
  }

  if (day.futureDate) {
    return DAY_STYLES.FUTURE;
  }

  return (
    DAY_STYLES[day.attendanceStatus] ??
    DAY_STYLES.UNKNOWN
  );
}

function Detail({ label, value }) {
  return (
    <Box>
      <Typography
        variant="caption"
        color="text.secondary"
      >
        {label}
      </Typography>

      <Typography
        variant="body2"
        sx={{
          overflowWrap: 'anywhere',
          whiteSpace: 'pre-wrap',
        }}
      >
        {value ?? '—'}
      </Typography>
    </Box>
  );
}

export default function AttendanceCalendar({
  month,
  days = [],
}) {
  const [selectedDate, setSelectedDate] =
    useState(null);

  const firstDay = dayjs(`${month}-01`);
  const totalDays = firstDay.daysInMonth();

  const offset = (firstDay.day() + 6) % 7;

  const totalCells =
    Math.ceil((offset + totalDays) / 7) * 7;

  const today = dayjs().format('YYYY-MM-DD');

  const daysByDate = new Map(
    days.map((day) => [day.date, day])
  );

  const selectedDay =
    daysByDate.get(selectedDate);

  const cells = Array.from(
    { length: totalCells },
    (_, index) => {
      const dayNumber = index - offset + 1;

      if (
        dayNumber < 1 ||
        dayNumber > totalDays
      ) {
        return null;
      }

      const date = firstDay
        .date(dayNumber)
        .format('YYYY-MM-DD');

      return {
        date,
        dayNumber,
        information: daysByDate.get(date),
      };
    }
  );

  return (
    <Stack spacing={2}>
      <Card>
        <CardContent
          sx={{
            p: { xs: 1, sm: 2 },
          }}
        >
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns:
                'repeat(7, minmax(0, 1fr))',
              gap: { xs: 0.5, sm: 1 },
            }}
          >
            {WEEKDAYS.map((day) => (
              <Typography
                key={day}
                textAlign="center"
                fontWeight={600}
                color="text.secondary"
                sx={{
                  py: 1,
                  fontSize: {
                    xs: '0.7rem',
                    sm: '0.875rem',
                  },
                }}
              >
                {day}
              </Typography>
            ))}

            {cells.map((cell, index) => {
              if (!cell) {
                return (
                  <Box
                    key={`empty-${index}`}
                    sx={{
                      minHeight: {
                        xs: 65,
                        sm: 100,
                      },
                    }}
                  />
                );
              }

              const information =
                cell.information;

              const style =
                resolveDayStyle(information);

              const halfDay =
                Number(information?.leaveFraction)
                === 0.5;

              const isToday =
                cell.date === today;

              return (
                <ButtonBase
                  key={cell.date}
                  disabled={!information}
                  aria-label={
                    `${cell.date}, ${style.label}` +
                    (halfDay ? ', Half-day leave' : '')
                  }
                  onClick={() =>
                    setSelectedDate(cell.date)
                  }
                  sx={{
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'flex-start',
                    justifyContent: 'flex-start',
                    minWidth: 0,
                    overflowWrap: 'anywhere',
                    '& > .MuiTypography-root': { maxWidth: '100%' },
                    minHeight: {
                      xs: 65,
                      sm: 100,
                    },
                    p: {
                      xs: 0.5,
                      sm: 1,
                    },
                    border: isToday ? 2 : 1,
                    borderColor: isToday
                      ? 'primary.main'
                      : alpha(style.color, 0.35),
                    borderRadius: 1.5,
                    bgcolor: alpha(
                      style.color,
                      information?.holiday ? 0.20 : 0.08
                    ),
                    textAlign: 'left',
                    '&:hover': {
                      bgcolor: alpha(
                        style.color,
                        information?.holiday ? 0.30 : 0.16
                      ),
                    },
                    '&.Mui-focusVisible': {
                      outline: '2px solid',
                      outlineColor: 'primary.main',
                      outlineOffset: 2,
                    },
                  }}
                >
                  <Typography
                    fontWeight={700}
                    sx={{
                      fontSize: {
                        xs: '0.8rem',
                        sm: '1rem',
                      },
                      color: isToday
                        ? 'primary.main'
                        : 'text.primary',
                    }}
                  >
                    {cell.dayNumber}
                  </Typography>

                  <Typography
                    sx={{
                      mt: 0.5,
                      color: style.color,
                      fontWeight: 600,
                      fontSize: {
                        xs: '0.65rem',
                        sm: '0.75rem',
                      },
                      display: {
                        xs: 'none',
                        sm: 'block',
                      },
                      overflowWrap: 'anywhere',
                    }}
                  >
                    {style.label}
                  </Typography>

                  <Typography
                    sx={{
                      mt: 0.5,
                      color: style.color,
                      fontWeight: 700,
                      fontSize: '0.7rem',
                      display: {
                        xs: 'block',
                        sm: 'none',
                      },
                    }}
                  >
                    {style.short}
                  </Typography>

                  {information?.holiday && (
                    <Typography
                      sx={{
                        mt: 0.5,
                        color: DAY_STYLES.HOLIDAY.color,
                        fontWeight: 600,
                        fontSize: {
                          xs: '0.6rem',
                          sm: '0.75rem',
                        },
                        overflowWrap: 'anywhere',
                        maxWidth: '100%',
                      }}
                    >
                      {information.holidayName ||
                        'Scheduled Holiday'}
                    </Typography>
                  )}

                  {halfDay && (
                    <Typography
                      sx={{
                        mt: 0.5,
                        color: 'info.main',
                        fontSize: {
                          xs: '0.6rem',
                          sm: '0.7rem',
                        },
                      }}
                    >
                      ½ Leave
                    </Typography>
                  )}
                </ButtonBase>
              );
            })}
          </Box>
        </CardContent>
      </Card>

      <Card>
        <CardContent>
          <Typography
            variant="subtitle1"
            fontWeight={600}
            sx={{ mb: 2 }}
          >
            Calendar Legend
          </Typography>

          <Stack
            data-layout="calendar-legend"
            sx={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 180px), 1fr))',
              columnGap: 2,
              rowGap: 1.5,
              alignItems: 'center',
              overflowWrap: 'anywhere',
            }}
          >
            {Object.entries(DAY_STYLES)
              .filter(([key]) => key !== 'UNKNOWN')
              .map(([key, style]) => (
                <Stack
                  key={key}
                  direction="row"
                  sx={{ alignItems: 'center', minWidth: 0 }}
                  spacing={1}
                >
                  <Box
                    sx={{
                      width: 12,
                      height: 12,
                      flexShrink: 0,
                      borderRadius: 0.5,
                      bgcolor: style.color,
                    }}
                  />

                  <Typography variant="caption">
                    {style.short}
                    {' — '}
                    {style.label}
                  </Typography>
                </Stack>
              ))}

            <Typography
              variant="caption"
              color="info.main"
            >
              ½ Leave — Approved Half-day Leave
            </Typography>
          </Stack>
        </CardContent>
      </Card>

      {selectedDay && (
        <Dialog
          open
          fullWidth
          maxWidth="sm"
          onClose={() => setSelectedDate(null)}
        >
          <DialogTitle>
            {dayjs(selectedDay.date).format(
              'dddd, DD MMMM YYYY'
            )}
          </DialogTitle>

          <DialogContent dividers>
            <Stack spacing={2}>
              <Detail
                label="Day Status"
                value={
                  resolveDayStyle(selectedDay).label
                }
              />

              <Detail
                label="Batch"
                value={
                  selectedDay.batchName ||
                  'Not Assigned'
                }
              />

              <Detail
                label="Working Day"
                value={
                  selectedDay.workingDay
                    ? 'Yes'
                    : 'No'
                }
              />

              {selectedDay.holiday && (
                <Detail
                  label="Holiday"
                  value={
                    selectedDay.holidayName ||
                    'Scheduled Holiday'
                  }
                />
              )}

              {selectedDay.attendanceStatus && (
                <Box>
                  <Typography
                    variant="caption"
                    color="text.secondary"
                    display="block"
                    sx={{ mb: 0.5 }}
                  >
                    Attendance Status
                  </Typography>

                  <AttendanceStatusChip
                    status={
                      selectedDay.attendanceStatus
                    }
                    leaveFraction={
                      selectedDay.leaveFraction
                    }
                  />
                </Box>
              )}

              {selectedDay.leaveStatus && (
                <Box>
                  <Typography
                    variant="caption"
                    color="text.secondary"
                    display="block"
                    sx={{ mb: 0.5 }}
                  >
                    Leave Status
                  </Typography>

                  <LeaveStatusChip
                    status={selectedDay.leaveStatus}
                  />
                </Box>
              )}

              {Number(selectedDay.leaveFraction) > 0 && (
                <Detail
                  label="Approved Leave Duration"
                  value={
                    `${selectedDay.leaveFraction} day(s)`
                  }
                />
              )}

              <Detail
                label="Remarks"
                value={selectedDay.remarks || 'None'}
              />
            </Stack>
          </DialogContent>

          <DialogActions>
            <Button
              onClick={() => setSelectedDate(null)}
            >
              Close
            </Button>
          </DialogActions>
        </Dialog>
      )}
    </Stack>
  );
}