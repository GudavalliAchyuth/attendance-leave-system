import { useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Divider,
  IconButton,
  InputAdornment,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  LockOutlined,
  VisibilityOutlined,
  VisibilityOffOutlined,
  CheckCircleOutlined,
  RadioButtonUnchecked,
  SecurityOutlined,
} from '@mui/icons-material';

import PageHeader
  from '@/components/common/PageHeader';

import ConfirmDialog
  from '@/components/common/ConfirmDialog';

import authService
  from '@/services/authService';

import { getErrorMessage } from '@/api/apiClient';

const INITIAL_FORM = {
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
};

function PasswordField({
  label,
  value,
  onChange,
  error,
  disabled,
  autoComplete,
}) {
  const [visible, setVisible] =
    useState(false);

  return (
    <TextField
      label={label}
      type={visible ? 'text' : 'password'}
      value={value}
      required
      fullWidth
      disabled={disabled}
      autoComplete={autoComplete}
      error={Boolean(error)}
      helperText={error}
      onChange={(event) =>
        onChange(event.target.value)
      }
      slotProps={{
        input: {
          startAdornment: (
            <InputAdornment position="start">
              <LockOutlined fontSize="small" />
            </InputAdornment>
          ),
          endAdornment: (
            <InputAdornment position="end">
              <IconButton
                edge="end"
                disabled={disabled}
                aria-label={
                  visible
                    ? `Hide ${label}`
                    : `Show ${label}`
                }
                onClick={() =>
                  setVisible((previous) => !previous)
                }
              >
                {visible
                  ? <VisibilityOffOutlined />
                  : <VisibilityOutlined />}
              </IconButton>
            </InputAdornment>
          ),
        },
      }}
    />
  );
}

function PasswordRequirement({
  satisfied,
  label,
}) {
  return (
    <Stack
      direction="row"
      spacing={1}
      alignItems="center"
    >
      {satisfied ? (
        <CheckCircleOutlined
          color="success"
          fontSize="small"
        />
      ) : (
        <RadioButtonUnchecked
          color="disabled"
          fontSize="small"
        />
      )}

      <Typography
        variant="body2"
        color={
          satisfied
            ? 'success.main'
            : 'text.secondary'
        }
      >
        {label}
      </Typography>
    </Stack>
  );
}

export default function ChangePasswordPage() {
  const navigate = useNavigate();

  const [form, setForm] =
    useState(INITIAL_FORM);

  const [errors, setErrors] =
    useState({});

  const [serverError, setServerError] =
    useState('');

  const [saving, setSaving] =
    useState(false);

  const [confirmOpen, setConfirmOpen] =
    useState(false);

  const submitLock = useRef(false);

  const passwordLength =
    Array.from(form.newPassword).length;

  const passwordBytes =
    new TextEncoder()
      .encode(form.newPassword).length;

  const requirements = [
    {
      label: 'At least 12 characters',
      satisfied: passwordLength >= 12,
    },
    {
      label: 'Maximum 72 UTF-8 bytes',
      satisfied:
        passwordBytes > 0 &&
        passwordBytes <= 72,
    },
    {
      label: 'Password is not blank',
      satisfied:
        Boolean(form.newPassword.trim()),
    },
    {
      label: 'Different from current password',
      satisfied:
        Boolean(form.currentPassword) &&
        Boolean(form.newPassword) &&
        form.newPassword !== form.currentPassword,
    },
    {
      label: 'New passwords match',
      satisfied:
        Boolean(form.newPassword) &&
        form.newPassword === form.confirmPassword,
    },
  ];

  function updateField(key, value) {
    setForm((previous) => ({
      ...previous,
      [key]: value,
    }));

    setErrors((previous) => ({
      ...previous,
      [key]: undefined,
    }));

    setServerError('');
  }

  function validate() {
    const nextErrors = {};

    if (!form.currentPassword.trim()) {
      nextErrors.currentPassword =
        'Current password is required.';
    }

    if (!form.newPassword.trim()) {
      nextErrors.newPassword =
        'New password is required.';
    } else if (passwordLength < 12) {
      nextErrors.newPassword =
        'Password must contain at least 12 characters.';
    } else if (passwordBytes > 72) {
      nextErrors.newPassword =
        'Password cannot exceed 72 UTF-8 bytes.';
    } else if (
      form.newPassword === form.currentPassword
    ) {
      nextErrors.newPassword =
        'New password must differ from current password.';
    }

    if (!form.confirmPassword) {
      nextErrors.confirmPassword =
        'Confirm your new password.';
    } else if (
      form.confirmPassword !== form.newPassword
    ) {
      nextErrors.confirmPassword =
        'Passwords do not match.';
    }

    setErrors(nextErrors);

    return Object.keys(nextErrors).length === 0;
  }

  function handleSubmit(event) {
    event.preventDefault();

    if (saving || !validate()) return;

    setServerError('');
    setConfirmOpen(true);
  }

  async function handleChangePassword() {
    if (submitLock.current) return;

    if (!validate()) {
      setConfirmOpen(false);
      return;
    }

    submitLock.current = true;
    setSaving(true);
    setServerError('');

    try {
      await authService.changePassword(
        form.currentPassword,
        form.newPassword,
        form.confirmPassword
      );

      setForm(INITIAL_FORM);
      setConfirmOpen(false);

      navigate('/login', {
        replace: true,
        state: {
          message:
            'Password changed successfully. Please sign in using your new password.',
        },
      });
    } catch (requestError) {
      setServerError(
        getErrorMessage(requestError)
      );
    } finally {
      submitLock.current = false;
      setSaving(false);
    }
  }

  function clearForm() {
    setForm(INITIAL_FORM);
    setErrors({});
    setServerError('');
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Change Password"
        description="Update your account password securely."
      />

      <Alert severity="info">
        After changing your password, you will
        need to sign in again using your new
        password.
      </Alert>

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            lg: 'minmax(0, 1.3fr) minmax(0, 1fr)',
          },
          gap: 3,
          alignItems: 'start',
        }}
      >
        <Card>
          <CardContent
            sx={{ p: { xs: 2, sm: 3 } }}
          >
            <form
              onSubmit={handleSubmit}
              noValidate
            >
              <Stack spacing={3}>
                <Stack
                  direction="row"
                  spacing={2}
                  alignItems="center"
                >
                  <LockOutlined color="primary" />

                  <Typography
                    variant="h6"
                    fontWeight={700}
                  >
                    Update Password
                  </Typography>
                </Stack>

                <Divider />

                {serverError && !confirmOpen && (
                  <Alert severity="error">
                    {serverError}
                  </Alert>
                )}

                <PasswordField
                  label="Current Password"
                  value={form.currentPassword}
                  error={errors.currentPassword}
                  disabled={saving}
                  autoComplete="current-password"
                  onChange={(value) =>
                    updateField(
                      'currentPassword',
                      value
                    )
                  }
                />

                <PasswordField
                  label="New Password"
                  value={form.newPassword}
                  error={errors.newPassword}
                  disabled={saving}
                  autoComplete="new-password"
                  onChange={(value) =>
                    updateField(
                      'newPassword',
                      value
                    )
                  }
                />

                <PasswordField
                  label="Confirm New Password"
                  value={form.confirmPassword}
                  error={errors.confirmPassword}
                  disabled={saving}
                  autoComplete="new-password"
                  onChange={(value) =>
                    updateField(
                      'confirmPassword',
                      value
                    )
                  }
                />

                <Divider />

                <Stack
                  direction={{
                    xs: 'column',
                    sm: 'row',
                  }}
                  spacing={2}
                  justifyContent="flex-end"
                >
                  <Button
                    variant="outlined"
                    disabled={saving}
                    onClick={clearForm}
                  >
                    Clear
                  </Button>

                  <Button
                    type="submit"
                    variant="contained"
                    disabled={saving}
                    startIcon={
                      saving
                        ? <CircularProgress size={18} />
                        : <LockOutlined />
                    }
                  >
                    {saving
                      ? 'Updating...'
                      : 'Change Password'}
                  </Button>
                </Stack>
              </Stack>
            </form>
          </CardContent>
        </Card>

        <Stack spacing={3}>
          <Card>
            <CardContent>
              <Stack spacing={2}>
                <Typography
                  variant="h6"
                  fontWeight={600}
                >
                  Password Requirements
                </Typography>

                <Divider />

                {requirements.map((requirement) => (
                  <PasswordRequirement
                    key={requirement.label}
                    {...requirement}
                  />
                ))}
              </Stack>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Stack spacing={2}>
                <Stack
                  direction="row"
                  spacing={1}
                  alignItems="center"
                >
                  <SecurityOutlined color="primary" />

                  <Typography
                    variant="h6"
                    fontWeight={600}
                  >
                    Security Recommendations
                  </Typography>
                </Stack>

                <Divider />

                <Typography
                  variant="body2"
                  color="text.secondary"
                  component="div"
                >
                  <ul style={{ paddingLeft: 20 }}>
                    <li>
                      Use a unique password for this account.
                    </li>
                    <li>
                      Avoid names and easily guessed information.
                    </li>
                    <li>
                      Consider using a password manager.
                    </li>
                    <li>
                      Never share your password with others.
                    </li>
                  </ul>
                </Typography>
              </Stack>
            </CardContent>
          </Card>
        </Stack>
      </Box>

      <ConfirmDialog
        open={confirmOpen}
        title="Confirm Password Change"
        message="Changing your password will end your current session. You will need to sign in again using your new password."
        confirmLabel="Change Password"
        confirmColor="primary"
        loading={saving}
        error={serverError}
        onConfirm={handleChangePassword}
        onClose={() => {
          if (!saving) {
            setConfirmOpen(false);
          }
        }}
      />
    </Stack>
  );
}