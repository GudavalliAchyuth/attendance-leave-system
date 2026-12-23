import apiClient, {
  unwrapResponse,
} from '@/api/apiClient';

function getResource(role) {
  switch (role) {
    case 'LEARNER':
      return '/learners';

    case 'TRAINER':
      return '/trainers';

    default:
      throw new Error('Unsupported account role');
  }
}

export const accountService = {
  async getAccounts(role, params = {}, config = {}) {
    const response = await apiClient.get(
      getResource(role),
      {
        ...config,
        params,
      }
    );

    return unwrapResponse(response);
  },

  async getAccount(role, profileId) {
    const response = await apiClient.get(
      `${getResource(role)}/${profileId}`
    );

    return unwrapResponse(response);
  },

  async createAccount(role, payload) {
    const response = await apiClient.post(
      getResource(role),
      payload
    );

    return unwrapResponse(response);
  },

  async updateAccount(role, profileId, payload) {
    const response = await apiClient.put(
      `${getResource(role)}/${profileId}`,
      payload
    );

    return unwrapResponse(response);
  },

  async updateAccountStatus(userId, active) {
    const response = await apiClient.patch(
      `/users/${userId}/status`,
      { active }
    );

    return unwrapResponse(response);
  },

  async getOwnProfile(role) {
    const response = await apiClient.get(
      `${getResource(role)}/me`
    );

    return unwrapResponse(response);
  },

  // Get the current user's personal information.
  async getMyProfile(config = {}) {
    const response = await apiClient.get(
      '/profile',
      config
    );

    return unwrapResponse(response);
  },

  // Update only the allowed personal information.
  async updateMyProfile({ fullName, phone }) {
    const response = await apiClient.put(
      '/profile',
      {
        fullName: fullName.trim(),
        phone: phone?.trim() || null,
      }
    );

    return unwrapResponse(response);
  },

  async changeUsername(payload) {
    return apiClient.put('/profile/username', payload);
  },

  async requestEmailChange(payload) {
    return apiClient.post('/profile/email/request', payload);
  },

  async verifyEmailChange(payload) {
    return apiClient.put('/profile/email/verify', payload);
  },

  async getLearners(params = {}, config = {}) {
    return accountService.getAccounts(
      'LEARNER',
      params,
      config
    );
  },

  async getTrainers(params = {}, config = {}) {
    return accountService.getAccounts(
      'TRAINER',
      params,
      config
    );
  },
};

export default accountService;