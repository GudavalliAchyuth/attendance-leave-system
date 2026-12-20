import {
  Alert,
  Card,
  CardContent,
  IconButton,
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

import {
  VisibilityOutlined,
  CheckCircleOutlined,
  CancelOutlined,
  BlockOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import LeaveStatusChip
  from '@/features/leaves/LeaveStatusChip';

export default function LeaveApplicationsTable({
  applications = [],
  role,
  canReview = false,
  loading = false,
  error = '',
  page = 0,
  size = 20,
  total = 0,
  onPageChange,
  onSizeChange,
  onView,
  onDecision,
  onCancel,
}) {
  const isLearner = role === 'LEARNER';

  const reviewer =
    ['ADMIN', 'TRAINER'].includes(role) &&
    canReview;

  const columnCount = isLearner ? 7 : 8;

  return (
    <Card>
      <CardContent>
        <Typography variant="h6">
          Leave Applications
        </Typography>

        <Typography
          variant="body2"
          color="text.secondary"
        >
          {total} application(s)
        </Typography>
      </CardContent>

      {loading && <LinearProgress />}

      {error && (
        <Alert severity="error" sx={{ m: 2 }}>
          {error}
        </Alert>
      )}

      <TableContainer className="adaptive-list width-1180">
        <Table
          sx={{
            minWidth: isLearner ? 850 : 1050,
          }}
        >
          <TableHead>
            <TableRow>
              {!isLearner && (
                <TableCell>Learner</TableCell>
              )}

              <TableCell>Leave Type</TableCell>
              <TableCell>From Date</TableCell>
              <TableCell>To Date</TableCell>
              <TableCell>Leave Days</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Submitted At</TableCell>

              <TableCell align="right">
                Actions
              </TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {applications.map((application) => {
              const pending =
                application.status === 'PENDING';

              const reviewAvailable =
                reviewer &&
                pending &&
                application.version != null &&
                typeof onDecision === 'function';

              const cancellationAvailable =
                isLearner &&
                pending &&
                application.cancellable === true &&
                typeof onCancel === 'function';

              return (
                <TableRow
                  key={application.id}
                  hover
                >
                  {!isLearner && (
                    <TableCell data-label="Learner">
                      <Typography fontWeight={600}>
                        {application.learner?.fullName}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        {application.learner?.learnerCode}
                      </Typography>
                    </TableCell>
                  )}

                  <TableCell data-label="Leave Type">
                    {application.leaveType === 'HALF_DAY'
                      ? 'Half-day'
                      : 'Full-day'}
                  </TableCell>

                  <TableCell data-label="From Date">
                    {application.fromDate}
                  </TableCell>

                  <TableCell data-label="To Date">
                    {application.toDate}
                  </TableCell>

                  <TableCell data-label="Leave Days">
                    {application.requestedLeaveDays ?? '—'}
                  </TableCell>

                  <TableCell data-label="Status">
                    <LeaveStatusChip
                      status={application.status}
                    />
                  </TableCell>

                  <TableCell data-label="Submitted At">
                    {application.submittedAt
                      ? dayjs(application.submittedAt)
                          .format('DD MMM YYYY, HH:mm')
                      : '—'}
                  </TableCell>

                  <TableCell data-label="Actions" align="right">
                    <Stack
                      direction="row"
                      spacing={0.5}
                      justifyContent="flex-end"
                    >
                      {onView && (
                        <Tooltip title="View application">
                          <IconButton
                            size="small"
                            color="primary"
                            disabled={loading}
                            aria-label="View leave application"
                            onClick={() =>
                              onView(application)
                            }
                          >
                            <VisibilityOutlined
                              fontSize="small"
                            />
                          </IconButton>
                        </Tooltip>
                      )}

                      {reviewAvailable && (
                        <>
                          <Tooltip title="Approve leave">
                            <IconButton
                              size="small"
                              color="success"
                              disabled={loading}
                              aria-label="Approve leave"
                              onClick={() =>
                                onDecision(
                                  application,
                                  'APPROVED'
                                )
                              }
                            >
                              <CheckCircleOutlined
                                fontSize="small"
                              />
                            </IconButton>
                          </Tooltip>

                          <Tooltip title="Reject leave">
                            <IconButton
                              size="small"
                              color="error"
                              disabled={loading}
                              aria-label="Reject leave"
                              onClick={() =>
                                onDecision(
                                  application,
                                  'REJECTED'
                                )
                              }
                            >
                              <CancelOutlined
                                fontSize="small"
                              />
                            </IconButton>
                          </Tooltip>
                        </>
                      )}

                      {cancellationAvailable && (
                        <Tooltip title="Cancel application">
                          <IconButton
                            size="small"
                            color="error"
                            disabled={loading}
                            aria-label="Cancel leave application"
                            onClick={() =>
                              onCancel(application)
                            }
                          >
                            <BlockOutlined
                              fontSize="small"
                            />
                          </IconButton>
                        </Tooltip>
                      )}
                    </Stack>
                  </TableCell>
                </TableRow>
              );
            })}

            {!loading && applications.length === 0 && (
              <TableRow>
                <TableCell
                  colSpan={columnCount}
                  align="center"
                  sx={{ py: 5 }}
                >
                  {error
                    ? 'Leave applications could not be loaded.'
                    : 'No leave applications found.'}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>

      <TablePagination
        component="div"
        count={total}
        page={page}
        rowsPerPage={size}
        rowsPerPageOptions={[10, 20, 50, 100]}
        onPageChange={(_, newPage) =>
          onPageChange(newPage)
        }
        onRowsPerPageChange={(event) =>
          onSizeChange(Number(event.target.value))
        }
      />
    </Card>
  );
}