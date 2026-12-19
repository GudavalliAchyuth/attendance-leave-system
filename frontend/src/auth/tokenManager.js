let accessToken = null;
let expiresAt = 0;

const listeners = new Set();

function notifyListeners() {
  listeners.forEach((listener) => listener());
}

export const tokenManager = {
  setToken(token, expiresIn) {
    if (
      typeof token !== 'string' ||
      !token.trim() ||
      !Number.isFinite(Number(expiresIn)) ||
      Number(expiresIn) <= 0
    ) {
      throw new Error('Invalid authentication token');
    }

    accessToken = token;
    expiresAt = Date.now() + Number(expiresIn) * 1000;

    notifyListeners();
  },

  getToken() {
    return accessToken;
  },

  getExpiresAt() {
    return expiresAt;
  },

  isExpired(bufferSeconds = 30) {
    return (
      !accessToken ||
      Date.now() >= expiresAt - bufferSeconds * 1000
    );
  },

  hasValidToken() {
    return !this.isExpired(0);
  },

  clearToken() {
    accessToken = null;
    expiresAt = 0;

    notifyListeners();
  },

  subscribe(listener) {
    listeners.add(listener);

    return () => {
      listeners.delete(listener);
    };
  },
};

export default tokenManager;