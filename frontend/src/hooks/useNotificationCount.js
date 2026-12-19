import {
  useCallback,
  useEffect,
  useState,
} from 'react';

import {
  useAuth,
} from '@/context/AuthContext';

import notificationService, {
  NOTIFICATION_UPDATED_EVENT,
} from '@/services/notificationService';

const REFRESH_INTERVAL = 60_000;

export default function useNotificationCount() {
  const { user, authenticated } = useAuth();

  const userId = user?.id;

  const [state, setState] = useState({
    userId: null,
    unreadCount: 0,
    loading: true,
    error: false,
  });

  const [reloadKey, setReloadKey] =
    useState(0);

  const refresh = useCallback(() => {
    setReloadKey(
      (previous) => previous + 1
    );
  }, []);

  useEffect(() => {
    if (!authenticated || !userId) {
      return;
    }

    let active = true;
    let controller = null;

    async function loadCount() {
      controller?.abort();

      const request = new AbortController();

      controller = request;

      try {
        const result =
          await notificationService.getSummary({
            signal: request.signal,
          });

        if (
          !active ||
          request.signal.aborted
        ) {
          return;
        }

        const count = Number(
          result.unreadNotifications
        );

        if (
          !Number.isInteger(count) ||
          count < 0
        ) {
          throw new Error(
            'Invalid notification count.'
          );
        }

        setState({
          userId,
          unreadCount: count,
          loading: false,
          error: false,
        });
      } catch {
        if (
          !active ||
          request.signal.aborted
        ) {
          return;
        }

        setState((previous) => ({
          userId,
          unreadCount:
            previous.userId === userId
              ? previous.unreadCount
              : 0,
          loading: false,
          error: true,
        }));
      }
    }

    function handleVisibilityChange() {
      if (
        document.visibilityState === 'visible'
      ) {
        loadCount();
      }
    }

    function handleInterval() {
      if (
        document.visibilityState === 'visible'
      ) {
        loadCount();
      }
    }

    loadCount();

    const intervalId = window.setInterval(
      handleInterval,
      REFRESH_INTERVAL
    );

    window.addEventListener(
      NOTIFICATION_UPDATED_EVENT,
      loadCount
    );

    document.addEventListener(
      'visibilitychange',
      handleVisibilityChange
    );

    return () => {
      active = false;

      controller?.abort();

      window.clearInterval(intervalId);

      window.removeEventListener(
        NOTIFICATION_UPDATED_EVENT,
        loadCount
      );

      document.removeEventListener(
        'visibilitychange',
        handleVisibilityChange
      );
    };
  }, [
    authenticated,
    userId,
    reloadKey,
  ]);

  const currentUser =
    authenticated &&
    Boolean(userId) &&
    state.userId === userId;

  return {
    unreadCount:
      currentUser
        ? state.unreadCount
        : 0,

    loading:
      authenticated &&
      (!currentUser || state.loading),

    error:
      currentUser && state.error,

    refresh,
  };
}