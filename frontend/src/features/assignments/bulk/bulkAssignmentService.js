import apiClient, { unwrapResponse } from '@/api/apiClient';
import batchService from '@/services/batchService';

export const MAX_SELECTION = 50;

export function searchOptions(kind, params, signal) {
  if (kind === 'BATCH') {
    const { keyword, page, size } = params;
    return batchService.getActiveBatches({ keyword, page, size }, { signal });
  }
  return apiClient.get('/assignments/candidates', {
    params: { ...params, role: kind },
    signal,
  }).then(unwrapResponse);
}

export function assignmentPayload({ role, people, batches, assignedFrom, assignedTo }) {
  const learners = role === 'LEARNER';
  if (!learners && role !== 'TRAINER') throw new Error('Choose a valid role.');
  const single = learners ? batches : people;
  const many = learners ? people : batches;
  const ids = many.map(item => item.id);
  if (single.length !== 1 || !ids.length || ids.length > MAX_SELECTION ||
      new Set(ids).size !== ids.length ||
      ![single[0].id, ...ids].every(id => Number.isSafeInteger(id) && id > 0)) {
    throw new Error('Check your selection before continuing.');
  }
  if (!assignedFrom || (assignedTo && assignedTo < assignedFrom)) {
    throw new Error('Check the assignment dates.');
  }
  return {
    ...(learners
      ? { batchId: single[0].id, learnerIds: ids }
      : { trainerId: single[0].id, batchIds: ids }),
    assignedFrom,
    assignedTo: assignedTo || null,
  };
}

async function submit(draft, action, signal) {
  const payload = assignmentPayload(draft);
  const path = draft.role === 'LEARNER' ? 'learners' : 'trainers';
  const response = await apiClient.post(
    `/assignments/bulk/${path}/${action}`, payload, { signal }
  );
  return unwrapResponse(response);
}

export const previewAssignments = (draft, signal) => submit(draft, 'preview', signal);
export const confirmAssignments = draft => submit(draft, 'confirm');
