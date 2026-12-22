import { useEffect, useState } from 'react';
import leaveService from '@/services/leaveService';

export default function useCalendar(from, to, version, enabled = true) {
  const key = [from, to, version].join('/');
  const [response, setResponse] = useState(null);
  useEffect(() => {
    if (!enabled) return;
    const controller = new AbortController();
    const { signal } = controller;
    leaveService.calendar(from ? { from, to } : {}, signal)
      .then(data => {
        if (!data?.from || !data.to || !Array.isArray(data.available) || !data.excluded) throw new Error();
        if (!signal.aborted) setResponse({ key, data });
      })
      .catch(() => {
        if (!signal.aborted) setResponse({ key, failed: true });
      });
    return () => controller.abort();
  }, [from, to, key, enabled]);
  return enabled && response?.key === key ? response : null;
}
