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
    <Card
      sx={{
        height: '100%',
        minWidth: 0,
      }}
    >
      <CardContent
        sx={{
          p: { xs: 2, sm: 2.5 },
          '&:last-child': {
            pb: { xs: 2, sm: 2.5 },
          },
        }}
      >
        <Stack spacing={1.5}>
          <Stack
            direction="row"
            justifyContent="space-between"
            alignItems="flex-start"
            spacing={1}
          >
            <Typography
              variant="body2"
              color="text.secondary"
              fontWeight={500}
              sx={{
                minWidth: 0,
                lineHeight: 1.5,
                overflowWrap: 'break-word',
              }}
            >
              {title}
            </Typography>

            {Icon && (
              <Box
                sx={{
                  width: { xs: 36, sm: 42 },
                  height: { xs: 36, sm: 42 },
                  borderRadius: 2,
                  flexShrink: 0,
                  display: 'grid',
                  placeItems: 'center',
                  color,
                  backgroundColor: alpha(color, 0.12),
                  '& svg': {
                    fontSize: { xs: 20, sm: 22 },
                  },
                }}
              >
                <Icon />
              </Box>
            )}
          </Stack>

          {loading ? (
            <Skeleton
              variant="text"
              width="60%"
              height={42}
            />
          ) : (
            <Typography
              variant="h4"
              fontWeight={700}
              sx={{
                fontSize: {
                  xs: '1.5rem',
                  sm: '1.75rem',
                  lg: '2rem',
                },
                lineHeight: 1.2,
                fontVariantNumeric: 'tabular-nums',
                overflowWrap: 'normal',
                wordBreak: 'normal',
                whiteSpace: typeof value === 'string' && value.endsWith('%') ? 'nowrap' : 'normal',
              }}
            >
              {value ?? '\u2014'}
            </Typography>
          )}

          {subtitle && (
            <Typography
              variant="caption"
              color="text.secondary"
              sx={{
                display: 'block',
                overflowWrap: 'break-word',
              }}
            >
              {subtitle}
            </Typography>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
}
