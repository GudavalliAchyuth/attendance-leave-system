import { useEffect, useState } from 'react';
import {
  Alert, Box, Button, Dialog, DialogActions, DialogContent,
  DialogTitle, Divider, LinearProgress, Stack, TextField,
  Typography, useMediaQuery,
} from '@mui/material';
import assignmentService from '@/services/assignmentService';
import { getErrorMessage } from '@/api/apiClient';

export default function TrainerRosterDialog({ batch, onClose, onAttendance }) {
  const compact = useMediaQuery('(max-width:600px)');
  const [search, setSearch] = useState('');
  const [attempt, setAttempt] = useState(0);
  const [rows, setRows] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    assignmentService.getCurrentTrainerRoster(batch.id, { signal, timeout: 15000 })
      .then((data) => {
        if (signal.aborted) return;
        if (!Array.isArray(data) || data.some((row) => !row?.learner)) {
          throw new Error('Unexpected learner data. Check the backend version.');
        }
        setRows(data);
      })
      .catch((reason) => {
        if (!signal.aborted) setError(getErrorMessage(reason));
      });
    return () => controller.abort();
  }, [batch.id, attempt]);

  function reload() {
    setError('');
    setRows(null);
    setAttempt((value) => value + 1);
  }

  const term = search.trim().toLowerCase();
  const matches = rows?.filter(({ learner, email, phone }) =>
    [learner.fullName, learner.learnerCode, email, phone].some((value) =>
      String(value ?? '').toLowerCase().includes(term)
    )
  );

  return (
    <Dialog open fullScreen={compact} fullWidth maxWidth="sm" onClose={onClose}
      aria-labelledby="trainer-roster-title">
      <DialogTitle id="trainer-roster-title" sx={{ display: "flex", flexDirection: "column", alignItems: "flex-start", gap: 0.5 }}>
        Today’s learners
        <Typography component="span" display="block" variant="body2"
          color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
          {batch.batchName} · {batch.batchCode}
        </Typography>
      </DialogTitle>
      <DialogContent dividers>
        {error ? (
          <Alert severity="error" action={<Button onClick={reload}>Retry</Button>}>
            {error}
          </Alert>
        ) : !rows ? (
          <LinearProgress aria-label="Loading learners" />
        ) : !rows.length ? (
          <Alert severity="info">No learners are assigned to this batch today.</Alert>
        ) : (
          <Stack spacing={2}>
            <TextField fullWidth size="small" label="Search learners"
              placeholder="Name, code, email or phone" value={search}
              onChange={(event) => setSearch(event.target.value)} />
            <Typography variant="body2" role="status">
              Showing {matches.length} of {rows.length}
            </Typography>
            {!matches.length && <Button onClick={() => setSearch('')}>No matches · Clear search</Button>}
            <Stack spacing={2} divider={<Divider />}>
              {matches.map(({ id, learner, email, phone, assignedFrom, assignedTo }) => (
                <Box key={id} sx={{ overflowWrap: 'anywhere' }}>
                  <Typography fontWeight={700}>{learner.fullName} · {learner.learnerCode}</Typography>
                  <Typography variant="body2">{email || 'Email unavailable'} · {phone || 'Phone unavailable'}</Typography>
                  <Typography variant="caption" color="text.secondary">
                    {assignedFrom} to {assignedTo || 'open-ended'} · {learner.active ? 'Active' : 'Inactive'}
                  </Typography>
                </Box>
              ))}
            </Stack>
          </Stack>
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
        {rows && <Button onClick={reload}>Refresh</Button>}
        <Button variant="contained" onClick={onAttendance}>Attendance</Button>
      </DialogActions>
    </Dialog>
  );
}
