import { useRef, useState } from 'react';
import {
  Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle,
  LinearProgress, MenuItem, Stack, TextField,
} from '@mui/material';
import { getErrorMessage } from '@/api/apiClient';
import BulkAssignmentSelection from './BulkAssignmentSelection';
import BulkAssignmentPreview from './BulkAssignmentPreview';
import BulkAssignmentResult from './BulkAssignmentResult';
import { assignmentPayload, previewAssignments, confirmAssignments } from './bulkAssignmentService';

function emptyDraft(role) {
  return { role, people: [], batches: [], assignedFrom: '', assignedTo: '' };
}

function selectionHint(draft) {
  const { assignedFrom, assignedTo, people, batches } = draft;
  if (!assignedFrom) return 'Choose a start date.';
  if (assignedTo && assignedTo < assignedFrom) return 'Check the date range.';
  if (!batches.length || !people.length) return 'Select both people and batches to preview.';
  if (!assignedTo && batches.some(batch => batch.endDate)) return 'Choose an end date.';
  return '';
}

function checkResponse(draft, data, saving) {
  const learners = draft.role === 'LEARNER';
  const rows = learners ? draft.people : draft.batches;
  const ids = new Set(rows.map(row => row.id));
  if (data?.total !== rows.length || !Array.isArray(data.issues) ||
      data.eligible !== rows.length - data.issues.length ||
      data.created !== (saving ? rows.length : 0) || (saving && data.issues.length) ||
      data.issues.some(issue => !ids.delete(learners ? issue.learnerId : issue.batchId))) {
    throw new Error('Unexpected assignment response.');
  }
}

// Unmount each session on close so previous selections cannot carry over.
export default function BulkAssignmentDialog({ open, ...props }) {
  return open ? <Session {...props} /> : null;
}

function Session({ onClose, onSuccess, initialRole = 'LEARNER' }) {
  const [draft, setDraft] = useState(() => emptyDraft(initialRole));
  const [preview, setPreview] = useState(null);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const lock = useRef(false);
  const hint = selectionHint(draft);

  function edit(next) {
    if (lock.current) return;
    setDraft(next);
    setPreview(null);
    setError('');
  }

  async function proceed() {
    if (lock.current || hint || result || preview?.issues.length) return;
    const saving = Boolean(preview);
    lock.current = true;
    setBusy(true);
    setError('');
    let saved;
    try {
      assignmentPayload(draft);
      if (!draft.assignedTo && draft.batches.some(batch => batch.endDate)) {
        throw new Error('Choose an end date for the selected batches.');
      }
      const data = saving ? await confirmAssignments(draft) : await previewAssignments(draft);
      checkResponse(draft, data, saving);
      if (saving) {
        saved = data;
        setResult(data);
      } else {
        setPreview(data);
      }
    } catch (err) {
      setPreview(null);
      const message = err.response || err.isAxiosError ? getErrorMessage(err) : err.message;
      setError(saving ? 'Save could not be verified. Check the roster before retrying. ' + message
        : message || 'Could not preview assignments.');
    } finally {
      lock.current = false;
      setBusy(false);
    }
    if (saved) {
      try {
        await onSuccess?.(saved, draft);
      } catch {
        setError('Saved successfully. Refresh the roster to see the changes.');
      }
    }
  }

  return (
    <Dialog open fullWidth maxWidth="md" aria-labelledby="bulk-assignment-title"
      onClose={() => { if (!lock.current) onClose(); }}>
      <DialogTitle id="bulk-assignment-title">
        {result ? 'Assignment results' : preview ? 'Review assignments' : 'Bulk assignment'}
      </DialogTitle>
      {busy && <LinearProgress />}
      <DialogContent dividers key={result ? 'done' : preview ? 'review' : 'edit'}>
        {result ? <BulkAssignmentResult draft={draft} result={result} />
          : preview ? <BulkAssignmentPreview draft={draft} preview={preview} />
          : <Stack spacing={2} inert={busy ? true : undefined}>
            <TextField select label="Assignment type" value={draft.role}
              onChange={event => edit(emptyDraft(event.target.value))}>
              <MenuItem value="LEARNER">Multiple learners to one batch</MenuItem>
              <MenuItem value="TRAINER">One trainer to multiple batches</MenuItem>
            </TextField>
            <BulkAssignmentSelection key={draft.role} draft={draft} onChange={edit} />
          </Stack>}
      </DialogContent>
      {error && <Alert severity={result ? 'warning' : 'error'}>{error}</Alert>}
      {hint && !error && !preview && (
        <Alert severity="info" role="status">{hint}</Alert>
      )}
      <DialogActions>
        <Button disabled={busy} onClick={() => onClose()}>{result ? 'Done' : 'Cancel'}</Button>
        {preview && !result && <Button disabled={busy} onClick={() => edit(draft)}>Edit</Button>}
        {!result && <Button variant="contained" disabled={busy || Boolean(hint) || Boolean(preview?.issues.length)}
          onClick={proceed}>
          {busy ? 'Please wait…' : preview ? 'Confirm assignments' : 'Preview'}
        </Button>}
      </DialogActions>
    </Dialog>
  );
}
