import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const holidayService = {
  async getHolidays(params = {}, config = {}) {
    const response = await apiClient.get(
      '/holidays',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getHoliday(holidayId, config = {}) {
    const response = await apiClient.get(
      `/holidays/${holidayId}`,
      config
    );

    return unwrapResponse(response);
  },

  async createHoliday(payload) {
    const response = await apiClient.post(
      '/holidays',
      payload
    );

    return unwrapResponse(response);
  },

  async updateHoliday(holidayId, payload) {
    const response = await apiClient.put(
      `/holidays/${holidayId}`,
      payload
    );

    return unwrapResponse(response);
  },

  async deleteHoliday(holidayId) {
    await apiClient.delete(
      `/holidays/${holidayId}`
    );
  },

  async getCalendar(params = {}, config = {}) {
    const response = await apiClient.get(
      '/holidays/calendar',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },
};

export default holidayService;