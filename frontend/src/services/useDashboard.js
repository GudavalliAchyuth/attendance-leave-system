import { useEffect, useState } from 'react';
import apiClient, { getErrorMessage, unwrapResponse } from '@/api/apiClient';

export default function useDashboard(load, watch) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [warnings, setWarnings] = useState([]);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    async function request() {
      setLoading(true);
      setError('');
      setWarnings([]);
      try {
        const result = await load({ signal });
        if (signal.aborted) return;
        setData(result);
      } catch (err) {
        if (!signal.aborted) setError(getErrorMessage(err));
        return;
      } finally {
        if (!signal.aborted) setLoading(false);
      }
      if (watch) {
        try {
          const records = unwrapResponse(await apiClient.get('/attendance/watch/' + watch, { signal }));
          if (!signal.aborted) setWarnings(records);
        } catch {
          if (!signal.aborted) setWarnings(null);
        }
      }
    }
    request();
    return () => controller.abort();
  }, [load, watch, reload]);

  return { data, loading, error, warnings, refresh: () => setReload(value => value + 1) };
}
