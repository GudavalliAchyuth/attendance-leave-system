import { Alert, Chip, List, ListItem, ListItemText, Stack, Typography } from '@mui/material';

export default function BulkAssignmentPreview({ draft, preview }) {
  const rows = draft.batches;
  const person = p => [p.fullName, p.code].join(' · ');
  const batch = b => [b.batchName, b.batchCode].join(' · ');
  const conflicts = new Map(preview.issues.map(issue => [
    issue.batchId, issue.message || 'Batch membership conflict',
  ]));

  return (
    <Stack spacing={2}>
      <Typography variant="h6">
        {person(draft.people[0])}
      </Typography>
      <Typography>{draft.assignedFrom} to {draft.assignedTo || 'open end'}</Typography>
      <Alert severity={conflicts.size ? 'warning' : 'info'}>
        {preview.eligible} of {preview.total} eligible.{' '}
        {conflicts.size ? 'Edit the selection or dates to resolve all conflicts.'
          : 'Confirm to save all changes together. The server will check them again.'}
      </Alert>
      <List disablePadding>
        {rows.map(row => (
          <ListItem key={row.id} divider sx={{ gap: 2 }}>
            <ListItemText sx={{ overflowWrap: 'anywhere' }}
              primary={batch(row)}
              secondary={conflicts.get(row.id)} />
            {conflicts.has(row.id) ? <Chip size="small" color="error" label="Conflict" />
              : <Chip size="small" color="success" label="Eligible" />}
          </ListItem>
        ))}
      </List>
    </Stack>
  );
}
