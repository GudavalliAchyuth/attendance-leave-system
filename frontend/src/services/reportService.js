import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

function resolveFilename(header, fallback) {
  if (!header) return fallback;

  const encoded = header.match(
    /filename\*=UTF-8''([^;]+)/i
  );

  const plain = header.match(
    /filename="?([^";]+)"?/i
  );

  let filename;

  try {
    filename = encoded
      ? decodeURIComponent(encoded[1])
      : plain?.[1] || fallback;
  } catch {
    filename = fallback;
  }

  return Array.from(filename, (character) =>
    character.charCodeAt(0) < 32 ||
    '<>:"/\\|?*'.includes(character)
      ? '_'
      : character
  ).join('');
}

export const reportService = {
  async getDailyReport(params = {}, config = {}) {
    const response = await apiClient.get(
      '/reports/daily',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getTrainerMonthlyBatches(month, signal) {
    return unwrapResponse(await apiClient.get('/reports/monthly/batches', {
      params: { month }, signal,
    }));
  },

  async getMonthlyReport(params = {}, config = {}) {
    const response = await apiClient.get(
      '/reports/monthly',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getBatchReport(
    batchId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/reports/batches/${batchId}`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getLearnerReport(
    learnerId,
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      `/reports/learners/${learnerId}`,
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getOwnReport(params = {}, config = {}) {
    const response = await apiClient.get(
      '/reports/me',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async trainerDetail(params, signal) {
    return unwrapResponse(await apiClient.get('/reports/trainer/learner', { params, signal }));
  },

  async exportTrainerDetail(params, format, signal) {
    return reportService.exportReport({
      format, reportType: 'INDIVIDUAL', filters: { fromDate: params.month + '-01' },
    }, { params: { ...params, format }, signal }, '/reports/trainer/learner/export');
  },

  async exportReport(payload, config = {}, path = '/reports/export') {
    try {
      const response = await apiClient.post(
        path,
        path === '/reports/export' ? payload : null,
        {
          ...config,
          responseType: 'blob',
          timeout: 120000,
        }
      );

      const extension =
        payload.format === 'CSV'
          ? 'csv'
          : 'xlsx';

      const fallback =
        `${payload.reportType.toLowerCase()}` +
        `-report-${payload.filters.fromDate}` +
        `.${extension}`;

      const filename = resolveFilename(
        response.headers['content-disposition'],
        fallback
      );

      const blob = response.data;

      if (!(blob instanceof Blob) || blob.size === 0) {
        throw new Error(
          'The server returned an empty report.'
        );
      }

      const contentType =
        response.headers['content-type'] ||
        blob.type ||
        '';

      if (
        contentType.includes('application/json') ||
        contentType.includes('text/html')
      ) {
        throw new Error(
          'The server did not return a valid report file.'
        );
      }

      const url = URL.createObjectURL(blob);

      const link = document.createElement('a');

      link.href = url;
      link.download = filename;

      document.body.appendChild(link);

      try {
        link.click();
      } finally {
        link.remove();

        setTimeout(
          () => URL.revokeObjectURL(url),
          1000
        );
      }

      return {
        filename,
        size: blob.size,
      };
    } catch (error) {
      const responseData = error.response?.data;

      if (responseData instanceof Blob) {
        try {
          error.response.data = JSON.parse(
            await responseData.text()
          );
        } catch {
          // Preserve the original HTTP error.
        }
      }

      throw error;
    }
  },
};

export default reportService;
