import { Alert, AlertTitle } from '@mui/material';

export default function BulkAssignmentResult({ result, draft }) {
  return (
    <Alert severity="success">
      <AlertTitle>Batch changes saved</AlertTitle>
      Trainer added to {result.created} of {result.total} selected batches.{' '}
      {draft.people[0].fullName} {draft.people[0].code}.
      {' '}Effective from {draft.assignedFrom}{draft.assignedTo && ' through ' + draft.assignedTo}.
    </Alert>
  );
}
