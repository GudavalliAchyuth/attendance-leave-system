import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const leaveService = {
  async calendar(params, signal) {
    return unwrapResponse(await apiClient.get('/leaves/me/calendar', { params, signal }));
  },

  async downloadDocument(id) {
    const response = await apiClient.get(`/leaves/${id}/document`, {
      responseType: 'blob',
      headers: { Accept: 'application/octet-stream, application/json' },
    });
    const disposition = response.headers['content-disposition'] || '';
    const extension = disposition.match(/[.](pdf|jpg|png)\b/i)?.[1];
    if (!extension || !response.data.size) throw new Error('Invalid document');
    const url = URL.createObjectURL(response.data);
    const link = document.createElement('a');
    link.href = url;
    link.download = `leave-${id}.${extension}`;
    document.body.append(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 60000);
  },

  async applyLeave(payload, file = null) {
    if (file) {
      const form = new FormData();
      form.append('application', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
      form.append('document', file);
      return unwrapResponse(await apiClient.post('/leaves/with-document', form));
    }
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
