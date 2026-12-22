import { useCallback, useEffect, useState } from 'react';
import apiClient, { getErrorMessage, unwrapResponse } from '@/api/apiClient';

export default function useDashboard(load, watch) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [warnings, setWarnings] = useState([]);
  const [reload, setReload] = useState(0);

  const refresh = useCallback(() => {
    setReload(value => value + 1);
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;

    async function requestDashboard() {
      setLoading(true);
      setError('');
      try {
        const result = await load({ signal });
        if (!signal.aborted) setData(result);
      } catch (err) {
        if (!signal.aborted) setError(getErrorMessage(err));
      } finally {
        if (!signal.aborted) setLoading(false);
      }
    }

    async function requestWarnings() {
      setWarnings([]);
      if (!watch) return;
      try {
        const records = unwrapResponse(
          await apiClient.get('/attendance/watch/' + watch, { signal })
        );
        if (!signal.aborted) setWarnings(records);
      } catch {
        if (!signal.aborted) setWarnings(null);
      }
    }

    requestDashboard();
    requestWarnings();
    return () => controller.abort();
  }, [load, watch, reload]);

  return { data, loading, error, warnings, refresh };
}
