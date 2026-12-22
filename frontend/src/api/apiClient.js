import axios from 'axios';
import tokenManager from '@/auth/tokenManager';

const configuration = {
  baseURL: '/api',
  timeout: 30000,
  withCredentials: true,
  headers: {
    Accept: 'application/json',
  },
};

export const authClient = axios.create(configuration);

const apiClient = axios.create(configuration);

let refreshPromise = null;
let authQueue = Promise.resolve();

export function runAuthOperation(operation) {
  const result = authQueue.then(operation, operation);

  authQueue = result.catch(() => {});

  return result;
}

export async function csrfPost(path, body = null) {
  const response = await authClient.get('/auth/csrf');

  const csrf = response.data.data;

  if (!csrf?.headerName || !csrf?.token) {
    throw new Error('Unable to obtain CSRF token');
  }

  return authClient.post(path, body, {
    headers: {
      [csrf.headerName]: csrf.token,
    },
  });
}

export function refreshAccessToken() {
  if (!refreshPromise) {
    refreshPromise = runAuthOperation(async () => {
      try {
        const response = await csrfPost('/auth/refresh');

        const result = response.data.data;

        tokenManager.setToken(
          result.accessToken,
          result.expiresIn
        );

        return result.accessToken;
      } catch (error) {
        tokenManager.clearToken();
        throw error;
      }
    }).finally(() => {
      refreshPromise = null;
    });
  }

  return refreshPromise;
}

apiClient.interceptors.request.use(async (config) => {
  // Prevent accidental token transmission to external URLs.
  if (
    typeof config.url !== 'string' ||
    !config.url.startsWith('/') ||
    config.url.startsWith('//') ||
    config.url.includes('\\') ||
    config.baseURL !== '/api'
  ) {
    throw new Error('Invalid API request URL');
  }

  if (config.signal?.aborted) {
    throw new axios.CanceledError();
  }

  let token = tokenManager.getToken();

  if (token && tokenManager.isExpired()) {
    token = await refreshAccessToken();
  }

  if (config.signal?.aborted) {
    throw new axios.CanceledError();
  }

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

apiClient.interceptors.response.use(
  (response) => response,

  async (error) => {
    const originalRequest = error.config;

    if (
      error.response?.status !== 401 ||
      !originalRequest ||
      originalRequest._retry ||
      originalRequest.signal?.aborted ||
      !tokenManager.getToken()
    ) {
      return Promise.reject(error);
    }

    originalRequest._retry = true;

    try {
      const currentToken = tokenManager.getToken();

      const previousAuthorization =
        originalRequest.headers?.Authorization;

      const token =
        previousAuthorization !== `Bearer ${currentToken}` &&
        tokenManager.hasValidToken()
          ? currentToken
          : await refreshAccessToken();

      if (originalRequest.signal?.aborted) {
        throw new axios.CanceledError();
      }

      originalRequest.headers.Authorization = `Bearer ${token}`;

      return apiClient(originalRequest);
    } catch (refreshError) {
      return Promise.reject(refreshError);
    }
  }
);

export function unwrapResponse(response) {
  const body = response.data;

  if (body?.success !== true) {
    throw new Error(body?.message || 'Request failed');
  }

  return body.data;
}

export function getErrorMessage(error) {
  if (axios.isCancel(error)) {
    return 'Request cancelled.';
  }

  if (error.code === 'ECONNABORTED') {
    return 'Request timed out. Please try again.';
  }

  if (!error.response) {
    return axios.isAxiosError(error)
      ? 'Unable to connect to the server.'
      : error.message || 'An unexpected error occurred.';
  }

  const status = error.response.status;
  const message = error.response.data?.message;

  if (status >= 500) {
    return 'Server error. Please try again later.';
  }

  if (status === 401) {
    return message || 'Authentication required.';
  }

  if (status === 403) {
    return message || 'You do not have permission for this action.';
  }

  if (status === 404) {
    return message || 'Requested resource was not found.';
  }

  if (status === 409) {
    return message || 'The request conflicts with existing data.';
  }

  if (status === 422) {
    return message || 'A business rule prevents this operation.';
  }

  if (status === 429) {
    return 'Too many requests. Please try again later.';
  }

  return message || 'Unable to complete the request.';
}

export default apiClient;
