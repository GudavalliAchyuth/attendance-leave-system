import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const dashboardService = {
  async getAdminDashboard(config = {}) {
    const response = await apiClient.get(
      '/dashboard/admin',
      config
    );

    return unwrapResponse(response);
  },

  async getTrainerDashboard(config = {}) {
    const response = await apiClient.get(
      '/dashboard/trainer',
      config
    );

    return unwrapResponse(response);
  },

  async getLearnerDashboard(config = {}) {
    const response = await apiClient.get(
      '/dashboard/learner',
      config
    );

    return unwrapResponse(response);
  },

  async getAdminBatchDaily(batchId, date) {
    const response = await apiClient.get(
      `/dashboard/admin/batches/${batchId}/daily`,
      {
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async getTrainerBatchDaily(batchId, date) {
    const response = await apiClient.get(
      `/dashboard/trainer/batches/${batchId}/daily`,
      {
        params: { date },
      }
    );

    return unwrapResponse(response);
  },

  async getLearnerCalendar(month) {
    const response = await apiClient.get(
      '/dashboard/learner/calendar',
      {
        params: { month },
      }
    );

    return unwrapResponse(response);
  },

  async getLearnerHistory(params = {}) {
    const response = await apiClient.get(
      '/dashboard/learner/history',
      { params }
    );

    return unwrapResponse(response);
  },
};

export default dashboardService;