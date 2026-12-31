import { useState } from 'react';
import TrainerLearnerDialog from './TrainerLearnerDialog';
import {
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  Tooltip,
  Typography,
} from '@mui/material';

function AttendancePercentage({ value }) {
  if (
    value == null ||
    !Number.isFinite(Number(value))
  ) {
    return (
      <Typography
        variant="body2"
        color="text.secondary"
      >
        N/A
      </Typography>
    );
  }

  const percentage = Number(value);

  const progress = Math.min(
    100,
    Math.max(0, percentage)
  );

  return (
    <Stack
      spacing={0.5}
      sx={{ minWidth: 0, width: '100%', maxWidth: 160 }}
    >
      <Typography
        variant="body2"
        fontWeight={700}
        color="primary.main"
        sx={{ whiteSpace: 'nowrap', overflowWrap: 'normal', fontVariantNumeric: 'tabular-nums' }}
      >
        {percentage.toFixed(2)}%
      </Typography>

      <LinearProgress
        variant="determinate"
        value={progress}
        aria-label="Attendance percentage"
        sx={{
          height: 6,
          borderRadius: 4,
        }}
      />
    </Stack>
  );
}

export default function LearnerReportTable({
  data,
  trainerMonth,
  page = 0,
  pageSize = 20,
  loading = false,
  onPageChange,
  onPageSizeChange,
  showLearner = true,
  paginated = true,
  title = 'Learner Attendance Statistics',
}) {
  const [target, setTarget] = useState(null);
  const records = Array.isArray(data)
    ? data
    : data?.content ?? [];

  const totalElements = Array.isArray(data)
    ? data.length
    : data?.totalElements ?? 0;

  const maximumPage = Math.max(
    0,
    Math.ceil(totalElements / pageSize) - 1
  );

  const displayPage = Math.min(
    page,
    maximumPage
  );

  const columnCount = showLearner ? 16 : 14;

  return (
    <Card sx={{ minWidth: 0 }} className={showLearner ? undefined : 'individual-grid individual-breakdown'}>
      <CardContent>
        <Stack spacing={0.5}>
          <Typography
            variant="h6"
            fontWeight={600}
          >
            {title}
          </Typography>

          <Typography
            variant="body2"
            color="text.secondary"
          >
            {totalElements} report row(s)
          </Typography>
        </Stack>
      </CardContent>

      {target && target.month === trainerMonth && (
        <TrainerLearnerDialog target={target} onClose={() => setTarget(null)} />
      )}
      {loading && <LinearProgress />}

      <TableContainer
        className={showLearner ? 'adaptive-list width-1780' : undefined}
        sx={{
          maxWidth: '100%',
          maxHeight: 'none',
          overflowX: 'auto',
        }}
      >
        <Table
          size="small"
          sx={{
            minWidth: showLearner ? 1700 : 1450,
          }}
        >
          <TableHead>
            <TableRow>
              <TableCell>No.</TableCell>

              {showLearner && (
                <>
                  <TableCell>
                    Learner Code
                  </TableCell>

                  <TableCell>
                    Learner Name
                  </TableCell>
                </>
              )}

              <TableCell>Batch</TableCell>

              <TableCell align="right">
                Working Days
              </TableCell>

              <TableCell align="right">
                Present
              </TableCell>

              <TableCell align="right">
                Absent
              </TableCell>

              <TableCell align="right">
                Late
              </TableCell>

              <TableCell align="right">
                Pending
              </TableCell>

              <TableCell align="right">
                Full-day Leave
              </TableCell>

              <TableCell align="right">
                Half-day Leave
              </TableCell>

              <TableCell align="right">
                Approved Leave
              </TableCell>

              <TableCell align="right">
                Eligible Days
              </TableCell>

              <TableCell align="right">
                Attended Days
              </TableCell>

              <TableCell>
                Attendance %
              </TableCell>

              <TableCell>
                Calculation Status
              </TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {records.map((record, index) => (
              <TableRow
                key={
                  `${record.learner?.id ?? 'own'}-` +
                  `${record.batch?.id ?? 'all'}-` +
                  `${index}`
                }
                hover
              >
                <TableCell data-label="No.">
                  {(paginated
                    ? page * pageSize
                    : 0) + index + 1}
                </TableCell>

                {showLearner && (
                  <>
                    <TableCell data-label="Learner Code">
                      {record.learner?.learnerCode ||
                        '—'}
                    </TableCell>

                    <TableCell data-label="Learner Name">
                      <Typography
                        variant="body2"
                        fontWeight={600}
                      >
                        {record.learner?.fullName ||
                          '—'}
                      </Typography>
                      {trainerMonth && (
                        <Button size="small" disabled={loading}
                          aria-label={'View report for ' + record.learner.learnerCode}
                          onClick={() => setTarget({
                            month: trainerMonth, learnerId: record.learner.id, batchId: record.batch.id,
                          })}>
                          View report
                        </Button>
                      )}
                    </TableCell>
                  </>
                )}

                <TableCell data-label="Batch">
                  <Typography variant="body2">
                    {record.batch?.batchName ||
                      'All Batches'}
                  </Typography>

                  <Typography
                    variant="caption"
                    color="text.secondary"
                  >
                    {record.batch?.batchCode}
                  </Typography>
                </TableCell>

                <TableCell data-label="Working Days" align="right">
                  {record.workingDays ?? '—'}
                </TableCell>

                <TableCell data-label="Present"
                  align="right"
                  sx={{ color: 'success.main' }}
                >
                  {record.presentDays ?? '—'}
                </TableCell>

                <TableCell data-label="Absent"
                  align="right"
                  sx={{ color: 'error.main' }}
                >
                  {record.absentDays ?? '—'}
                </TableCell>

                <TableCell data-label="Late"
                  align="right"
                  sx={{ color: 'warning.main' }}
                >
                  {record.lateDays ?? '—'}
                </TableCell>

                <TableCell data-label="Pending" align="right">
                  {record.pendingDays ?? '—'}
                </TableCell>

                <TableCell data-label="Full-day Leave" align="right">
                  {record.fullDayLeaveDays ?? '—'}
                </TableCell>

                <TableCell data-label="Half-day Leave" align="right">
                  {record.halfDayLeaveDays ?? '—'}
                </TableCell>

                <TableCell data-label="Approved Leave"
                  align="right"
                  sx={{ color: 'info.main' }}
                >
                  {record.approvedLeaveDays ?? '—'}
                </TableCell>

                <TableCell data-label="Eligible Days" align="right">
                  {record.eligibleAttendanceDays ??
                    '—'}
                </TableCell>

                <TableCell data-label="Attended Days" align="right">
                  {record.attendedDays ?? '—'}
                </TableCell>

                <TableCell data-label="Attendance %">
                  <AttendancePercentage
                    value={
                      record.attendancePercentage
                    }
                  />
                </TableCell>

                <TableCell data-label="Calculation Status">
                  <Tooltip
                    title={
                      record.calculationComplete
                        ? 'Attendance calculation is complete.'
                        : 'Pending attendance may affect the final percentage.'
                    }
                  >
                    <Chip
                      label={
                        record.calculationComplete
                          ? 'Complete'
                          : 'Provisional'
                      }
                      color={
                        record.calculationComplete
                          ? 'success'
                          : 'warning'
                      }
                      size="small"
                      variant="outlined"
                    />
                  </Tooltip>
                </TableCell>
              </TableRow>
            ))}

            {records.length === 0 && (
              <TableRow>
                <TableCell
                  colSpan={columnCount}
                  align="center"
                  sx={{ py: 6 }}
                >
                  <Typography
                    color="text.secondary"
                  >
                    {loading
                      ? 'Loading learner statistics...'
                      : 'No learner statistics found.'}
                  </Typography>
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>

      {paginated && (
        <TablePagination
          component="div"
          count={totalElements}
          page={displayPage}
          rowsPerPage={pageSize}
          rowsPerPageOptions={[10, 20, 50, 100]}
          onPageChange={(_, nextPage) => {
            if (!loading) {
              onPageChange?.(nextPage);
            }
          }}
          onRowsPerPageChange={(event) => {
            if (!loading) {
              onPageSizeChange?.(
                Number(event.target.value)
              );
            }
          }}
          slotProps={{
            select: {
              disabled: loading,
            },
            actions: {
              previousButton: {
                disabled:
                  loading || displayPage === 0,
              },
              nextButton: {
                disabled:
                  loading ||
                  displayPage >= maximumPage,
              },
            },
          }}
        />
      )}

      <Box sx={{ p: 2 }}>
        <Typography
          variant="caption"
          color="text.secondary"
        >
          Attendance percentages are calculated by
          the server using the current academy calculation policy.
          Approved leave and absences are handled according to that policy.
          Pending attendance may result in
          provisional percentages. N/A indicates
          that a percentage is unavailable.
        </Typography>
      </Box>
    </Card>
  );
}
