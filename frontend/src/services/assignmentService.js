import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const assignmentService = {
  async assignLearner(payload) {
    const response = await apiClient.post(
      '/assignments/learners',
      payload
    );

    return unwrapResponse(response);
  },

  async assignTrainer(payload) {
    const response = await apiClient.post(
      '/assignments/trainers',
      payload
    );

    return unwrapResponse(response);
  },

  async getCurrentTrainerRoster(batchId, config = {}) {
    const response = await apiClient.get(
      `/assignments/batches/${batchId}/trainer-roster`, config
    );
    return unwrapResponse(response).map(({ assignment, email, phone }) => ({
      ...assignment, email, phone,
    }));
  },

  async getBatchLearners(
    batchId,
    date,
    config = {}
  ) {
    const response = await apiClient.get(
      `/assignments/batches/${batchId}/learners`,
      {
        ...config,
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async getBatchTrainers(
    batchId,
    date,
    config = {}
  ) {
    const response = await apiClient.get(
      `/assignments/batches/${batchId}/trainers`,
      {
        ...config,
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async transferLearner(
    learnerId,
    targetBatchId,
    transferDate
  ) {
    const response = await apiClient.post(
      '/assignments/learners/transfer',
      {
        learnerId,
        targetBatchId,
        transferDate,
      }
    );

    return unwrapResponse(response);
  },

  async endLearnerAssignment(
    assignmentId,
    assignedTo
  ) {
    const response = await apiClient.patch(
      `/assignments/learners/${assignmentId}/end`,
      { assignedTo }
    );

    return unwrapResponse(response);
  },

  async endTrainerAssignment(
    assignmentId,
    assignedTo
  ) {
    const response = await apiClient.patch(
      `/assignments/trainers/${assignmentId}/end`,
      { assignedTo }
    );

    return unwrapResponse(response);
  },

  async extendLearnerAssignment(assignmentId, assignedTo) {
    return unwrapResponse(await apiClient.patch(
      `/assignments/learners/${assignmentId}/extend`, { assignedTo }
    ));
  },

  async extendTrainerAssignment(assignmentId, assignedTo) {
    return unwrapResponse(await apiClient.patch(
      `/assignments/trainers/${assignmentId}/extend`, { assignedTo }
    ));
  },

  async getLearnerHistory(
    learnerId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/assignments/learners/${learnerId}/history`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getTrainerHistory(
    trainerId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/assignments/trainers/${trainerId}/history`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },
};

export default assignmentService;