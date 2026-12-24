export const ATTENDANCE_CHART_COLORS = Object.freeze({
  present: '#16a34a', absent: '#dc2626', late: '#d97706',
  leave: '#0284c7', pending: '#94a3b8', cancelled: '#64748b',
});

export const ATTENDANCE_CHART_LABELS = Object.freeze({
  present: 'Present', absent: 'Absent', late: 'Late',
  leave: 'Approved leave', pending: 'Pending', cancelled: 'Cancelled',
});

export function formatDistributionPercentage(value, total) {
  if (!Number.isFinite(value) || !Number.isFinite(total) ||
      value < 0 || total <= 0 || value > total) return 'N/A';
  return `${(value / total * 100).toFixed(1)}%`;
}
