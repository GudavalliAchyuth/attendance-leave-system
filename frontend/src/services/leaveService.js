import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const leaveService = {
  async applyLeave(payload) {
    const response = await apiClient.post(
      '/leaves',
      payload
    );

    return unwrapResponse(response);
  },

  async getApplications(
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      '/leaves',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getOwnApplications(
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      '/leaves/me',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getApplication(
    leaveId,
    config = {}
  ) {
    const response = await apiClient.get(
      `/leaves/${leaveId}`,
      config
    );

    return unwrapResponse(response);
  },

  async decideLeave(
    leaveId,
    payload
  ) {
    const response = await apiClient.patch(
      `/leaves/${leaveId}/decision`,
      payload
    );

    return unwrapResponse(response);
  },

  async approveLeave(
    leaveId,
    version,
    remarks = ''
  ) {
    return this.decideLeave(
      leaveId,
      {
        decision: 'APPROVED',
        remarks: remarks.trim() || null,
        version,
      }
    );
  },

  async rejectLeave(
    leaveId,
    version,
    remarks
  ) {
    return this.decideLeave(
      leaveId,
      {
        decision: 'REJECTED',
        remarks: remarks.trim(),
        version,
      }
    );
  },

  async cancelLeave(leaveId) {
    const response = await apiClient.patch(
      `/leaves/${leaveId}/cancel`
    );

    return unwrapResponse(response);
  },

  async getOwnBalance(
    fromDate,
    toDate,
    config = {}
  ) {
    const response = await apiClient.get(
      '/leaves/me/balance',
      {
        ...config,
        params: {
          fromDate,
          toDate,
        },
      }
    );

    return unwrapResponse(response);
  },
};

export default leaveService;