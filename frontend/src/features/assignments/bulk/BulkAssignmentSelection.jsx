import { Alert, Divider, Stack, TextField, Typography } from '@mui/material';
import AssignmentPicker from './AssignmentPicker';

export default function BulkAssignmentSelection({ draft, onChange }) {
  const { role, assignedFrom, assignedTo, people, batches } = draft;
  const learners = role === 'LEARNER';
  const needsEnd = batches.some(batch => batch.endDate);
  const invalidRange = Boolean(assignedTo && assignedTo < assignedFrom);
  const update = changes => onChange({ ...draft, ...changes });

  const profiles = (
    <AssignmentPicker key={role + assignedFrom} kind={role} date={assignedFrom}
      multiple={learners} value={people} onChange={next => update({ people: next })} />
  );
  const targets = (
    <AssignmentPicker key={'batches-' + role} kind="BATCH" multiple={!learners}
      value={batches} onChange={next => update({ batches: next })} />
  );

  return (
    <Stack spacing={2.5}>
      <Typography color="text.secondary" variant="body2">
        {learners ? 'Assign up to 50 learners to one active batch.'
          : 'Assign one trainer to up to 50 active batches.'}
        {' '}The same dates apply to every selection.
      </Typography>
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
        <TextField required fullWidth type="date" label="Start date"
          value={assignedFrom} slotProps={{ inputLabel: { shrink: true } }}
          helperText="Changing the start date clears selected people."
          onChange={event => update({ assignedFrom: event.target.value, people: [] })} />
        <TextField fullWidth type="date" label="End date" required={needsEnd}
          value={assignedTo} error={invalidRange}
          slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: assignedFrom } }}
          helperText={invalidRange ? 'End date cannot precede the start date.'
            : needsEnd ? 'Required for a batch with an end date.' : 'Optional for open-ended batches.'}
          onChange={event => update({ assignedTo: event.target.value })} />
      </Stack>
      {learners ? targets : profiles}
      <Divider />
      {learners ? profiles : targets}
      <Alert severity="info">
        Selections stay across pages and filters. Assignment status is shown for the start date.
        Preview checks the full date range.
      </Alert>
    </Stack>
  );
}
