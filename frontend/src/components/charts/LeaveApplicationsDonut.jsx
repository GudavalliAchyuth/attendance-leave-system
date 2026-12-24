import { Box, Stack, Typography } from '@mui/material';

import {
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
} from 'recharts';

import AttendanceChartTooltip from './AttendanceChartTooltip';
import { formatDistributionPercentage } from './attendanceChartConfig';

export default function LeaveApplicationsDonut({ items }) {
  const total = items.reduce(
    (sum, item) => sum + item.value,
    0
  );

  const slices = items.filter((item) => item.value > 0);

  return (
    <Stack spacing={1.5} sx={{ minWidth: 0 }}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        alignItems="center"
        spacing={2}
      >
        {total > 0 && (
          <Box
            sx={{
              position: 'relative',
              width: 148,
              height: 148,
              flexShrink: 0,
            }}
          >
            <ResponsiveContainer
              width="100%"
              height="100%"
              minWidth={0}
            >
              <PieChart
                margin={{
                  top: 0,
                  right: 0,
                  bottom: 0,
                  left: 0,
                }}
              >
                <Pie
                  data={slices}
                  dataKey="value"
                  nameKey="name"
                  cx="50%"
                  cy="50%"
                  innerRadius={48}
                  outerRadius={70}
                  stroke="none"
                  isAnimationActive={false}
                >
                  {slices.map((item) => (
                    <Cell
                      key={item.name}
                      fill={item.color}
                    />
                  ))}
                </Pie>

                <Tooltip
                  content={
                    <AttendanceChartTooltip total={total} />
                  }
                />
              </PieChart>
            </ResponsiveContainer>

            <Box
              sx={{
                position: 'absolute',
                top: '50%',
                left: '50%',
                transform: 'translate(-50%, -50%)',
                pointerEvents: 'none',
                textAlign: 'center',
                width: 94,
              }}
            >
              <Typography
                component="div"
                fontWeight={700}
                sx={{
                  fontSize: total >= 10000 ? 18 : 28,
                  lineHeight: 1.15,
                  fontVariantNumeric: 'tabular-nums',
                }}
              >
                {total}
              </Typography>

              <Typography
                component="div"
                variant="caption"
                color="text.secondary"
                sx={{ fontSize: 10 }}
              >
                Applications
              </Typography>
            </Box>
          </Box>
        )}

        <Stack
          spacing={1}
          sx={{
            flex: 1,
            width: '100%',
            minWidth: 0,
          }}
        >
          {items.map((item) => (
            <Stack
              key={item.name}
              direction="row"
              alignItems="center"
              spacing={1}
            >
              <Box
                sx={{
                  width: 9,
                  height: 9,
                  borderRadius: '50%',
                  bgcolor: item.color,
                  flexShrink: 0,
                }}
              />

              <Typography
                variant="body2"
                sx={{ flex: 1, minWidth: 0 }}
              >
                {item.name}
              </Typography>

              <Typography
                variant="body2"
                fontWeight={700}
              >
                {item.value}
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
                sx={{
                  minWidth: 48,
                  textAlign: 'right',
                }}
              >
                {total > 0
                  ? formatDistributionPercentage(
                      item.value,
                      total
                    )
                  : 'N/A'}
              </Typography>
            </Stack>
          ))}
        </Stack>
      </Stack>

      {total === 0 && (
        <Typography
          variant="body2"
          color="text.secondary"
        >
          No leave applications in this period.
        </Typography>
      )}

      <Typography
        variant="caption"
        color="text.secondary"
      >
        Distribution by application status, not approved
        leave days.
      </Typography>
    </Stack>
  );
}