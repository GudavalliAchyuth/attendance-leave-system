export const MAX_ROWS = 50;
export const MAX_BYTES = 1024 * 1024;

export function bulkColumns(role) {
  if (role === 'ASSIGNMENT') return [
    { key: 'learnerCode', label: 'Learner Code', required: true },
    { key: 'batchCode', label: 'Batch Code', required: true },
  ];
  if (role !== 'LEARNER' && role !== 'TRAINER') {
    throw new Error('Choose the learner or trainer import first.');
  }
  const learner = role === 'LEARNER';
  return [
    { key: 'fullName', label: 'Full Name', required: true },
    { key: 'username', label: 'Username', required: true },
    { key: 'email', label: 'Email', required: true },
    { key: 'phone', label: 'Phone', required: false },
    { key: 'code', label: learner ? 'Learner Code' : 'Trainer Code', required: true },
    { key: 'additionalInfo', label: learner ? 'Institution' : 'Specialization', required: false },
    { key: 'date', label: learner ? 'Enrollment Date' : 'Joining Date', required: learner },
  ];
}

export function templateUrl(role, format) {
  bulkColumns(role);
  if (!['csv', 'xlsx'].includes(format)) throw new Error('Choose CSV or Excel.');
  return '/templates/' + role.toLowerCase() + '-import.' + format;
}

export function emptyBulkRow(role) {
  const fields = bulkColumns(role).map(({ key }) => [key, '']);
  return { ...Object.fromEntries(fields), password: '' };
}
