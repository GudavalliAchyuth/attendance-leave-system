import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const settingsService = {
  async getSettings(config = {}) {
    const response = await apiClient.get(
      '/settings',
      config
    );

    return unwrapResponse(response);
  },

  async getApplicationSettings(config = {}) {
    const response = await apiClient.get(
      '/settings/application',
      config
    );

    return unwrapResponse(response);
  },

  async getSetting(key, config = {}) {
    const response = await apiClient.get(
      `/settings/${encodeURIComponent(key)}`,
      config
    );

    return unwrapResponse(response);
  },

  async updateSetting(key, value) {
    const response = await apiClient.put(
      `/settings/${encodeURIComponent(key)}`,
      {
        settingValue: value,
      }
    );

    return unwrapResponse(response);
  },

  async updateApplicationSettings(payload) {
    const response = await apiClient.put(
      '/settings/application',
      payload
    );

    return unwrapResponse(response);
  },
};

export default settingsService;