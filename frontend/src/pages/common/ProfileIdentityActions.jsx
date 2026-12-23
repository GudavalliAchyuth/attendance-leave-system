import { useState } from 'react';

import {
  Alert,
  Button,
  Card,
  CardContent,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import { useNavigate } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import accountService from '@/services/accountService';
import { getErrorMessage } from '@/api/apiClient';

export default function ProfileIdentityActions() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('');
  const [value, setValue] = useState('');
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  function open(next) {
    setMode(next);
    setValue('');
    setPassword('');
    setCode('');
    setSent(false);
    setError('');
  }

  function close() {
    if (!busy) {
      open('');
    }
  }

  async function submit(event) {
    event.preventDefault();

    if (busy) return;

    setBusy(true);
    setError('');

    try {
      if (mode === 'username') {
        await accountService.changeUsername({
          username: value.trim(),
          currentPassword: password,
        });
      } else if (!sent) {
        await accountService.requestEmailChange({
          email: value.trim(),
          currentPassword: password,
        });

        setPassword('');
        setSent(true);
        return;
      } else {
        await accountService.verifyEmailChange({
          email: value.trim(),
          code,
        });
      }

      setPassword('');
      setCode('');

      try {
        await logout();
      } finally {
        navigate('/login', { replace: true });
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Typography variant="h6">
            Account identity
          </Typography>

          <Typography color="text.secondary">
            Manage your username and email address.
            Sensitive changes require confirmation.
            Sign in again after a successful change.
          </Typography>

          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={1}
          >
            <Button
              variant="outlined"
              onClick={() => open('username')}
            >
              Change username
            </Button>

            <Button
              variant="outlined"
              onClick={() => open('email')}
            >
              Change email
            </Button>
          </Stack>

          <Dialog
            open={Boolean(mode)}
            onClose={close}
            fullWidth
            maxWidth="sm"
          >
            <form onSubmit={submit}>
              <DialogTitle>
                {mode === 'username'
                  ? 'Change username'
                  : 'Change email'}
              </DialogTitle>

              <DialogContent>
                <Stack spacing={2} sx={{ pt: 1 }}>
                  {error && (
                    <Alert severity="error">
                      {error}
                    </Alert>
                  )}

                  <TextField
                    required
                    fullWidth
                    label={
                      mode === 'username'
                        ? 'New username'
                        : 'New email'
                    }
                    type={mode === 'email' ? 'email' : 'text'}
                    value={value}
                    disabled={busy || sent}
                    onChange={(e) => setValue(e.target.value)}
                    slotProps={{
                      htmlInput: {
                        maxLength: mode === 'username' ? 100 : 255,
                        ...(mode === 'username'
                          ? {
                              minLength: 3,
                              pattern: '[A-Za-z0-9_.\\-]+',
                            }
                          : {}),
                      },
                    }}
                  />

                  {!sent && (
                    <TextField
                      required
                      fullWidth
                      label="Current password"
                      type="password"
                      autoComplete="current-password"
                      value={password}
                      disabled={busy}
                      onChange={(e) => setPassword(e.target.value)}
                    />
                  )}

                  {sent && (
                    <>
                      <Alert severity="info">
                        Enter the verification code sent to your
                        new email address. The code expires
                        after five minutes. Cancel and start
                        again if you need a new code.
                      </Alert>

                      <TextField
                        required
                        fullWidth
                        label="Verification code"
                        autoComplete="one-time-code"
                        value={code}
                        disabled={busy}
                        onChange={(e) =>
                          setCode(
                            e.target.value
                              .replace(/[^0-9]/g, '')
                              .slice(0, 6)
                          )
                        }
                        slotProps={{
                          htmlInput: {
                            inputMode: 'numeric',
                            pattern: '[0-9]{6}',
                            maxLength: 6,
                          },
                        }}
                      />
                    </>
                  )}
                </Stack>
              </DialogContent>

              <DialogActions>
                <Button onClick={close} disabled={busy}>
                  Cancel
                </Button>

                <Button
                  type="submit"
                  variant="contained"
                  disabled={
                    busy ||
                    !value.trim() ||
                    (sent ? code.length !== 6 : !password)
                  }
                >
                  {busy
                    ? 'Please wait...'
                    : mode === 'email' && !sent
                      ? 'Send code'
                      : 'Confirm change'}
                </Button>
              </DialogActions>
            </form>
          </Dialog>
        </Stack>
      </CardContent>
    </Card>
  );
}