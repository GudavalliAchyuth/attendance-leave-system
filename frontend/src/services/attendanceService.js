import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const attendanceService = {
  async markBulkAttendance(
    batchId,
    attendanceDate,
    entries
  ) {
    const response = await apiClient.post(
      '/attendance/bulk',
      {
        batchId,
        attendanceDate,
        entries,
      }
    );

    return unwrapResponse(response);
  },

  async markIndividualAttendance(
    batchId,
    date,
    entry
  ) {
    const response = await apiClient.post(
      `/attendance/batches/${batchId}/mark`,
      entry,
      {
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async correctAttendance(
    attendanceId,
    payload
  ) {
    const response = await apiClient.patch(
      `/attendance/${attendanceId}/correct`,
      payload
    );

    return unwrapResponse(response);
  },

  async getDailyAttendance(
    batchId,
    date,
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/batches/${batchId}/daily`,
      {
        ...config,
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async getDailyOverview(
    role,
    batchId,
    date,
    config = {}
  ) {
    if (!['ADMIN', 'TRAINER'].includes(role)) {
      throw new Error('Invalid attendance management role.');
    }

    const response = await apiClient.get(
      `/dashboard/${role.toLowerCase()}/batches/${batchId}/daily`,
      {
        ...config,
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async getLearnerHistory(
    learnerId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/learners/${learnerId}/history`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getOwnHistory(
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      '/attendance/me/history',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getAcademyHistory(params, config = {}) {
    return unwrapResponse(await apiClient.get('/attendance/history', { ...config, params }));
  },

  async getBatchHistory(
    batchId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/batches/${batchId}/history`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getLearnerSummary(
    learnerId,
    fromDate,
    toDate,
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/learners/${learnerId}/summary`,
      {
        ...config,
        params: { fromDate, toDate },
      }
    );

    return unwrapResponse(response);
  },

  async getOwnSummary(
    fromDate,
    toDate,
    config = {}
  ) {
    const response = await apiClient.get(
      '/attendance/me/summary',
      {
        ...config,
        params: { fromDate, toDate },
      }
    );

    return unwrapResponse(response);
  },

  async getBatchSummary(
    batchId,
    fromDate,
    toDate,
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/batches/${batchId}/summary`,
      {
        ...config,
        params: { fromDate, toDate },
      }
    );

    return unwrapResponse(response);
  },

  async getAttendanceAudit(
    attendanceId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/audit/records/${attendanceId}`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getLearnerAudit(
    learnerId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/audit/learners/${learnerId}`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getBatchAudit(
    batchId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/attendance/audit/batches/${batchId}`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },
};

export default attendanceService;
