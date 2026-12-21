import apiClient, {
  csrfPost,
  refreshAccessToken,
  runAuthOperation,
  unwrapResponse,
} from '@/api/apiClient';

import tokenManager from '@/auth/tokenManager';

export const authService = {
  async login(identifier, password, setup) {
    return runAuthOperation(async () => {
      tokenManager.clearToken();

      const body = { identifier: identifier.trim(), password };
      if (setup) {
        body.newPassword = setup.newPassword;
        if (setup.setupToken) body.setupToken = setup.setupToken;
      }
      const response = setup?.emailOnly
        ? await csrfPost('/auth/email/login', { email: identifier.trim(), code: setup.emailOtp })
        : await csrfPost('/auth/login', body);

      const result = unwrapResponse(response);

      tokenManager.setToken(
        result.accessToken,
        result.expiresIn
      );

      return result.user;
    });
  },

  async refreshSession() {
    await refreshAccessToken();

    return true;
  },

  async logout() {
    return runAuthOperation(async () => {
      try {
        const response = await csrfPost('/auth/logout');

        unwrapResponse(response);
      } finally {
        tokenManager.clearToken();
      }
    });
  },

  async forgotPassword(email) {
    return runAuthOperation(async () => {
      const response = await csrfPost(
        '/auth/forgot-password',
        {
          email: email.trim(),
        }
      );

      unwrapResponse(response);

      return response.data.message;
    });
  },

  async resetPassword(
    token,
    newPassword,
    confirmPassword
  ) {
    return runAuthOperation(async () => {
      const response = await csrfPost(
        '/auth/reset-password',
        {
          token,
          newPassword,
          confirmPassword,
        }
      );

      unwrapResponse(response);

      tokenManager.clearToken();

      return response.data.message;
    });
  },

  async changePassword(
    currentPassword,
    newPassword,
    confirmPassword
  ) {
    const response = await apiClient.post(
      '/auth/change-password',
      {
        currentPassword,
        newPassword,
        confirmPassword,
      }
    );

    unwrapResponse(response);

    try {
      await this.logout();
    } finally {
      tokenManager.clearToken();
    }

    return response.data.message;
  },

  isAuthenticated() {
    return tokenManager.hasValidToken();
  },

  clearSession() {
    tokenManager.clearToken();
  },
};

export default authService;
