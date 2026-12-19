import { useState } from 'react';

import AcademyLogo from '@/components/common/AcademyLogo';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  IconButton,
  InputAdornment,
  Link,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  Visibility,
  VisibilityOff,
  PersonOutlined,
  LockOutlined,
} from '@mui/icons-material';

import {
  Link as RouterLink,
  Navigate,
  useNavigate,
} from 'react-router-dom';

import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';

import { useAuth } from '@/context/AuthContext';
import { getErrorMessage } from '@/api/apiClient';

const loginSchema = z.object({
  identifier: z
    .string()
    .trim()
    .min(1, 'Username or email is required')
    .max(255, 'Username or email is too long'),

  password: z
    .string()
    .min(1, 'Password is required')
    .max(128, 'Password is too long'),
});

function dashboardPath(role) {
  const paths = {
    ADMIN: '/admin/dashboard',
    TRAINER: '/trainer/dashboard',
    LEARNER: '/learner/dashboard',
  };

  return paths[role] || '/login';
}

export default function LoginPage() {
  const navigate = useNavigate();

  const {
    login,
    authenticated,
    user,
    initializing,
  } = useAuth();

  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      identifier: '',
      password: '',
    },
  });

  async function onSubmit(values) {
    setServerError('');

    try {
      const loggedInUser = await login(
        values.identifier,
        values.password
      );

      navigate(dashboardPath(loggedInUser.role), {
        replace: true,
      });
    } catch (error) {
      setServerError(getErrorMessage(error));
    }
  }

  if (initializing) {
    return (
      <Box
        sx={{
          minHeight: '100vh',
          display: 'grid',
          placeItems: 'center',
        }}
      >
        <CircularProgress />
      </Box>
    );
  }

  if (authenticated && user) {
    return (
      <Navigate
        to={dashboardPath(user.role)}
        replace
      />
    );
  }

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background:
          'linear-gradient(135deg, #0f172a, #1e3a8a)',
        p: 2,
      }}
    >
      <Card
        sx={{
          width: '100%',
          maxWidth: 460,
          borderRadius: 4,
          boxShadow: 12,
        }}
      >
        <CardContent sx={{ p: { xs: 3, sm: 5 } }}>
          <Stack spacing={3}>
            <Box textAlign="center">
              <AcademyLogo
                size={120}
                sx={{ mx: 'auto', mb: 2 }}
              />

              <Typography variant="h5" fontWeight={700}>
                Calibo AI Academy
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
                sx={{ mt: 1 }}
              >
                Attendance and Leave Tracking System
              </Typography>
            </Box>

            <Box>
              <Typography variant="h6" fontWeight={600}>
                Welcome back
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                Sign in to access your dashboard.
              </Typography>
            </Box>

            {serverError && (
              <Alert severity="error">
                {serverError}
              </Alert>
            )}

            <Box
              component="form"
              onSubmit={handleSubmit(onSubmit)}
              noValidate
            >
              <Stack spacing={2.5}>
                <TextField
                  label="Username or email"
                  fullWidth
                  autoComplete="username"
                  autoFocus
                  disabled={isSubmitting}
                  error={Boolean(errors.identifier)}
                  helperText={errors.identifier?.message}
                  {...register('identifier')}
                  slotProps={{
                    input: {
                      startAdornment: (
                        <InputAdornment position="start">
                          <PersonOutlined />
                        </InputAdornment>
                      ),
                    },
                  }}
                />

                <TextField
                  label="Password"
                  fullWidth
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  disabled={isSubmitting}
                  error={Boolean(errors.password)}
                  helperText={errors.password?.message}
                  {...register('password')}
                  slotProps={{
                    input: {
                      startAdornment: (
                        <InputAdornment position="start">
                          <LockOutlined />
                        </InputAdornment>
                      ),
                      endAdornment: (
                        <InputAdornment position="end">
                          <IconButton
                            aria-label={
                              showPassword
                                ? 'Hide password'
                                : 'Show password'
                            }
                            onClick={() =>
                              setShowPassword(!showPassword)
                            }
                            edge="end"
                          >
                            {showPassword
                              ? <VisibilityOff />
                              : <Visibility />}
                          </IconButton>
                        </InputAdornment>
                      ),
                    },
                  }}
                />

                <Box textAlign="right">
                  <Link
                    component={RouterLink}
                    to="/forgot-password"
                    underline="hover"
                    variant="body2"
                  >
                    Forgot password?
                  </Link>
                </Box>

                <Button
                  type="submit"
                  variant="contained"
                  size="large"
                  fullWidth
                  disabled={isSubmitting}
                  sx={{ py: 1.5, borderRadius: 2 }}
                >
                  {isSubmitting ? (
                    <CircularProgress
                      size={24}
                      color="inherit"
                    />
                  ) : (
                    'Sign in'
                  )}
                </Button>
              </Stack>
            </Box>

            <Typography
              variant="caption"
              color="text.secondary"
              textAlign="center"
            >
              Authorized access only
              <br />
              © {new Date().getFullYear()} Calibo AI Academy
            </Typography>
          </Stack>
        </CardContent>
      </Card>
    </Box>
  );
}