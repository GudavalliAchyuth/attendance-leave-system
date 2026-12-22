import { useEffect, useRef, useState } from 'react';
import {
  Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, LinearProgress,
  Stack, Table, TableBody, TableCell, TableHead, TableRow, Typography,
} from '@mui/material';
import dayjs from 'dayjs';
import reportService from '@/services/reportService';

const date = value => dayjs(value).format('D MMM YYYY');
const range = ({ from, to }) => from === to ? date(from) : date(from) + ' – ' + date(to);
const label = value => value.replaceAll('_', ' ').toLowerCase();

export default function TrainerLearnerDialog({ target, onClose }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const download = useRef(null);

  useEffect(() => {
    const request = new AbortController();
    reportService.trainerDetail(target, request.signal)
      .then(result => {
        if (!request.signal.aborted) setData(result);
      })
      .catch(() => {
        if (!request.signal.aborted) setError('Unable to load this report. Refresh the batch and try again.');
      });
    return () => {
      request.abort();
      download.current?.abort();
    };
  }, [target]);

  async function save(format) {
    if (download.current) return;
    const controller = new AbortController();
    download.current = controller;
    setBusy(true);
    setError('');
    try {
      await reportService.exportTrainerDetail(target, format, controller.signal);
    } catch {
      if (!controller.signal.aborted) setError('Download failed. Refresh the report and try again.');
    } finally {
      download.current = null;
      if (!controller.signal.aborted) setBusy(false);
    }
  }

  return (
    <Dialog open onClose={onClose} maxWidth="sm" fullWidth aria-labelledby="trainer-detail-title">
      <DialogTitle id="trainer-detail-title">
        Learner report · {dayjs(target.month + '-01').format('MMMM YYYY')}
      </DialogTitle>
      <DialogContent dividers>
        {error && <Alert severity="error">{error}</Alert>}
        {((!data && !error) || busy) && <LinearProgress />}
        {data && (
          <Stack spacing={2}>
            <div>
              <Typography variant="h6">{data.name} · {data.code}</Typography>
              <Typography>{data.batchName} · {data.batchCode}</Typography>
              <Typography variant="body2" color="text.secondary">
                Shared dates · {data.periods.map(range).join(', ')}
              </Typography>
            </div>
            <Typography fontWeight={600}>
              Attendance · {data.percentage == null ? 'N/A' : data.percentage + '%'}
              {' · '}{data.workingDays} working days
            </Typography>
            {!data.complete && <Alert severity="info">Some attendance records are pending.</Alert>}
            <Typography variant="subtitle1" fontWeight={600}>Daily attendance</Typography>
            {!data.days.length ? <Typography>No working days in this period.</Typography> : (
              <Table size="small" aria-label="Daily attendance">
                <TableHead><TableRow>
                  <TableCell>Date</TableCell><TableCell>Status</TableCell><TableCell>Leave days</TableCell>
                </TableRow></TableHead>
                <TableBody>
                  {data.days.map(day => (
                    <TableRow key={day.date}>
                      <TableCell>{date(day.date)}</TableCell>
                      <TableCell sx={{ textTransform: 'capitalize' }}>{label(day.status)}</TableCell>
                      <TableCell>{day.approvedLeave}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
            <Typography variant="subtitle1" fontWeight={600}>Leave history</Typography>
            {!data.history.length && <Typography>No leave applications on shared dates.</Typography>}
            {data.history.map((item, index) => (
              <div key={index}>
                <Typography>{range(item.period)}</Typography>
                <Typography variant="body2" sx={{ textTransform: 'capitalize' }}>
                  {label(item.type)} · {label(item.status)}
                </Typography>
              </div>
            ))}
          </Stack>
        )}
      </DialogContent>
      <DialogActions sx={{ flexWrap: 'wrap' }}>
        <Button disabled={!data || busy} onClick={() => save('CSV')}>CSV</Button>
        <Button disabled={!data || busy} onClick={() => save('EXCEL')}>Excel</Button>
        <Button variant="contained" onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  );
}
