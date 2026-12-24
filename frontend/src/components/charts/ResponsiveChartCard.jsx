import {
  Box,
  Card,
  CardContent,
  Stack,
  Typography,
} from '@mui/material';

import { ResponsiveContainer } from 'recharts';

export default function ResponsiveChartCard({
  title,
  description,
  children,
  hasData = true,
  height = 260,
}) {
  return (
    <Card sx={{ minWidth: 0, width: '100%', maxWidth: '100%' }}>
      <CardContent sx={{ minWidth: 0, p: { xs: 1.5, sm: 2 } }}>
        <Stack spacing={0.5}>
          <Typography variant="h6" component="h2" fontWeight={600}>
            {title}
          </Typography>

          {description && (
            <Typography variant="body2" color="text.secondary">
              {description}
            </Typography>
          )}
        </Stack>

        <Box
          sx={{
            width: '100%',
            minWidth: 0,
            height: hasData ? height : 120,
            color: 'text.primary',
            mt: 2,
            '& .recharts-cartesian-axis-tick-value': {
              fill: 'text.secondary',
            },
            '& .recharts-legend-item-text': {
              color: 'text.primary !important',
            },
          }}
        >
          {hasData ? (
            <ResponsiveContainer
              width="100%"
              height="100%"
              minWidth={0}
            >
              {children}
            </ResponsiveContainer>
          ) : (
            <Stack
              alignItems="center"
              justifyContent="center"
              spacing={1}
              sx={{ height: '100%' }}
            >
              <Typography fontWeight={500} color="text.secondary">
                No attendance data available
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
                textAlign="center"
              >
                Analytics will appear when eligible records are available.
              </Typography>
            </Stack>
          )}
        </Box>
      </CardContent>
    </Card>
  );
}