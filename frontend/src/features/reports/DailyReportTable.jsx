import {
  Box,
  Card,
  CardContent,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  Typography,
} from '@mui/material';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

export default function DailyReportTable({
  data,
  page = 0,
  pageSize = 20,
  loading = false,
  onPageChange,
  onPageSizeChange,
  showLearner = true,
  title = 'Attendance Records',
}) {
  const records = data?.content ?? [];

  const totalElements =
    data?.totalElements ?? 0;

  const maximumPage = Math.max(
    0,
    Math.ceil(totalElements / pageSize) - 1
  );

  const displayPage = Math.min(
    page,
    maximumPage
  );

  const columnCount = showLearner ? 9 : 7;

  return (
    <Card sx={{ minWidth: 0 }} className={showLearner ? undefined : 'individual-grid individual-history'}>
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
            {totalElements} attendance record(s)
          </Typography>
        </Stack>
      </CardContent>

      {loading && <LinearProgress />}

      <TableContainer
        className={showLearner ? 'adaptive-list width-1180' : undefined}
        sx={{
          maxWidth: '100%',
          maxHeight: 'none',
          overflowX: 'auto',
        }}
      >
        <Table
          size="small"
          sx={{
            minWidth: showLearner ? 1150 : 850,
          }}
        >
          <TableHead>
            <TableRow>
              <TableCell>No.</TableCell>

              <TableCell>
                Attendance Date
              </TableCell>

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

              <TableCell>Status</TableCell>

              <TableCell align="right">
                Leave Days
              </TableCell>

              <TableCell>Marked By</TableCell>

              <TableCell>Remarks</TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {records.map((record, index) => (
              <TableRow
                key={
                  record.id ??
                  `${record.learner?.id}-` +
                  `${record.batch?.id}-` +
                  `${record.attendanceDate}`
                }
                hover
              >
                <TableCell data-label="No.">
                  {page * pageSize + index + 1}
                </TableCell>

                <TableCell data-label="Attendance Date">
                  {record.attendanceDate || '—'}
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
                    </TableCell>
                  </>
                )}

                <TableCell data-label="Batch">
                  <Typography variant="body2">
                    {record.batch?.batchName ||
                      '—'}
                  </Typography>

                  <Typography
                    variant="caption"
                    color="text.secondary"
                  >
                    {record.batch?.batchCode}
                  </Typography>
                </TableCell>

                <TableCell data-label="Status">
                  <AttendanceStatusChip
                    status={record.status}
                    leaveFraction={
                      record.leaveFraction
                    }
                  />
                </TableCell>

                <TableCell data-label="Leave Days" align="right">
                  {record.leaveFraction ?? 0}
                </TableCell>

                <TableCell data-label="Marked By">
                  {record.markedByName || '—'}
                </TableCell>

                <TableCell data-label="Remarks">
                  <Box
                    sx={{
                      minWidth: 0,
                      maxWidth: 300,
                      whiteSpace: 'pre-wrap',
                      overflowWrap: 'anywhere',
                    }}
                  >
                    {record.remarks || '—'}
                  </Box>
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
                      ? 'Loading attendance records...'
                      : 'No attendance records found.'}
                  </Typography>
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>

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
    </Card>
  );
}
