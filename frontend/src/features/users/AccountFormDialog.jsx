import { useState } from 'react';

import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  IconButton,
  InputAdornment,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  Visibility,
  VisibilityOff,
} from '@mui/icons-material';

import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';

import accountService from '@/services/accountService';
import { getErrorMessage } from '@/api/apiClient';

function createSchema(isLearner, editing) {
  return z.object({
    fullName: z.string()
      .trim()
      .min(1, 'Full name is required')
      .max(150),

    username: z.string()
      .trim()
      .min(3, 'Enter at least 3 characters')
      .max(100)
      .regex(
        /^[A-Za-z0-9_.-]+$/,
        'Username contains invalid characters'
      ),

    email: z.string()
      .trim()
      .email('Enter a valid email address')
      .max(255),

    phone: z.string()
      .trim()
      .max(20)
      .refine(
        (value) =>
          !value ||
          /^\+?[0-9][0-9 ()-]{6,19}$/.test(value),
        'Enter a valid phone number'
      ),

    code: z.string()
      .trim()
      .min(1, 'Account code is required')
      .max(50),

    additionalInfo: z.string()
      .trim()
      .max(isLearner ? 200 : 150),

    date: isLearner
      ? z.string().min(1, 'Enrollment date is required')
      : z.string(),

    password: editing
      ? z.string()
      : z.string()
          .refine(
            (value) =>
              value.trim().length > 0 &&
              [...value].length >= 12,
            'Password must contain at least 12 characters'
          )
          .refine(
            (value) =>
              new TextEncoder().encode(value).length <= 72,
            'Password cannot exceed 72 UTF-8 bytes'
          ),

    confirmPassword: z.string(),
  }).refine(
    (values) =>
      editing ||
      values.password === values.confirmPassword,
    {
      path: ['confirmPassword'],
      message: 'Passwords do not match',
    }
  );
}

function getDefaultValues(role, account) {
  const isLearner = role === 'LEARNER';

  return {
    fullName: account?.user?.fullName ?? '',
    username: account?.user?.username ?? '',
    email: account?.user?.email ?? '',
    phone: account?.user?.phone ?? '',

    code: isLearner
      ? account?.learnerCode ?? ''
      : account?.trainerCode ?? '',

    additionalInfo: isLearner
      ? account?.institution ?? ''
      : account?.specialization ?? '',

    date: isLearner
      ? account?.enrollmentDate ?? ''
      : account?.joiningDate ?? '',

    password: '',
    confirmPassword: '',
  };
}

export default function AccountFormDialog({
  role,
  account = null,
  onClose,
  onSaved,
}) {
  const isLearner = role === 'LEARNER';
  const editing = Boolean(account);

  const roleName = isLearner
    ? 'Learner'
    : 'Trainer';

  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    formState: {
      errors,
      isSubmitting,
    },
  } = useForm({
    resolver: zodResolver(
      createSchema(isLearner, editing)
    ),
    defaultValues: getDefaultValues(role, account),
  });

  function closeDialog() {
    if (!isSubmitting) {
      onClose();
    }
  }

  async function submitForm(values) {
    setError('');

    const user = {
      fullName: values.fullName,
      username: values.username,
      email: values.email,
      phone: values.phone || null,
    };

    if (!editing) {
      user.password = values.password;
    }

    const payload = isLearner
      ? {
          user,
          learnerCode: values.code.toUpperCase(),
          institution: values.additionalInfo || null,
          enrollmentDate: values.date,
        }
      : {
          user,
          trainerCode: values.code.toUpperCase(),
          specialization: values.additionalInfo || null,
          joiningDate: values.date || null,
        };

    try {
      if (editing) {
        await accountService.updateAccount(
          role,
          account.id,
          payload
        );
      } else {
        await accountService.createAccount(
          role,
          payload
        );
      }

      onSaved(
        `${roleName} ${editing ? 'updated' : 'created'} successfully.`
      );
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    }
  }

  function fieldProps(name) {
    return {
      ...register(name),
      error: Boolean(errors[name]),
      helperText: errors[name]?.message,
      disabled: isSubmitting,
      fullWidth: true,
    };
  }

  const formGrid = {
    display: 'grid',
    gridTemplateColumns: {
      xs: '1fr',
      sm: 'repeat(2, minmax(0, 1fr))',
    },
    gap: 2.5,
  };

  return (
    <Dialog
      open
      onClose={closeDialog}
      disableEscapeKeyDown={isSubmitting}
      fullWidth
      maxWidth="sm"
      aria-labelledby="account-form-title"
    >
      <Box
        component="form"
        onSubmit={handleSubmit(submitForm)}
        noValidate
      >
        <DialogTitle id="account-form-title">
          {editing ? 'Edit' : 'Create'} {roleName}
        </DialogTitle>

        <DialogContent dividers>
          <Stack spacing={3}>
            {error && (
              <Alert severity="error">
                {error}
              </Alert>
            )}

            <Typography variant="h6">
              Personal Information
            </Typography>

            <TextField
              label="Full Name"
              required
              autoComplete="name"
              {...fieldProps('fullName')}
            />

            <Box sx={formGrid}>
              <TextField
                label="Username"
                required
                autoComplete="off"
                {...fieldProps('username')}
              />

              <TextField
                label="Email Address"
                type="email"
                required
                autoComplete="email"
                {...fieldProps('email')}
              />

              <TextField
                label="Phone Number"
                type="tel"
                autoComplete="tel"
                {...fieldProps('phone')}
              />
            </Box>

            <Divider />

            <Typography variant="h6">
              {roleName} Information
            </Typography>

            <Box sx={formGrid}>
              <TextField
                label={`${roleName} Code`}
                required
                {...fieldProps('code')}
              />

              <TextField
                label={
                  isLearner
                    ? 'Enrollment Date'
                    : 'Joining Date'
                }
                type="date"
                required={isLearner}
                slotProps={{
                  inputLabel: {
                    shrink: true,
                  },
                }}
                {...fieldProps('date')}
              />
            </Box>

            <TextField
              label={
                isLearner
                  ? 'Institution'
                  : 'Specialization'
              }
              {...fieldProps('additionalInfo')}
            />

            {!editing && (
              <>
                <Divider />

                <Typography variant="h6">
                  Account Credentials
                </Typography>

                <TextField
                  label="Initial Password"
                  type={
                    showPassword
                      ? 'text'
                      : 'password'
                  }
                  required
                  autoComplete="new-password"
                  {...fieldProps('password')}
                  helperText={
                    errors.password?.message ||
                    'Minimum 12 characters and maximum 72 UTF-8 bytes.'
                  }
                  slotProps={{
                    input: {
                      endAdornment: (
                        <InputAdornment position="end">
                          <IconButton
                            type="button"
                            aria-label={
                              showPassword
                                ? 'Hide password'
                                : 'Show password'
                            }
                            onClick={() =>
                              setShowPassword(
                                (previous) => !previous
                              )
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

                <TextField
                  label="Confirm Password"
                  type={
                    showPassword
                      ? 'text'
                      : 'password'
                  }
                  required
                  autoComplete="new-password"
                  {...fieldProps('confirmPassword')}
                />

                <Alert severity="info">
                  Share the initial password securely
                  with the account owner and ask them
                  to change it after signing in.
                </Alert>
              </>
            )}
          </Stack>
        </DialogContent>

        <DialogActions
          sx={{
            px: 3,
            py: 2,
          }}
        >
          <Button
            onClick={closeDialog}
            disabled={isSubmitting}
            color="inherit"
          >
            Cancel
          </Button>

          <Button
            type="submit"
            variant="contained"
            disabled={isSubmitting}
            startIcon={
              isSubmitting
                ? (
                  <CircularProgress
                    size={18}
                    color="inherit"
                  />
                )
                : undefined
            }
          >
            {isSubmitting
              ? 'Saving...'
              : editing
                ? 'Save Changes'
                : `Create ${roleName}`}
          </Button>
        </DialogActions>
      </Box>
    </Dialog>
  );
}
