import { Alert, AlertTitle } from '@mui/material';

export default function BulkAssignmentResult({ result, draft }) {
  return (
    <Alert severity="success">
      <AlertTitle>Assignments saved</AlertTitle>
      Created {result.created} of {result.total} assignments for{' '}
      {draft.role === 'LEARNER' ? draft.batches[0].batchName : draft.people[0].fullName}.
      {' '}Effective from {draft.assignedFrom}{draft.assignedTo && ' through ' + draft.assignedTo}.
    </Alert>
  );
}
