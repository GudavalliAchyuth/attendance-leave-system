import { useRef, useState } from 'react';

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
import { csrfPost, getErrorMessage } from '@/api/apiClient';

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

function passwordProblem(password, confirmation, current, code) {
  if (!password.trim() || password.includes('\0') || Array.from(password).length < 12) {
    return 'Use at least 12 characters for your new password.';
  }
  if (new TextEncoder().encode(password).length > 72) {
    return 'Your new password exceeds 72 UTF-8 bytes. Try a shorter password.';
  }
  if (password === current || password === code) {
    return 'Choose a personal password different from your sign-in details.';
  }
  return password === confirmation ? '' : 'The passwords do not match.';
}

function EmailCode({ identifier, firstLogin, code, setCode, busy }) {
  const [status, setStatus] = useState('');
  const [sending, setSending] = useState(false);
  const [cooldown, setCooldown] = useState(false);
  async function send() {
    if (sending || cooldown || !identifier.trim()) return;
    setSending(true);
    setCode('');
    try {
      await csrfPost('/auth/email/request', { identifier: identifier.trim(), firstLogin });
      setStatus('If eligible, check your inbox and spam folder. The OTP expires in 5 minutes. You can resend after 60 seconds.');
      setCooldown(true);
      setTimeout(() => setCooldown(false), 60000);
    } catch {
      setStatus('Unable to request an OTP. Try again later.');
    } finally {
      setSending(false);
    }
  }
  return (
    <Stack spacing={1.5}>
      <Button type="button" variant="outlined" disabled={busy || sending || cooldown || !identifier.trim()}
        onClick={send}>{sending ? 'Requesting…' : cooldown ? 'Check your email' : 'Send email OTP'}</Button>
      {status && <Typography variant="body2" role="status">{status}</Typography>}
      <TextField label="Email OTP" required fullWidth autoComplete="one-time-code"
        disabled={busy || sending} value={code} onChange={e => setCode(e.target.value.replace(/[^0-9]/g, '').slice(0, 6))}
        slotProps={{ htmlInput: { inputMode: 'numeric', maxLength: 6 } }} />
    </Stack>
  );
}

function EmailLogin({ onBack, onLogin }) {
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function submit(event) {
    event.preventDefault();
    if (busy || code.length !== 6) return;
    setBusy(true);
    setError('');
    try {
      await onLogin(email.trim(), code);
    } catch {
      setError('Unable to sign in. Check your latest OTP or use your password.');
      setCode('');
    } finally {
      setBusy(false);
    }
  }
  return (
    <Stack component="form" spacing={2} onSubmit={submit}>
      <Typography variant="h6">Sign in with email OTP</Typography>
      <Typography variant="body2">For enrolled learners and trainers. For first sign-in, use your temporary password.</Typography>
      {error && <Alert severity="error">{error}</Alert>}
      <TextField label="Registered email" type="email" autoComplete="email" required disabled={busy}
        value={email} onChange={e => { setEmail(e.target.value); setCode(''); }} />
      <EmailCode key={email} identifier={email} firstLogin={false} code={code} setCode={setCode} busy={busy} />
      <Button type="submit" variant="contained" disabled={busy || code.length !== 6}>Sign in</Button>
      <Button type="button" onClick={onBack} disabled={busy}>Use password instead</Button>
    </Stack>
  );
}

function FirstLoginForm({ challenge, onBack, onComplete }) {
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [show, setShow] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const pending = useRef(false);

  async function submit(event) {
    event.preventDefault();
    if (pending.current) return;
    const emailOtp = code.trim();
    if (challenge.codeRequired && !/^[0-9]{6}$/.test(emailOtp)) {
      setError('Enter the six digits from your email.');
      return;
    }
    const issue = passwordProblem(password, confirmation, challenge.password, emailOtp);
    if (issue) {
      setError(issue);
      return;
    }

    pending.current = true;
    setBusy(true);
    setShow(false);
    setError('');
    try {
      await onComplete({
        newPassword: password,
        ...(challenge.codeRequired ? { emailOtp } : {}),
      });
    } catch (failure) {
      if (failure.response?.status === 401) {
        setCode('');
        setError(challenge.codeRequired
          ? 'Check the latest email OTP. If your temporary sign-in expired, ask your administrator for a new password.'
          : 'Your temporary sign-in is invalid or expired. Ask your administrator for a new password.');
      } else if (!failure.response || failure.response.status >= 500) {
        setError('Could not confirm the change. Go back and try signing in with your new password before trying again.');
      } else {
        setError(getErrorMessage(failure));
      }
    } finally {
      pending.current = false;
      setBusy(false);
    }
  }

  return (
    <Box component="form" onSubmit={submit} noValidate>
      <Stack spacing={2}>
        <Box>
          <Typography component="h1" variant="h6" fontWeight={600}>
            Set your personal password
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
            First sign-in for <strong>{challenge.identifier}</strong>
          </Typography>
        </Box>
        <input type="hidden" name="username" autoComplete="username" value={challenge.identifier} />
        {error && <Alert severity="error">{error}</Alert>}
        {challenge.codeRequired && (
          <EmailCode identifier={challenge.identifier} firstLogin code={code} setCode={setCode} busy={busy} />
        )}
        <TextField label="New password" type={show ? 'text' : 'password'}
          required fullWidth disabled={busy} autoFocus={!challenge.codeRequired}
          autoComplete="new-password" value={password}
          onChange={e => setPassword(e.target.value)}
          helperText="At least 12 characters and no more than 72 UTF-8 bytes."
          slotProps={{ input: { endAdornment: (
            <InputAdornment position="end">
              <IconButton edge="end" type="button" disabled={busy}
                aria-label={show ? 'Hide new password' : 'Show new password'}
                onClick={() => setShow(previous => !previous)}>
                {show ? <VisibilityOff /> : <Visibility />}
              </IconButton>
            </InputAdornment>
          ) } }} />
        <TextField label="Confirm new password" type="password" required fullWidth
          autoComplete="new-password" disabled={busy} value={confirmation}
          onChange={e => setConfirmation(e.target.value)} />
        <Button type="submit" variant="contained" size="large" disabled={busy}
          sx={{ py: 1.5, borderRadius: 2 }}>
          {busy ? <CircularProgress size={24} color="inherit" aria-label="Saving password" />
            : 'Save password and sign in'}
        </Button>
        <Button type="button" disabled={busy} onClick={onBack}>Back to sign in</Button>
      </Stack>
    </Box>
  );
}

export default function LoginPage() {
  const navigate = useNavigate();

  const {
    login,
    authenticated,
    user,
    initializing,
  } = useAuth();

  const [emailMode, setEmailMode] = useState(false);
  const [challenge, setChallenge] = useState(null);
  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState('');

  const {
    register,
    reset,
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
      const detail = error.response?.data?.data;
      if (error.response?.status === 409 && detail?.code === 'PASSWORD_CHANGE_REQUIRED' &&
          typeof detail.emailOtpRequired === 'boolean') {
        setChallenge({
          identifier: values.identifier,
          password: values.password,
          codeRequired: detail.emailOtpRequired,
        });
        setShowPassword(false);
        reset();
        return;
      }
      setServerError(getErrorMessage(error));
    }
  }

  async function finishSetup(setup) {
    const account = await login(challenge.identifier, challenge.password, setup);
    setChallenge(null);
    navigate(dashboardPath(account.role), { replace: true });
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
                size={challenge ? 76 : 120}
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

            {emailMode ? (
              <EmailLogin onBack={() => setEmailMode(false)} onLogin={async (email, emailOtp) => {
                const account = await login(email, null, { emailOnly: true, emailOtp });
                navigate(dashboardPath(account.role), { replace: true });
              }} />
            ) : challenge ? (
              <FirstLoginForm challenge={challenge} onComplete={finishSetup}
                onBack={() => {
                  reset({ identifier: challenge.identifier, password: '' });
                  setChallenge(null);
                  setServerError('');
                }} />
            ) : (
              <>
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
                    <Button type="button" variant="outlined" disabled={isSubmitting}
                      onClick={() => { reset(); setServerError(''); setEmailMode(true); }}>
                      Sign in with email OTP
                    </Button>
                  </Stack>
                </Box>
              </>
            )}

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
