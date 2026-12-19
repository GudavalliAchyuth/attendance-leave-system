import { useRef, useState } from 'react';
import Papa from 'papaparse';
import {
  Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle,
  Stack, TextField, Typography,
} from '@mui/material';
import apiClient, { getErrorMessage, unwrapResponse } from '@/api/apiClient';

const header = 'batchCode,batchName,courseName,startDate,endDate,workingDays';
const example = `${header}
BATCH003,Java Full Stack Batch 2,Java Full Stack,2026-12-19,2027-03-31,1|2|3|4|5
BATCH004,AI ML Batch 2,Artificial Intelligence,2026-12-19,2027-03-31,1|2|3|4|5`;

function validDate(value) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value) || value.startsWith('0000')) return false;
  const date = new Date(value + 'T00:00:00Z');
  return Number.isFinite(date.getTime()) && date.toISOString().startsWith(value);
}

function parseRows(text) {
  if (text.length > 100000) throw new Error('Use a smaller selection of up to 50 rows.');
  const input = text.replace(/^\uFEFF/, '').trimEnd();
  const result = Papa.parse(input, {
    delimiter: input.split(/\r?\n/, 1)[0].includes('\t') ? '\t' : ',',
    skipEmptyLines: 'greedy',
  });
  if (result.errors.length) throw new Error('Check the file format and quoted fields.');
  const [titles, ...rows] = result.data;
  if (titles?.length !== 6 || titles.map(x => x.trim()).join(',') !== header) {
    throw new Error('Include the six column headings in template order.');
  }
  if (!rows.length || rows.length > 50) throw new Error('Include 1 to 50 data rows.');
  return rows.map((cells, i) => {
    const label = 'Row ' + (i + 1) + ' — ';
    if (cells.length !== 6) throw new Error(label + 'Expected six fields.');
    const [code, batchName, courseName, startDate, endDate, days] = cells.map(x => x.trim());
    if (!code || !batchName || !courseName) throw new Error(label + 'Fill in the code, batch and course.');
    if (!validDate(startDate) || !validDate(endDate) || endDate < startDate) {
      throw new Error(label + 'Use YYYY-MM-DD dates in chronological order.');
    }
    const workingDays = days.split('|').map(x => x.trim());
    if (workingDays.some(x => !/^[1-7]$/.test(x)) || new Set(workingDays).size !== workingDays.length) {
      throw new Error(label + 'Use unique working days, for example 1|2|3|4|5.');
    }
    return { batchCode: code.toUpperCase(), batchName, courseName, startDate, endDate,
      workingDays: workingDays.map(Number) };
  });
}

export default function BulkBatchDialog({ onClose, onSaved }) {
  const [text, setText] = useState('');
  const [review, setReview] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const lock = useRef(false);

  async function run(action) {
    if (lock.current) return;
    lock.current = true;
    setBusy(true);
    setError('');
    try {
      await action();
    } catch (err) {
      setReview(null);
      const message = err.isAxiosError || err.response ? getErrorMessage(err) : err.message;
      setError((review ? 'Check the batch list before retrying. ' : '') + (message || 'Request failed.'));
    } finally {
      lock.current = false;
      setBusy(false);
    }
  }

  function upload(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setText('');
    run(async () => {
      if (file.size > 100000) throw new Error('Choose a CSV smaller than 100 KB.');
      setText(await file.text());
    });
  }

  async function submit() {
    if (review?.issues.length) return;
    const rows = review ? review.rows : parseRows(text);
    const path = review ? '/batches/bulk/confirm' : '/batches/bulk/preview';
    const data = unwrapResponse(await apiClient.post(path, { rows }));
    if (data?.total !== rows.length || !Array.isArray(data.issues) ||
        data.created !== (review && !data.issues.length ? rows.length : 0)) {
      throw new Error('Unexpected batch response.');
    }
    if (data.created) {
      onSaved('Created ' + data.created + ' active batches.');
      return;
    }
    setReview({ rows, issues: data.issues });
  }

  return (
    <Dialog open fullWidth maxWidth="md" onClose={() => { if (!lock.current) onClose(); }}>
      <DialogTitle>{review ? 'Review batches' : 'Bulk add batches'}</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          {!review ? (
            <>
              <Typography>Upload a CSV or paste up to 50 rows from Excel, including headings.
                Use YYYY-MM-DD dates. Monday is 1 and Sunday is 7.</Typography>
              <Stack direction="row" flexWrap="wrap" useFlexGap spacing={1}>
                <Button component="label" variant="outlined" disabled={busy}>
                  Choose CSV
                  <input hidden type="file" accept=".csv" disabled={busy} onChange={upload} />
                </Button>
                <Button component="a" download="Batches.csv"
                  href={'data:text/csv;charset=utf-8,' + encodeURIComponent(header + '\r\n')}>
                  Download template
                </Button>
                <Button disabled={busy || Boolean(text.trim())}
                  onClick={() => { setText(example); setError(''); }}>Load two test batches</Button>
              </Stack>
              <TextField multiline minRows={6} label="CSV or Excel rows" value={text}
                disabled={busy} placeholder={header}
                onChange={event => { setText(event.target.value); setError(''); }} />
              <Typography variant="caption">Data rows are numbered from 1, excluding the headings.
                Preview does not save anything.</Typography>
            </>
          ) : (
            <>
              <Alert severity={review.issues.length ? 'warning' : 'info'}>
                {review.issues.length ? 'Nothing saved. Edit the highlighted rows and preview again.'
                  : 'All ' + review.rows.length + ' batches will be created as active together.'}
              </Alert>
              {review.rows.map((row, i) => (
                <Stack key={row.batchCode + '-' + i} sx={{ overflowWrap: 'anywhere' }}>
                  <Typography fontWeight={600}>{i + 1}. {row.batchCode} · {row.batchName}</Typography>
                  <Typography variant="body2">{row.courseName} · {row.startDate} to {row.endDate}
                    {' · '}{row.workingDays.map(d => ['Mon','Tue','Wed','Thu','Fri','Sat','Sun'][d-1]).join(', ')}
                  </Typography>
                  {review.issues.filter(issue => issue.row === i + 1).map(issue =>
                    <Typography color="error" key={issue.message}>{issue.message}</Typography>)}
                </Stack>
              ))}
            </>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button disabled={busy} onClick={onClose}>Cancel</Button>
        {review && <Button disabled={busy} onClick={() => setReview(null)}>Edit</Button>}
        <Button variant="contained" disabled={busy || !text.trim() || Boolean(review?.issues.length)}
          onClick={() => run(submit)}>
          {busy ? 'Please wait…' : review ? 'Create ' + review.rows.length + ' batches' : 'Preview'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
