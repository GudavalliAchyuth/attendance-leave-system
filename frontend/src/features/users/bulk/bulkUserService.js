import apiClient, { unwrapResponse } from '@/api/apiClient';
import { bulkColumns, MAX_ROWS } from './bulkColumns.js';

function validPassword(value) {
  return typeof value === 'string' && value.trim() && !value.includes('\0') &&
    Array.from(value).length >= 12 && new TextEncoder().encode(value).length <= 72;
}

function payload(role, entries, mode, commonPassword) {
  const columns = bulkColumns(role);
  if (!Array.isArray(entries) || !entries.length || entries.length > MAX_ROWS) {
    throw new Error('Provide 1 to ' + MAX_ROWS + ' accounts.');
  }
  if (!['GENERATED', 'INDIVIDUAL', 'COMMON'].includes(mode)) {
    throw new Error('Choose a password option.');
  }
  const seen = new Set();
  const rows = entries.map(({ row }, index) => {
    const data = Object.fromEntries(columns.map(({ key }) => [key, row[key] ?? '']));
    if (mode === 'INDIVIDUAL') {
      if (!validPassword(row.password)) {
        throw new Error('Account ' + (index + 1) + ' needs a password of at least 12 characters and at most 72 UTF-8 bytes.');
      }
      if (seen.has(row.password)) {
        throw new Error('Account ' + (index + 1) + ' repeats a password. Choose a unique one or use common mode.');
      }
      seen.add(row.password);
      data.password = row.password;
    }
    return data;
  });
  if (mode !== 'COMMON') return { role, mode, rows };
  if (!validPassword(commonPassword)) {
    throw new Error('Enter a common password of at least 12 characters and at most 72 UTF-8 bytes.');
  }
  return { role, mode, rows, commonPassword };
}

function checkDeliveries(deliveries, rows, mode) {
  const expected = new Set(rows.map(row => row.username.trim().toLowerCase()));
  const unique = new Set();
  const error = new Error('Incomplete account delivery.');
  if (!Array.isArray(deliveries) || deliveries.length !== rows.length) throw error;
  for (const item of deliveries) {
    if (!expected.delete(item?.username?.toLowerCase()) ||
        !Number.isFinite(Date.parse(item.expiresAt))) throw error;
    const secret = mode === 'COMMON' ? item.activationCode : item.temporaryPassword;
    if ((mode !== 'COMMON' && item.activationCode != null) ||
        (mode !== 'GENERATED' && item.temporaryPassword != null)) throw error;
    if (mode !== 'INDIVIDUAL') {
      if (typeof secret !== 'string' || !secret.trim() || unique.has(secret)) throw error;
      unique.add(secret);
    }
  }
}

async function submit(action, role, entries, options, signal) {
  const body = payload(role, entries, options.mode, options.commonPassword);
  const response = await apiClient.post('/users/bulk/temporary/' + action, body, {
    signal, timeout: action === 'confirm' ? 180000 : 30000,
  });
  const data = unwrapResponse(response);
  const result = action === 'preview' ? data : data?.result;
  const count = entries.length;
  if (result?.total !== count || !Number.isInteger(result.valid) ||
      !Number.isInteger(result.invalid) || result.valid < 0 || result.invalid < 0 ||
      result.valid + result.invalid !== count || !Array.isArray(result.issues) ||
      result.created !== (action === 'confirm' && !result.invalid ? count : 0)) {
    throw new Error('Unexpected import result.');
  }
  if (result.created) {
    checkDeliveries(data.deliveries, body.rows, body.mode);
    return { result, deliveries: data.deliveries };
  }
  return { result };
}

export default {
  preview: (...args) => submit('preview', ...args),
  confirm: (...args) => submit('confirm', ...args),
};
