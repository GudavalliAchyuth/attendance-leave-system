import {
  Box,
  Button,
  Stack,
  Typography,
  CircularProgress,
} from '@mui/material';

import {
  ErrorOutlined,
  RefreshOutlined,
} from '@mui/icons-material';

export default function ErrorState({
  title = 'Unable to Load Data',
  message = 'Something went wrong. Please try again.',
  onRetry,
  loading = false,
  minHeight = 240,
}) {
  return (
    <Box
      role="alert"
      sx={{
        minHeight,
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
        textAlign="center"
        sx={{ maxWidth: 480 }}
      >
        <ErrorOutlined
          color="error"
          sx={{ fontSize: 56 }}
        />

        <Typography
          variant="h6"
          fontWeight={600}
        >
          {title}
        </Typography>

        <Typography
          variant="body2"
          color="text.secondary"
          sx={{ overflowWrap: 'anywhere' }}
        >
          {message}
        </Typography>

        {typeof onRetry === 'function' && (
          <Button
            variant="outlined"
            disabled={loading}
            onClick={onRetry}
            startIcon={
              loading
                ? <CircularProgress size={16} />
                : <RefreshOutlined />
            }
          >
            {loading ? 'Retrying...' : 'Try Again'}
          </Button>
        )}
      </Stack>
    </Box>
  );
}