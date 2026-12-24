import { useEffect, useState } from 'react';
import apiClient, { unwrapResponse, getErrorMessage } from '@/api/apiClient';

export default function useAttendancePeriodTrend(revision, period) {
  const [state, setState] = useState(null);
  useEffect(() => {
    if (period === 'monthly') return;
    const controller = new AbortController();
    apiClient.get('/reports/analytics/period-trend', {
      params: { period }, signal: controller.signal,
    }).then(response => {
      if (!controller.signal.aborted) setState({ revision, period, data: unwrapResponse(response), error: '' });
    }).catch(error => {
      if (!controller.signal.aborted) setState({ revision, period, data: null, error: getErrorMessage(error) });
    });
    return () => controller.abort();
  }, [revision, period]);
  if (period === 'monthly') return { data: null, error: '', loading: false };
  return state && state.revision === revision && state.period === period
    ? { ...state, loading: false }
    : { data: null, error: '', loading: true };
}
