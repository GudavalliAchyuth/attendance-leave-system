import { Component } from 'react';

import {
  Box,
  Button,
  Card,
  CardContent,
  Stack,
  Typography,
} from '@mui/material';

import {
  ErrorOutlined,
  RefreshOutlined,
  HomeOutlined,
} from '@mui/icons-material';

export default class ErrorBoundary extends Component {
  constructor(props) {
    super(props);

    this.state = {
      hasError: false,
    };
  }

  static getDerivedStateFromError() {
    return {
      hasError: true,
    };
  }

  componentDidCatch(error, errorInfo) {
    if (import.meta.env.DEV) {
      console.error(
        'Application rendering error:',
        error,
        errorInfo.componentStack
      );
    }
  }

  handleReload = () => {
    window.location.reload();
  };

  handleGoHome = () => {
    window.location.replace('/');
  };

  render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    return (
      <Box
        role="alert"
        sx={{
          minHeight: '100dvh',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          bgcolor: 'background.default',
          p: 3,
        }}
      >
        <Card
          sx={{
            width: '100%',
            maxWidth: 520,
          }}
        >
          <CardContent
            sx={{
              p: { xs: 3, sm: 5 },
            }}
          >
            <Stack
              spacing={3}
              alignItems="center"
              textAlign="center"
            >
              <ErrorOutlined
                color="error"
                sx={{ fontSize: 72 }}
              />

              <Typography
                variant="h5"
                fontWeight={700}
              >
                Something Went Wrong
              </Typography>

              <Typography
                variant="body1"
                color="text.secondary"
              >
                The application encountered an
                unexpected error. Please reload
                the page and try again.
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                If the problem continues,
                contact your administrator.
              </Typography>

              <Stack
                direction={{
                  xs: 'column',
                  sm: 'row',
                }}
                spacing={2}
                sx={{ width: '100%' }}
              >
                <Button
                  fullWidth
                  variant="contained"
                  startIcon={<RefreshOutlined />}
                  onClick={this.handleReload}
                >
                  Reload Page
                </Button>

                <Button
                  fullWidth
                  variant="outlined"
                  startIcon={<HomeOutlined />}
                  onClick={this.handleGoHome}
                >
                  Go to Home
                </Button>
              </Stack>
            </Stack>
          </CardContent>
        </Card>
      </Box>
    );
  }
}