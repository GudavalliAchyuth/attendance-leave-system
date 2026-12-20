export const LIMIT = 50;

export function initialPeriod(batch, preferred) {
  const from = preferred < batch.startDate || (batch.endDate && preferred > batch.endDate)
    ? batch.startDate : preferred;
  return { assignedFrom: from || batch.startDate, assignedTo: batch.endDate || '' };
}

export function rosterHint(batch, payload) {
  const { assignedFrom: from, assignedTo: to, learnerIds, trainerIds } = payload;
  if (batch.status !== 'ACTIVE') return 'Only active batches can accept assignments.';
  if (!from || (batch.endDate && !to)) return 'Complete the assignment dates.';
  if (to && to < from) return 'End date must be on or after the start date.';
  if (from < batch.startDate || (batch.endDate && to > batch.endDate)) {
    return 'Choose dates within the batch schedule.';
  }
  if (!learnerIds.length && !trainerIds.length) return 'Select learners, trainers or both.';
  if (learnerIds.length + trainerIds.length > LIMIT) return 'Select up to 50 people.';
  for (const ids of [learnerIds, trainerIds]) {
    if (new Set(ids).size !== ids.length || ids.some(id => !Number.isSafeInteger(id) || id < 1)) {
      return 'Check your selection for invalid or duplicate entries.';
    }
  }
  return '';
}

export function checkRosterResponse(data, payload, saving) {
  const keys = new Set([
    ...payload.learnerIds.map(id => 'L' + id),
    ...payload.trainerIds.map(id => 'T' + id),
  ]);
  const total = keys.size;
  if (data?.total !== total || !Array.isArray(data.issues) ||
      data.created !== (saving ? total : 0) || data.eligible !== total - data.issues.length ||
      (saving && data.issues.length) || data.issues.some(issue =>
        issue.batchId !== payload.batchId ||
        Boolean(issue.learnerId) === Boolean(issue.trainerId) ||
        !keys.delete(issue.learnerId ? 'L' + issue.learnerId : 'T' + issue.trainerId))) {
    throw new Error('Unexpected batch assignment response.');
  }
}
