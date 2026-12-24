import { useEffect, useState } from 'react';
import apiClient, { unwrapResponse, getErrorMessage } from '@/api/apiClient';

export default function useAttendanceTrend(revision) {
  const [state, setState] = useState({ revision: null, data: null, error: '' });
  useEffect(() => {
    const controller = new AbortController();
    apiClient.get('/reports/analytics/trend', {
      params: { months: 3 }, signal: controller.signal,
    }).then(response => {
      if (!controller.signal.aborted) setState({ revision, data: unwrapResponse(response), error: '' });
    }).catch(error => {
      if (!controller.signal.aborted) setState({ revision, data: null, error: getErrorMessage(error) });
    });
    return () => controller.abort();
  }, [revision]);
  return state.revision === revision && (state.data || state.error)
    ? { ...state, loading: false }
    : { data: null, error: '', loading: true };
}
