import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const batchService = {
  async getBatches(params = {}, config = {}) {
    const response = await apiClient.get(
      '/batches',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getBatch(batchId, config = {}) {
    const response = await apiClient.get(
      `/batches/${batchId}`,
      config
    );

    return unwrapResponse(response);
  },

  async createBatch(payload) {
    const response = await apiClient.post(
      '/batches',
      payload
    );

    return unwrapResponse(response);
  },

  async updateBatch(batchId, payload) {
    const response = await apiClient.put(
      `/batches/${batchId}`,
      payload
    );

    return unwrapResponse(response);
  },

  async updateBatchStatus(batchId, status) {
    const response = await apiClient.patch(
      `/batches/${batchId}/status`,
      { status }
    );

    return unwrapResponse(response);
  },

  async getMyBatches(config = {}) {
    const response = await apiClient.get(
      '/batches/me',
      config
    );

    return unwrapResponse(response);
  },

  async getActiveBatches(params = {}, config = {}) {
    return batchService.getBatches(
      {
        ...params,
        status: 'ACTIVE',
      },
      config
    );
  },
};

export default batchService;
