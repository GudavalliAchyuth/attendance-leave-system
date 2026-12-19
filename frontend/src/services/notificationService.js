import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

export const NOTIFICATION_UPDATED_EVENT =
  'attendance:notifications-updated';

function notifyUpdated() {
  window.dispatchEvent(
    new Event(NOTIFICATION_UPDATED_EVENT)
  );
}

export const notificationService = {
  async getNotifications(
    params = {},
    config = {}
  ) {
    const response = await apiClient.get(
      '/notifications',
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getSummary(config = {}) {
    const response = await apiClient.get(
      '/notifications/summary',
      config
    );

    return unwrapResponse(response);
  },

  async getNotification(
    notificationId,
    config = {}
  ) {
    const response = await apiClient.get(
      `/notifications/${notificationId}`,
      config
    );

    return unwrapResponse(response);
  },

  async markAsRead(notificationId) {
    const response = await apiClient.patch(
      `/notifications/${notificationId}/read`
    );

    const result = unwrapResponse(response);

    notifyUpdated();

    return result;
  },

  async markAllAsRead() {
    const response = await apiClient.patch(
      '/notifications/read-all'
    );

    const result = unwrapResponse(response);

    notifyUpdated();

    return result;
  },
};

export default notificationService;