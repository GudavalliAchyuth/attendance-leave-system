import { useState } from 'react';
import {
  Alert, Box, Button, Card, CardContent, Divider, Stack,
  TablePagination, Typography,
} from '@mui/material';
import dayjs from 'dayjs';
import LeaveDetailsDialog from '@/features/leaves/LeaveDetailsDialog';
import LeaveStatusChip from '@/features/leaves/LeaveStatusChip';
import leaveService from '@/services/leaveService';

function formatDate(date) {
  return dayjs(date).format('DD MMM YYYY');
}

export default function ReportLeaveHistory({ rows, loading }) {
  const [index, setIndex] = useState(0);
  const [size, setSize] = useState(5);
  const [details, setDetails] = useState(null);
  const [busy, setBusy] = useState(null);
  const [error, setError] = useState(false);

  if (!Array.isArray(rows)) {
    return <Alert severity="info">Leave history is unavailable. Refresh after updating the server.</Alert>;
  }

  const page = Math.min(index, Math.max(0, Math.ceil(rows.length / size) - 1));
  const visible = rows.slice(page * size, (page + 1) * size);

  async function openDetails(id) {
    setBusy(id);
    setError(false);
    try {
      setDetails(await leaveService.getApplication(id));
    } catch {
      setError(true);
    } finally {
      setBusy(null);
    }
  }

  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Box>
            <Typography variant="h6" fontWeight={700}>
              Leave application history ({rows.length})
            </Typography>
            <Typography variant="body2" color="text.secondary">
              Applications overlapping this period show their original dates.
            </Typography>
          </Box>
          {error && <Alert severity="error">Could not open this application. Try again.</Alert>}
          {!rows.length && (
            <Typography color="text.secondary">No leave applications for this period.</Typography>
          )}
          <Stack divider={<Divider />} spacing={1.5}>
            {visible.map((row) => (
              <Stack key={row.id} direction={{ xs: 'column', sm: 'row' }}
                alignItems={{ xs: 'flex-start', sm: 'center' }} spacing={1.5}>
                <Box sx={{ flex: 1 }}>
                  <Typography fontWeight={600}>
                    {formatDate(row.fromDate)}
                    {row.fromDate !== row.toDate && ' – ' + formatDate(row.toDate)}
                    {' · '}{row.leaveType === 'HALF_DAY' ? 'Half day' : 'Full day'}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    #{row.id} · Submitted {dayjs(row.submittedAt).format('DD MMM YYYY, HH:mm')}
                  </Typography>
                </Box>
                <LeaveStatusChip status={row.status} />
                <Button disabled={loading || busy !== null} onClick={() => openDetails(row.id)}
                  aria-label={'View leave application ' + row.id}>
                  {busy === row.id ? 'Loading…' : 'View details'}
                </Button>
              </Stack>
            ))}
          </Stack>
          {rows.length > 5 && (
            <TablePagination component="div" count={rows.length} page={page}
              labelRowsPerPage="Rows" rowsPerPageOptions={[5, 10, 20]} rowsPerPage={size}
              onPageChange={(_, next) => setIndex(next)}
              onRowsPerPageChange={(event) => {
                setSize(Number(event.target.value));
                setIndex(0);
              }} />
          )}
        </Stack>
      </CardContent>
      {details && (
        <LeaveDetailsDialog application={details} onClose={() => setDetails(null)} />
      )}
    </Card>
  );
}
