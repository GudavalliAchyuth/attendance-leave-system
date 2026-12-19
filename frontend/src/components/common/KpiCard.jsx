import {
  Box,
  Card,
  CardContent,
  Stack,
  Typography,
  Skeleton,
} from '@mui/material';

import { alpha } from '@mui/material/styles';

export default function KpiCard({
  title,
  value,
  subtitle,
  icon: Icon,
  color = '#2563eb',
  loading = false,
}) {
  return (
    <Card sx={{ height: '100%' }}>
      <CardContent sx={{ p: 2.5 }}>
        <Stack
          direction="row"
          justifyContent="space-between"
          alignItems="flex-start"
          spacing={2}
        >
          <Box sx={{ minWidth: 0 }}>
            <Typography
              variant="body2"
              color="text.secondary"
              fontWeight={500}
            >
              {title}
            </Typography>

            {loading ? (
              <Skeleton
                variant="text"
                width={90}
                height={48}
              />
            ) : (
              <Typography
                variant="h4"
                fontWeight={700}
                sx={{
                  mt: 1,
                  overflowWrap: 'anywhere',
                }}
              >
                {value ?? '—'}
              </Typography>
            )}

            {subtitle && (
              <Typography
                variant="caption"
                color="text.secondary"
                sx={{
                  display: 'block',
                  mt: 1,
                }}
              >
                {subtitle}
              </Typography>
            )}
          </Box>

          {Icon && (
            <Box
              sx={{
                width: 48,
                height: 48,
                borderRadius: 2,
                flexShrink: 0,
                display: 'grid',
                placeItems: 'center',
                color,
                backgroundColor: alpha(color, 0.12),
              }}
            >
              <Icon />
            </Box>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
}