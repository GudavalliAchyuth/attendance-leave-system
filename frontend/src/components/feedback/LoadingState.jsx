import {
  Box,
  CircularProgress,
  LinearProgress,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material';

export default function LoadingState({
  message = 'Loading, please wait...',
  variant = 'spinner',
  fullScreen = false,
  minHeight = 240,
  rows = 5,
  size = 40,
}) {
  if (variant === 'linear') {
    return (
      <Stack
        spacing={1.5}
        role="status"
        aria-live="polite"
        aria-busy="true"
      >
        <LinearProgress
          aria-label={message}
        />

        <Typography
          variant="body2"
          color="text.secondary"
        >
          {message}
        </Typography>
      </Stack>
    );
  }

  if (variant === 'skeleton') {
    return (
      <Stack
        spacing={2}
        role="status"
        aria-live="polite"
        aria-busy="true"
        aria-label={message}
      >
        <Skeleton
          variant="text"
          width="35%"
          height={40}
        />

        {Array.from(
          { length: rows },
          (_, index) => (
            <Skeleton
              key={index}
              variant="rounded"
              height={48}
              animation="wave"
            />
          )
        )}

        <Typography
          variant="caption"
          color="text.secondary"
        >
          {message}
        </Typography>
      </Stack>
    );
  }

  return (
    <Box
      role="status"
      aria-live="polite"
      aria-busy="true"
      sx={{
        minHeight: fullScreen
          ? '100dvh'
          : minHeight,

        width: '100%',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        p: 3,
      }}
    >
      <Stack
        spacing={2}
        alignItems="center"
      >
        <CircularProgress
          size={size}
          thickness={4}
          aria-label={message}
        />

        <Typography
          variant="body2"
          color="text.secondary"
          textAlign="center"
        >
          {message}
        </Typography>
      </Stack>
    </Box>
  );
}