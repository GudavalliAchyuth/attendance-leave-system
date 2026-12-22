import { useRef, useState } from 'react';
import {
  Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle,
  LinearProgress, Stack, TextField, Typography, Box,
} from '@mui/material';
import apiClient, { getErrorMessage, unwrapResponse } from '@/api/apiClient';
import { parseBulkFile } from '@/features/users/bulk/bulkParser';

export default function AssignmentImport({ onClose, onSuccess }) {
  const [file, setFile] = useState(null);
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [review, setReview] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const lock = useRef(false);
  const issues = review?.filter(row => row.error).length || 0;
  const invalid = Boolean(from && to && to < from);

  async function submit() {
    if (lock.current || issues || !file || !from || !to || invalid) return;
    lock.current = true;
    setBusy(true);
    setError('');
    let saved;
    try {
      const entries = review || await parseBulkFile(file, 'ASSIGNMENT');
      const rows = entries.map(item => {
        if (review) return item.mapping;
        const { learnerCode, batchCode } = item.row;
        return { learnerCode, batchCode };
      });
      const action = review ? 'confirm' : 'preview';
      const result = unwrapResponse(await apiClient.post('/assignments/bulk/import/' + action,
        { rows, assignedFrom: from, assignedTo: to }));
      if (result?.rows?.length !== rows.length || result.created !== (review ? rows.length : 0)) {
        throw new Error('Unexpected import response.');
      }
      if (review) saved = result;
      else setReview(result.rows.map((row, i) => ({ ...row, line: entries[i].line })));
    } catch (err) {
      setError((review ? 'Check the member list before retrying. ' : '') +
        (err.isAxiosError ? getErrorMessage(err) : err.message));
      setReview(null);
    } finally {
      lock.current = false;
      setBusy(false);
    }
    if (saved) {
      onClose();
      onSuccess(saved);
    }
  }

  return (
    <Dialog open fullWidth maxWidth="sm" aria-labelledby="import-title"
      onClose={() => { if (!lock.current) onClose(); }}>
      <DialogTitle id="import-title">{review ? 'Review batch members' : 'Add existing learners to batches'}</DialogTitle>
      {busy && <LinearProgress />}
      <DialogContent dividers>
        {!review ? <Stack spacing={2}>
          <Typography variant="body2">This file updates batch membership for existing accounts. Use one row per learner with Learner Code and Batch Code.
            Match codes exactly. Upload up to 50 rows in one sheet, maximum 1 MiB.</Typography>
          <Button component="a" download="assignments.csv"
            href="data:text/csv;charset=utf-8,Learner%20Code%2CBatch%20Code%0D%0A">Download CSV template</Button>
          <Button component="label" variant="outlined" disabled={busy}>
            {file ? 'Replace file' : 'Choose CSV or Excel (.xlsx)'}
            <input hidden type="file" accept=".csv,.xlsx" disabled={busy}
              onChange={e => { setFile(e.target.files[0]); setError(''); e.target.value = ''; }} />
          </Button>
          {file && <Typography variant="body2" sx={{ overflowWrap: 'anywhere' }}>{file.name}</Typography>}
          <Typography variant="body2">These dates apply to all rows. Use a separate file for another period.</Typography>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
            <TextField fullWidth required type="date" label="Start date" disabled={busy}
              slotProps={{ inputLabel: { shrink: true } }} value={from} onChange={e => setFrom(e.target.value)} />
            <TextField fullWidth required type="date" label="End date" disabled={busy} error={invalid}
              helperText={invalid ? 'End date must be on or after start date.' : ''}
              slotProps={{ inputLabel: { shrink: true } }} value={to} onChange={e => setTo(e.target.value)} />
          </Stack>
        </Stack> : <Stack spacing={1.5}>
          <Typography>{from} to {to} · {review.length} learners</Typography>
          <Alert severity={issues ? 'warning' : 'success'}>
            {issues ? issues + ' rows need attention. Correct the file and upload it again.'
              : 'All rows are eligible. Confirm to save them together.'}
          </Alert>
          {review.map(({ line, mapping, name, batch, error: issue }) => (
            <Box key={line} sx={{ borderBottom: 1, borderColor: 'divider', pb: 1, overflowWrap: 'anywhere' }}>
              <Typography variant="subtitle2">Row {line} · {mapping.learnerCode} {name}</Typography>
              <Typography variant="body2">{mapping.batchCode} {batch}</Typography>
              {issue && <Typography color="error" variant="body2">{issue}</Typography>}
            </Box>
          ))}
        </Stack>}
        {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}
      </DialogContent>
      <DialogActions>
        <Button disabled={busy} onClick={onClose}>Cancel</Button>
        {review && <Button disabled={busy} onClick={() => setReview(null)}>Edit</Button>}
        <Button variant="contained" onClick={submit}
          disabled={busy || !file || !from || !to || invalid || issues > 0}>
          {review ? 'Confirm all' : 'Preview'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
