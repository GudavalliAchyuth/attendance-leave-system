import { useRef, useState } from 'react';
import dayjs from 'dayjs';
import {
  Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle,
  Divider, LinearProgress, Stack, Tab, Tabs, TextField, Typography, useMediaQuery,
} from '@mui/material';
import apiClient, { getErrorMessage, unwrapResponse } from '@/api/apiClient';
import AssignmentPicker from './AssignmentPicker';
import { LIMIT, initialPeriod, rosterHint, checkRosterResponse } from './rosterModel';

export default function BatchRosterDialog({ batch, date, onClose, onSaved }) {
  const compact = useMediaQuery('(max-width:600px)');
  const [period, setPeriod] = useState(() => initialPeriod(batch, date || dayjs().format('YYYY-MM-DD')));
  const [learners, setLearners] = useState([]);
  const [trainers, setTrainers] = useState([]);
  const [tab, setTab] = useState('LEARNER');
  const [preview, setPreview] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const lock = useRef(false);
  const total = learners.length + trainers.length;
  const payload = {
    batchId: batch.id, assignedFrom: period.assignedFrom, assignedTo: period.assignedTo || null,
    learnerIds: learners.map(row => row.id), trainerIds: trainers.map(row => row.id),
  };
  const hint = rosterHint(batch, payload);
  const blocked = Boolean(preview?.issues.length);

  function reviewGroup(title, people, field, update) {
    if (!people.length) return null;
    return (
      <Box>
        <Typography variant="subtitle1" fontWeight={700}>{title} ({people.length})</Typography>
        <Stack divider={<Divider />}>
          {people.map(person => {
            const issue = preview.issues.find(item => item[field] === person.id);
            return (
              <Stack key={person.id} direction="row" alignItems="center" spacing={2} sx={{ py: 1.25 }}>
                <Box sx={{ flex: 1, overflowWrap: 'anywhere' }}>
                  <Typography fontWeight={600}>{person.fullName} · {person.code}</Typography>
                  {issue && <Typography variant="body2" color="error">{issue.message}</Typography>}
                </Box>
                {issue ? (
                  <Button disabled={busy} color="error" onClick={() => {
                    update(people.filter(row => row.id !== person.id));
                    setTab(field === 'learnerId' ? 'LEARNER' : 'TRAINER');
                    setPreview(null);
                  }}>Remove</Button>
                ) : <Chip color="success" variant="outlined" size="small" label="Eligible" />}
              </Stack>
            );
          })}
        </Stack>
      </Box>
    );
  }

  async function proceed() {
    if (lock.current || hint || blocked) return;
    const saving = Boolean(preview);
    lock.current = true;
    setBusy(true);
    setError('');
    let saved = false;
    try {
      const response = await apiClient.post(
        '/assignments/bulk/roster/' + (saving ? 'confirm' : 'preview'), payload
      );
      const result = unwrapResponse(response);
      checkRosterResponse(result, payload, saving);
      if (saving) saved = true;
      else setPreview(result);
    } catch (err) {
      setPreview(null);
      setError((saving ? 'Check the member list before retrying. ' : '') +
        (err.isAxiosError ? getErrorMessage(err) : err.message));
    } finally {
      lock.current = false;
      setBusy(false);
    }
    if (saved) onSaved(payload, total + ' member' + (total === 1 ? '' : 's') +
      ' added to ' + batch.batchCode + ' from ' + period.assignedFrom + '.');
  }

  return (
    <Dialog open fullScreen={compact} fullWidth maxWidth="sm" aria-labelledby="roster-title"
      onClose={() => { if (!lock.current) onClose(); }}>
      <DialogTitle id="roster-title" sx={{ display: 'flex', flexDirection: 'column', alignItems: 'stretch', gap: 0.5, pb: 1.5 }}>
        {preview ? 'Review batch members' : 'Add batch members'}
        <Typography component="span" display="block" color="text.secondary" variant="body2"
          sx={{ overflowWrap: 'anywhere' }}>
          {batch.batchName} · {batch.batchCode}
        </Typography>
      </DialogTitle>
      {busy && <LinearProgress />}
      <DialogContent dividers key={preview ? 'review' : 'edit'} sx={{ px: { xs: 2, sm: 3 } }}>
        {preview ? (
          <Stack spacing={2}>
            <Typography variant="body2" fontWeight={600}>Membership dates · {dayjs(period.assignedFrom).format('DD MMM YYYY')} – {period.assignedTo ? dayjs(period.assignedTo).format('DD MMM YYYY') : 'Open-ended'}</Typography>
            <Alert severity={blocked ? 'warning' : 'success'}>
              {preview.eligible} of {total} eligible. {blocked
                ? 'Resolve the conflicts and preview again. Nothing has been saved.'
                : 'Confirm to add everyone together. Current members will stay in their batches.'}
            </Alert>
            {reviewGroup('Learners', learners, 'learnerId', setLearners)}
            {reviewGroup('Trainers', trainers, 'trainerId', setTrainers)}
          </Stack>
        ) : (
          <Stack spacing={1.5} inert={busy ? true : undefined}>
            <Typography variant="body2" color="text.secondary">
              Add up to 50 people for the same dates. Current members stay in their batches.
            </Typography>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ pt: 1 }}>
              <TextField type="date" size="small" required fullWidth label="Start date"
                value={period.assignedFrom}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: {
                  min: batch.startDate, max: batch.endDate || undefined,
                } }}
                onChange={event => {
                  setPeriod({ ...period, assignedFrom: event.target.value });
                  setError('');
                }} />
              <TextField type="date" size="small" fullWidth label="End date" required={Boolean(batch.endDate)}
                value={period.assignedTo}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: {
                  min: period.assignedFrom || batch.startDate, max: batch.endDate || undefined,
                } }}
                onChange={event => {
                  setPeriod({ ...period, assignedTo: event.target.value });
                  setError('');
                }} />
            </Stack>
            <Tabs variant="fullWidth" value={tab} onChange={(_, next) => setTab(next)}>
              <Tab value="LEARNER" label={'Learners (' + learners.length + ')'} />
              <Tab value="TRAINER" label={'Trainers (' + trainers.length + ')'} />
            </Tabs>
            {['LEARNER', 'TRAINER'].map(kind => (
              <Box key={kind + period.assignedFrom} hidden={tab !== kind}>
                <AssignmentPicker kind={kind} date={period.assignedFrom} multiple
                  limit={LIMIT - (kind === 'LEARNER' ? trainers.length : learners.length)}
                  value={kind === 'LEARNER' ? learners : trainers}
                  onChange={kind === 'LEARNER' ? setLearners : setTrainers} />
              </Box>
            ))}
          </Stack>
        )}
      </DialogContent>
      {error && <Alert severity="error">{error}</Alert>}
      {hint && (total > 0 || hint !== 'Select learners, trainers or both.') && <Alert severity="info">{hint}</Alert>}
      <DialogActions sx={{ px: 2, py: 1.5, flexWrap: 'wrap', rowGap: 1 }}>
        {!preview && <Typography variant="body2" sx={{ mr: 'auto' }}>{total}/{LIMIT} selected</Typography>}
        <Button color="inherit" disabled={busy} onClick={onClose}>Cancel</Button>
        {preview && <Button disabled={busy} onClick={() => setPreview(null)}>Edit</Button>}
        <Button variant="contained" disabled={busy || Boolean(hint) || blocked} onClick={proceed}>
          {busy ? (preview ? 'Saving…' : 'Checking…') : preview ? 'Confirm all' : 'Preview'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
