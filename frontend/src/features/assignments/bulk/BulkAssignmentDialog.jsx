import AssignmentImport from './AssignmentImport';
import { useRef, useState } from 'react';
import {
  Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle,
  LinearProgress, Stack,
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
  const rows = draft.batches;
  const ids = new Set(rows.map(row => row.id));
  if (data?.total !== rows.length || !Array.isArray(data.issues) ||
      data.eligible !== rows.length - data.issues.length ||
      data.created !== (saving ? rows.length : 0) || (saving && data.issues.length) ||
      data.issues.some(issue => !ids.delete(issue.batchId))) {
    throw new Error('Unexpected response while updating batch members.');
  }
}

// Unmount each session on close so previous selections cannot carry over.
export default function BulkAssignmentDialog({ open, ...props }) {
  return open ? <Choice {...props} /> : null;
}

function Choice(props) {
  const [mode, setMode] = useState('');
  if (mode === 'trainer') return <Session {...props} />;
  if (mode === 'import') return <AssignmentImport {...props} />;
  return (
    <Dialog open onClose={props.onClose} fullWidth maxWidth="xs" aria-labelledby="across-title">
      <DialogTitle id="across-title">Bulk actions</DialogTitle>
      <DialogContent>
        <Stack spacing={2}>
          <Button variant="contained" onClick={() => setMode('import')}>Add existing learners to batches from CSV or Excel</Button>
          <Button variant="outlined" onClick={() => setMode('trainer')}>Add one trainer to multiple batches</Button>
        </Stack>
      </DialogContent>
      <DialogActions><Button onClick={props.onClose}>Cancel</Button></DialogActions>
    </Dialog>
  );
}

function Session({ onClose, onSuccess }) {
  const [draft, setDraft] = useState(() => emptyDraft('TRAINER'));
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
      setError(saving ? 'Save could not be verified. Check the member list before retrying. ' + message
        : message || 'Could not preview batch changes.');
    } finally {
      lock.current = false;
      setBusy(false);
    }
    if (saved) {
      try {
        await onSuccess?.(saved, draft);
      } catch {
        setError('Saved successfully. Refresh the member list to see the changes.');
      }
    }
  }

  return (
    <Dialog open fullWidth maxWidth="md" aria-labelledby="bulk-assignment-title"
      onClose={() => { if (!lock.current) onClose(); }}>
      <DialogTitle id="bulk-assignment-title">
        {result ? 'Batch changes' : preview ? 'Review batch members' : 'Add a trainer'}
      </DialogTitle>
      {busy && <LinearProgress />}
      <DialogContent dividers key={result ? 'done' : preview ? 'review' : 'edit'}>
        {result ? <BulkAssignmentResult draft={draft} result={result} />
          : preview ? <BulkAssignmentPreview draft={draft} preview={preview} />
          : <Stack spacing={2} inert={busy ? true : undefined}>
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
          {busy ? 'Please wait…' : preview ? 'Confirm changes' : 'Preview'}
        </Button>}
      </DialogActions>
    </Dialog>
  );
}
