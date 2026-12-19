import apiClient, { unwrapResponse } from '@/api/apiClient';
import { bulkColumns, MAX_ROWS } from './bulkColumns.js';

async function submit(action, role, entries, signal) {
  const columns = bulkColumns(role);
  if (!Array.isArray(entries) || !entries.length || entries.length > MAX_ROWS) {
    throw new Error('Provide 1 to ' + MAX_ROWS + ' accounts.');
  }
  const rows = entries.map(({ row }) => {
    const fields = columns.map(({ key }) => [key, row[key] ?? '']);
    return { ...Object.fromEntries(fields), password: row.password ?? '' };
  });
  const response = await apiClient.post('/users/bulk/' + action, { role, rows }, { signal });
  return unwrapResponse(response);
}

export default {
  preview: (role, entries, signal) => submit('preview', role, entries, signal),
  confirm: (role, entries, signal) => submit('confirm', role, entries, signal),
};
