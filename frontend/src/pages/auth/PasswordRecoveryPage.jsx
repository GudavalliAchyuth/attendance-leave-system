import { useEffect, useState } from 'react';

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
} from '@mui/icons-material';

import {
  Link as RouterLink,
} from 'react-router-dom';

import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';

import authService from '@/services/authService';
import { getErrorMessage } from '@/api/apiClient';

const forgotSchema = z.object({
  email: z
    .string()
    .trim()
    .email('Enter a valid email address')
    .max(255),
});

const resetSchema = z
  .object({
    newPassword: z
      .string()
      .refine(
        (value) => [...value].length >= 12,
        'Password must contain at least 12 characters'
      )
      .refine(
        (value) =>
          new TextEncoder().encode(value).length <= 72,
        'Password must not exceed 72 UTF-8 bytes'
      ),

    confirmPassword: z
      .string()
      .min(1, 'Confirm your password'),
  })
  .refine(
    (values) =>
      values.newPassword === values.confirmPassword,
    {
      message: 'Passwords do not match',
      path: ['confirmPassword'],
    }
  );

export default function PasswordRecoveryPage({
  mode = 'forgot',
}) {
  const isReset = mode === 'reset';
  const [token, setToken] = useState(() => {
    if (!isReset) return '';
    const url = new URL(window.location.href);
    const value = new URLSearchParams(url.hash.slice(1)).get('token')
      ?? url.searchParams.get('token') ?? '';
    return /^[A-Za-z0-9_-]{43}([.][A-Za-z0-9_-]{43})?$/.test(value) ? value : '';
  });

  useEffect(() => {
    if (isReset && (window.location.hash || window.location.search)) {
      window.history.replaceState(window.history.state, '', window.location.pathname);
    }
  }, [isReset]);

  const [serverError, setServerError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(
      isReset ? resetSchema : forgotSchema
    ),
    defaultValues: {
      email: '',
      newPassword: '',
      confirmPassword: '',
    },
  });

  async function onSubmit(values) {
    setServerError('');
    setSuccessMessage('');

    try {
      if (isReset) {
        if (!token) {
          setServerError(
            'Invalid or missing password reset token.'
          );
          return;
        }

        await authService.resetPassword(
          token,
          values.newPassword,
          values.confirmPassword
        );

        setToken('');
        setSuccessMessage(
          'Password reset successfully. Please sign in.'
        );
      } else {
        await authService.forgotPassword(values.email);

        setSuccessMessage(
          'If your account is eligible, check your inbox and spam folder. Use the latest link within 15 minutes. Wait at least 60 seconds before requesting another.'
        );
      }

      reset();
    } catch (error) {
      if (isReset && error.response?.status === 401) {
        setToken('');
        return;
      }
      setServerError(getErrorMessage(error));
    }
  }

  const invalidToken = isReset && !token && !successMessage;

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
                size={110}
                sx={{
                  mx: 'auto',
                  mb: 2,
                }}
              />

              <Typography variant="h5" fontWeight={700}>
                {isReset
                  ? 'Reset password'
                  : 'Forgot password?'}
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
                sx={{ mt: 1 }}
              >
                {isReset
                  ? 'Create a new secure password.'
                  : 'Enter your registered email. For first sign-in, use your temporary password or contact your administrator.'}
              </Typography>
            </Box>

            {serverError && (
              <Alert severity="error">
                {serverError}
              </Alert>
            )}

            {invalidToken && (
              <Alert severity="error">
                This reset link is invalid, expired or already used. Please request a new one.
              </Alert>
            )}

            {successMessage && (
              <Alert severity="success">
                {successMessage}
              </Alert>
            )}

            {!invalidToken && !successMessage && (
              <Box
                component="form"
                onSubmit={handleSubmit(onSubmit)}
                noValidate
              >
                <Stack spacing={2.5}>
                  {isReset ? (
                    <>
                      <TextField
                        label="New password"
                        type={
                          showPassword ? 'text' : 'password'
                        }
                        autoComplete="new-password"
                        fullWidth
                        disabled={isSubmitting}
                        error={Boolean(errors.newPassword)}
                        helperText={
                          errors.newPassword?.message ||
                          'Minimum 12 characters'
                        }
                        {...register('newPassword')}
                        slotProps={{
                          input: {
                            endAdornment: (
                              <InputAdornment position="end">
                                <IconButton
                                  aria-label={
                                    showPassword
                                      ? 'Hide password'
                                      : 'Show password'
                                  }
                                  onClick={() =>
                                    setShowPassword(
                                      !showPassword
                                    )
                                  }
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

                      <TextField
                        label="Confirm password"
                        type={
                          showPassword ? 'text' : 'password'
                        }
                        autoComplete="new-password"
                        fullWidth
                        disabled={isSubmitting}
                        error={Boolean(
                          errors.confirmPassword
                        )}
                        helperText={
                          errors.confirmPassword?.message
                        }
                        {...register('confirmPassword')}
                      />
                    </>
                  ) : (
                    <TextField
                      label="Registered email address"
                      type="email"
                      autoComplete="email"
                      fullWidth
                      autoFocus
                      disabled={isSubmitting}
                      error={Boolean(errors.email)}
                      helperText={errors.email?.message}
                      {...register('email')}
                    />
                  )}

                  <Button
                    type="submit"
                    variant="contained"
                    size="large"
                    fullWidth
                    disabled={isSubmitting}
                  >
                    {isSubmitting ? (
                      <CircularProgress
                        size={24}
                        color="inherit"
                      />
                    ) : isReset ? (
                      'Reset password'
                    ) : (
                      'Send reset link'
                    )}
                  </Button>
                </Stack>
              </Box>
            )}

            {invalidToken && (
              <Button
                component={RouterLink}
                to="/forgot-password"
                variant="outlined"
                fullWidth
              >
                Request new reset link
              </Button>
            )}

            <Link
              component={RouterLink}
              to="/login"
              textAlign="center"
              underline="hover"
            >
              Back to sign in
            </Link>
          </Stack>
        </CardContent>
      </Card>
    </Box>
  );
}
