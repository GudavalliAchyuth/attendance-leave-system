import { useEffect, useRef, useState } from 'react';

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

function passwordProblem(password, confirmation, current) {
  if (!password.trim() || password.includes('\0') || Array.from(password).length < 12) {
    return 'Use at least 12 characters for your new password.';
  }
  if (new TextEncoder().encode(password).length > 72) {
    return 'Your new password exceeds 72 UTF-8 bytes. Try a shorter password.';
  }
  if (password === current) {
    return 'Choose a personal password different from your sign-in details.';
  }
  return password === confirmation ? '' : 'The passwords do not match.';
}

function OtpDigits({ digits, onChange, disabled }) {
  const inputs = useRef([]);
  function focus(index) {
    const target = inputs.current[Math.min(5, Math.max(0, index))];
    target?.focus();
    target?.select();
  }
  function insert(index, value) {
    const clean = value.replace(/[^0-9]/g, '').slice(0, 6);
    if (!clean && value) return;
    if (clean.length === 2 && digits[index] && clean.startsWith(digits[index])) {
      insert(index, clean.slice(-1));
      return;
    }
    const start = clean.length === 6 ? 0 : index;
    const next = [...digits];
    next.splice(start, Math.max(1, clean.length), ...(clean ? [...clean] : ['']));
    onChange(next.slice(0, 6));
    if (clean) focus(start + clean.length);
  }
  return (
    <Box role="group" aria-label="Six-digit email OTP"
      sx={{ display: 'grid', gridTemplateColumns: 'repeat(6, minmax(0, 1fr))', gap: { xs: 0.6, sm: 1 } }}>
      {digits.map((digit, i) => (
        <TextField key={i} disabled={disabled} value={digit} autoFocus={i === 0}
          inputRef={node => { inputs.current[i] = node; }}
          autoComplete={i === 0 ? 'one-time-code' : 'off'}
          slotProps={{ htmlInput: { inputMode: 'numeric', 'aria-label': 'Digit ' + (i + 1) + ' of 6',
            maxLength: 6, style: { textAlign: 'center', fontSize: 22, padding: '12px 0' } } }}
          onFocus={event => event.target.select()}
          onChange={event => insert(i, event.target.value)}
          onPaste={event => { event.preventDefault(); insert(i, event.clipboardData.getData('text')); }}
          onKeyDown={event => {
            if (event.key === 'Backspace' && !digit && i > 0) {
              event.preventDefault();
              insert(i - 1, '');
              focus(i - 1);
            } else if (['ArrowLeft', 'ArrowRight'].includes(event.key)) {
              event.preventDefault();
              focus(i + (event.key === 'ArrowLeft' ? -1 : 1));
            }
          }} />
      ))}
    </Box>
  );
}

function clockText(seconds) {
  return Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2, '0');
}

function EmailFlow({ challenge, onBack, onLogin, onVerified }) {
  const first = Boolean(challenge);
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const [lastRecipient, setLastRecipient] = useState('');
  const [digits, setDigits] = useState(Array(6).fill(''));
  const [remaining, setRemaining] = useState(0);
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [cycle, setCycle] = useState(0);
  const pending = useRef(false);
  const deadline = useRef(0);
  const identifier = (challenge?.identifier || email).trim();
  const at = identifier.indexOf('@');
  const masked = first ? challenge.maskedEmail || 'your registered inbox'
    : identifier.slice(0, Math.max(0, Math.min(2, at - 1))) + '***' + identifier.slice(at);
  const cooldown = lastRecipient === identifier.toLowerCase() ? Math.max(0, remaining - 240) : 0;
  const code = digits.join('');

  useEffect(() => {
    if (!cycle) return undefined;
    const id = setInterval(() => {
      const left = Math.max(0, Math.ceil((deadline.current - Date.now()) / 1000));
      setRemaining(left);
      if (!left) clearInterval(id);
    }, 500);
    return () => clearInterval(id);
  }, [cycle]);

  async function send(event) {
    event.preventDefault();
    if (pending.current || !identifier || cooldown) return;
    pending.current = true;
    setBusy('send');
    setError('');
    try {
      if (first) {
        await csrfPost('/auth/email/first/request', { identifier, password: challenge.password });
      } else {
        await csrfPost('/auth/email/request', { identifier, firstLogin: false });
      }
      deadline.current = Date.now() + 300000;
      setLastRecipient(identifier.toLowerCase());
      setRemaining(300);
      setDigits(Array(6).fill(''));
      setCycle(value => value + 1);
      setSent(true);
    } catch (e) {
      setError(e.response?.status === 401 && first
        ? 'Check with your administrator that your email is approved and your temporary password is valid.'
        : 'Unable to request a code. Check your connection and try again.');
    } finally {
      pending.current = false;
      setBusy('');
    }
  }

  async function verify(event) {
    event.preventDefault();
    if (pending.current || !remaining || code.length !== 6) return;
    pending.current = true;
    setBusy('verify');
    setError('');
    try {
      if (first) {
        const response = await csrfPost('/auth/email/first/verify', {
          identifier, password: challenge.password, emailOtp: code,
        });
        const token = response.data?.data?.setupToken;
        if (typeof token !== 'string' || !/^[0-9a-f]{64}$/.test(token)) throw new Error('Missing proof');
        onVerified(token);
      } else {
        await onLogin(identifier, code);
      }
    } catch (e) {
      setDigits(Array(6).fill(''));
      setCycle(value => value + 1);
      setError(e.response?.status === 401
        ? 'Code invalid or expired. Enter the latest code or request another.'
        : 'Verification could not be confirmed. Check your connection and try again.');
    } finally {
      pending.current = false;
      setBusy('');
    }
  }

  const blocked = Boolean(busy);
  return (
    <Stack component="form" spacing={2} onSubmit={sent ? verify : send}>
      <Box>
        <Typography variant="overline" color="primary" fontWeight={700}>
          {first ? 'First sign-in' : 'Email sign-in'} · Step {sent ? 2 : 1} of {first ? 3 : 2}
        </Typography>
        <Typography component="h1" variant="h6" fontWeight={700}>
          {sent ? 'Check your email' : first ? 'Verify your identity' : 'Sign in with email OTP'}
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere', mt: 0.5 }}>
          {sent ? <>If eligible, look for a six-digit code at <strong>{masked}</strong>. Check spam too.</>
            : first ? <>Request a code at <strong>{masked}</strong> before setting your password.</>
            : 'Enter your registered email. For first sign-in, use your temporary password.'}
        </Typography>
      </Box>
      {error && <Alert severity="error">{error}</Alert>}
      {!sent && !first && (
        <TextField label="Registered email" autoFocus autoComplete="email" required type="email"
          value={email} disabled={blocked} onChange={e => { setEmail(e.target.value); setError(''); }} />
      )}
      {sent && (
        <>
          <OtpDigits key={cycle} digits={digits} disabled={blocked || !remaining}
            onChange={next => { setDigits(next); setError(''); }} />
          <Typography variant="body2" textAlign="center" color={remaining ? 'text.secondary' : 'error'}
            sx={{ fontVariantNumeric: 'tabular-nums' }}>
            {remaining ? 'Code expires in ' + clockText(remaining) : 'Code expired. Request a fresh code.'}
          </Typography>
        </>
      )}
      <Button type="submit" variant="contained" size="large" sx={{ py: 1.4, borderRadius: 2 }}
        disabled={blocked || (!sent ? !identifier || cooldown > 0 : code.length !== 6 || !remaining)}>
        {busy === (sent ? 'verify' : 'send') ? <CircularProgress size={22} color="inherit" aria-label="Working" />
          : sent ? first ? 'Verify OTP' : 'Verify and sign in'
          : cooldown ? 'Send again in ' + cooldown + 's' : 'Send email OTP'}
      </Button>
      {sent && (
        <Button type="button" onClick={send} disabled={blocked || cooldown > 0}>
          {busy === 'send' ? 'Requesting…' : cooldown ? 'Resend in ' + cooldown + 's' : 'Resend OTP'}
        </Button>
      )}
      {sent && !first && (
        <Button type="button" disabled={blocked} onClick={() => {
          setSent(false);
          setError('');
          setDigits(Array(6).fill(''));

        }}>Change email</Button>
      )}
      <Button type="button" disabled={blocked} onClick={onBack}>
        {first ? 'Back to sign in' : 'Use password instead'}
      </Button>
    </Stack>
  );
}

function FirstLoginForm({ challenge, onBack, onComplete }) {
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [show, setShow] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const pending = useRef(false);

  async function submit(event) {
    event.preventDefault();
    if (pending.current) return;
    const issue = passwordProblem(password, confirmation, challenge.password);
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
        ...(challenge.codeRequired ? { setupToken: challenge.setupToken } : {}),
      });
    } catch (failure) {
      if (failure.response?.status === 401) {
        setPassword('');
        setConfirmation('');
        setError(challenge.codeRequired
          ? 'Verification expired. Go back to sign in and request a fresh code.'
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
          {challenge.codeRequired && <Typography variant="overline" color="primary" fontWeight={700}>
            First sign-in · Step 3 of 3
          </Typography>}
          <Typography component="h1" variant="h6" fontWeight={600}>
            Create your password
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
            {challenge.codeRequired ? 'Email verified. Finish within 5 minutes.' : <>First sign-in for <strong>{challenge.identifier}</strong></>}
          </Typography>
        </Box>
        <input type="hidden" name="username" autoComplete="username" value={challenge.identifier} />
        {error && <Alert severity="error">{error}</Alert>}
        <TextField label="New password" type={show ? 'text' : 'password'}
          required fullWidth disabled={busy} autoFocus
          autoComplete="new-password" value={password}
          onChange={e => setPassword(e.target.value)}
          helperText="At least 12 characters and no more than 72 UTF-8 bytes."
          slotProps={{ input: { endAdornment: (
            <InputAdornment position="end">
              <IconButton edge="end" type="button" disabled={busy}
                aria-label={show ? 'Hide both passwords' : 'Show both passwords'}
                onClick={() => setShow(previous => !previous)}>
                {show ? <Visibility /> : <VisibilityOff />}
              </IconButton>
            </InputAdornment>
          ) } }} />
        <TextField label="Confirm new password" type={show ? 'text' : 'password'} required fullWidth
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
          maskedEmail: detail.maskedEmail,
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
                size={challenge || emailMode ? 68 : 120}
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
              <EmailFlow key="returning" onBack={() => setEmailMode(false)} onLogin={async (email, emailOtp) => {
                const account = await login(email, null, { emailOnly: true, emailOtp });
                navigate(dashboardPath(account.role), { replace: true });
              }} />
            ) : challenge?.codeRequired && !challenge.setupToken ? (
              <EmailFlow key="first" challenge={challenge}
                onVerified={setupToken => setChallenge({ ...challenge, setupToken })}
                onBack={() => {
                  reset({ identifier: challenge.identifier, password: '' });
                  setChallenge(null);
                  setServerError('');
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
                                  ? <Visibility />
                                  : <VisibilityOff />}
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
