import { useEffect, useRef, useState } from 'react';
import { Button, MenuItem, Stack, TextField, Typography } from '@mui/material';
import dayjs from 'dayjs';
import apiClient from '@/api/apiClient';
import { checkTrainer } from './trainerChecks.js';

export default function TrainerChecks({ batches }) {
  const [selected, setSelected] = useState('');
  const [result, setResult] = useState('');
  const [busy, setBusy] = useState(false);
  const request = useRef(null);
  useEffect(() => () => request.current?.abort(), []);
  const id = batches.some((item) => String(item.id) === selected)
    ? selected : String(batches[0]?.id ?? '');

  async function run() {
    const controller = new AbortController();
    request.current = controller;
    setBusy(true);
    setResult('');
    try {
      const report = await checkTrainer((path, params) => {
        controller.signal.throwIfAborted();
        return apiClient.get(path, { params, signal: controller.signal, timeout: 8000 });
      }, id, dayjs().format('YYYY-MM-DD'));
      if (!controller.signal.aborted) setResult(report);
    } finally {
      if (!controller.signal.aborted) setBusy(false);
    }
  }

  return (
    <Stack spacing={1.5} alignItems="flex-start">
      {batches.length > 1 && (
        <TextField select label="Batch to check" disabled={busy} value={id} size="small"
          sx={{ minWidth: 200 }} onChange={(event) => {
            setSelected(event.target.value);
            setResult('');
          }}>
          {batches.map((item) => (
            <MenuItem key={item.id} value={String(item.id)}>{item.batchCode}</MenuItem>
          ))}
        </TextField>
      )}
      <Button variant="outlined" disabled={busy} onClick={run}>
        {busy ? 'Checking access…' : 'Check trainer access'}
      </Button>
      <Typography role="status" variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>{result}</Typography>
    </Stack>
  );
}
