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

const RESEND_SECONDS = 60;
const LINK_SECONDS = 15 * 60;

function remaining(start, now) {
  const elapsed = Math.max(0, Math.floor((now - start) / 1000));
  return {
    resend: Math.max(0, RESEND_SECONDS - elapsed),
    expiry: Math.max(0, LINK_SECONDS - elapsed),
  };
}

function clockLabel(seconds) {
  return [Math.floor(seconds / 60), seconds % 60]
    .map((part) => String(part).padStart(2, '0')).join(':');
}

function ResetLinkNotice({ request, onChangeEmail }) {
  const [time, setTime] = useState(() => remaining(request.start, request.start));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [start, setStart] = useState(request.start);

  useEffect(() => {
    function update() {
      const left = remaining(start, Date.now());
      setTime(left);
      if (!left.expiry) window.clearInterval(interval);
    }
    const interval = window.setInterval(update, 1000);
    document.addEventListener('visibilitychange', update);
    return () => {
      window.clearInterval(interval);
      document.removeEventListener('visibilitychange', update);
    };
  }, [start]);

  async function resend() {
    if (busy || time.resend) return;
    setBusy(true);
    setError('');
    try {
      await authService.forgotPassword(request.email);
      const next = Date.now();
      setStart(next);
      setTime(remaining(next, next));
    } catch (reason) {
      setError(getErrorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack spacing={2}>
      <Alert severity={time.expiry ? 'info' : 'warning'} role="status">
        {!time.expiry
          ? 'The 15-minute window has ended. Request a new link below.'
          : start === request.start
            ? 'If your account is eligible, look for a reset email in your inbox or spam folder.'
            : 'Request received. If eligible, use the button in the newest email.'}
      </Alert>
      {time.expiry > 0 && (
        <Box textAlign="center">
          <Typography variant="body2" color="text.secondary">Estimated time left</Typography>
          <Typography variant="h5" role="timer" sx={{ fontVariantNumeric: 'tabular-nums' }}>
            {clockLabel(time.expiry)}
          </Typography>
        </Box>
      )}
      {error && <Alert severity="error">{error}</Alert>}
      <Button variant="contained" size="large" fullWidth onClick={resend}
        disabled={busy || time.resend > 0}>
        {busy ? 'Requesting…' : time.resend
          ? 'Resend link in ' + clockLabel(time.resend)
          : 'Resend reset link'}
      </Button>
      <Button disabled={busy} onClick={onChangeEmail}>Use a different email</Button>
    </Stack>
  );
}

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

  const [request, setRequest] = useState(null);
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
        const email = values.email.trim();
        await authService.forgotPassword(email);
        setRequest({ email, start: Date.now() });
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
                  : request ? 'Check your email' : 'Forgot password?'}
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
                sx={{ mt: 1 }}
              >
                {isReset
                  ? 'Create a new secure password.'
                  : request
                    ? 'Use the Reset password button within 15 minutes. Each link works once.'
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

            {!isReset && request && (
              <ResetLinkNotice request={request} onChangeEmail={() => setRequest(null)} />
            )}

            {!invalidToken && !successMessage && (isReset || !request) && (
              <Box
                component="form"
                onSubmit={(event) => handleSubmit(onSubmit)(event)}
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
