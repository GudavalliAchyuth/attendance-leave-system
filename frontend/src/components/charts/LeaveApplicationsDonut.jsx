import { Box, Stack, Typography } from '@mui/material';
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';
import AttendanceChartTooltip from './AttendanceChartTooltip';
import { formatDistributionPercentage } from './attendanceChartConfig';

export default function LeaveApplicationsDonut({ items }) {
  const total = items.reduce((sum, item) => sum + item.value, 0);
  const slices = items.filter((item) => item.value > 0);
  return (
    <Stack spacing={2} sx={{ minWidth: 0 }}>
      <Stack direction={{ xs: 'column', lg: 'row' }} alignItems="center" spacing={2}>
        <Box sx={{ position: 'relative', width: { xs: '100%', lg: '44%' }, maxWidth: 240, height: 200, flexShrink: 0 }}>
          {total > 0 ? (
            <ResponsiveContainer width="100%" height="100%" minWidth={0}>
              <PieChart>
                <Pie data={slices} dataKey="value" nameKey="name" innerRadius="64%" outerRadius="88%" stroke="none" isAnimationActive={false}>
                  {slices.map((item) => <Cell key={item.name} fill={item.color} />)}
                </Pie>
                <Tooltip content={<AttendanceChartTooltip total={total} />} />
              </PieChart>
            </ResponsiveContainer>
          ) : <Box sx={{ position: 'absolute', inset: 18, border: '18px solid', borderColor: 'divider', borderRadius: '50%', width: 164, height: 164, mx: 'auto' }} />}
          <Stack sx={{ position: 'absolute', inset: 0, pointerEvents: 'none' }} alignItems="center" justifyContent="center">
            <Typography variant="h4" fontWeight={700}>{total}</Typography>
            <Typography variant="caption" color="text.secondary">Applications</Typography>
          </Stack>
        </Box>
        <Stack spacing={1.5} sx={{ flex: 1, width: '100%', minWidth: 0 }}>
          {items.map((item) => (
            <Stack key={item.name} direction="row" alignItems="center" spacing={1}>
              <Box sx={{ width: 10, height: 10, borderRadius: '50%', bgcolor: item.color, flexShrink: 0 }} />
              <Typography variant="body2" sx={{ flex: 1 }}>{item.name}</Typography>
              <Typography variant="body2" fontWeight={700}>{item.value}</Typography>
              <Typography variant="caption" color="text.secondary" sx={{ minWidth: 48, textAlign: 'right' }}>{total > 0 ? formatDistributionPercentage(item.value, total) : 'N/A'}</Typography>
            </Stack>
          ))}
        </Stack>
      </Stack>
      {total === 0 && <Typography variant="body2" color="text.secondary">No leave applications in this period.</Typography>}
      <Typography variant="caption" color="text.secondary">Distribution by application status, not approved leave days.</Typography>
    </Stack>
  );
}
