
import { useEffect, useState } from 'react';

import {
  Alert,
  Avatar,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  LinearProgress,
  Stack,
  Typography,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  TextField,
  Snackbar,
} from '@mui/material';

import {
  RefreshOutlined,
  LockOutlined,
  PersonOutlined,
  EmailOutlined,
  PhoneOutlined,
  BadgeOutlined,
  SchoolOutlined,
  SecurityOutlined,
  EditOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import dayjs from 'dayjs';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';
import accountService from '@/services/accountService';
import ProfileIdentityActions from './ProfileIdentityActions';

import { getErrorMessage } from '@/api/apiClient';

const ROLE_LABELS = {
  ADMIN: 'Administrator',
  TRAINER: 'Trainer',
  LEARNER: 'Learner',
};

function ProfileField({ label, value, icon: Icon }) {
  return (
    <Stack
      direction="row"
      alignItems="flex-start"
      spacing={2}
      sx={{
        p: 2,
        border: 1,
        borderColor: 'divider',
        borderRadius: 2,
        minWidth: 0,
      }}
    >
      {Icon && <Icon color="primary" />}

      <Box sx={{ minWidth: 0 }}>
        <Typography
          variant="caption"
          color="text.secondary"
        >
          {label}
        </Typography>

        <Typography
          variant="body1"
          fontWeight={500}
          sx={{ overflowWrap: 'anywhere' }}
        >
          {value == null || value === ''
            ? 'Not available'
            : value}
        </Typography>
      </Box>
    </Stack>
  );
}

function ProfileGrid({ children }) {
  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: {
          xs: '1fr',
          md: 'repeat(2, minmax(0, 1fr))',
        },
        gap: 2,
      }}
    >
      {children}
    </Box>
  );
}

export default function ProfilePage() {
  const { user, updateUserProfile } = useAuth();
  const navigate = useNavigate();

  const role = user?.role;

  const [profile, setProfile] = useState(null);
  const [personalProfile, setPersonalProfile] =
    useState(null);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);

  const [fullNameInput, setFullNameInput] =
    useState('');

  const [phoneInput, setPhoneInput] =
    useState('');

  const [editError, setEditError] = useState('');
  const [success, setSuccess] = useState('');

  // Load personal and role-specific information.
  useEffect(() => {
    let active = true;

    async function loadProfile() {
      setProfile(null);
      setPersonalProfile(null);
      setError('');

      if (!role) {
        setLoading(false);
        return;
      }

      setLoading(true);

      try {
        const personal =
          await accountService.getMyProfile();

        if (!active) return;

        setPersonalProfile(personal);

        if (['LEARNER', 'TRAINER'].includes(role)) {
          const result =
            await accountService.getOwnProfile(role);

          if (active) {
            setProfile(result);
          }
        }
      } catch (requestError) {
        if (active) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadProfile();

    return () => {
      active = false;
    };
  }, [role, user?.id, reloadKey]);

  const account =
    personalProfile ?? profile?.user ?? user;

  const fullName = account?.fullName || 'User';

  const initials = fullName
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase();

  function refresh() {
    setReloadKey((previous) => previous + 1);
  }

  function formatDateTime(value) {
    if (!value || !dayjs(value).isValid()) {
      return null;
    }

    return dayjs(value).format(
      'DD MMM YYYY, HH:mm'
    );
  }

  // Open the edit dialog with existing values.
  function openEditProfile() {
    setFullNameInput(account?.fullName ?? '');
    setPhoneInput(account?.phone ?? '');
    setEditError('');
    setEditing(true);
  }

  function closeEditProfile() {
    if (saving) return;

    setEditing(false);
    setEditError('');
  }

  // Validate and save personal information.
  async function saveProfile(event) {
    event.preventDefault();

    if (saving) return;

    const name = fullNameInput.trim();
    const phone = phoneInput.trim();

    if (!name || name.length > 150) {
      setEditError(
        'Enter a valid full name (1-150 characters).'
      );
      return;
    }

    if (
      phone &&
      (
        phone.length > 20 ||
        !/^\+?[0-9][0-9 ()-]{6,19}$/.test(phone)
      )
    ) {
      setEditError('Enter a valid phone number.');
      return;
    }

    setSaving(true);
    setEditError('');

    try {
      const updated =
        await accountService.updateMyProfile({
          fullName: name,
          phone,
        });

      setPersonalProfile(updated);

      // Update the authenticated user information.
      updateUserProfile(updated);

      setEditing(false);
      setSuccess('Profile updated successfully.');
    } catch (requestError) {
      setEditError(getErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="My Profile"
        description="View and manage your personal information and account details."
        actions={
          <Stack
            direction="row"
            spacing={1}
            useFlexGap
            flexWrap="wrap"
          >
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              disabled={loading || saving}
              onClick={refresh}
            >
              Refresh
            </Button>

            <Button
              variant="contained"
              startIcon={<EditOutlined />}
              disabled={
                loading || saving || !personalProfile
              }
              onClick={openEditProfile}
            >
              Edit Profile
            </Button>
          </Stack>
        }
      />

      {personalProfile && <ProfileIdentityActions key={user?.id} role={role} />}

      {loading && <LinearProgress />}

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              onClick={refresh}
              disabled={loading || saving}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {/* Profile overview */}
      <Card>
        <CardContent>
          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            alignItems={{
              xs: 'center',
              sm: 'flex-start',
            }}
            spacing={3}
          >
            <Avatar
              sx={{
                width: 90,
                height: 90,
                bgcolor: 'primary.main',
                fontSize: '2rem',
                fontWeight: 700,
              }}
            >
              {initials}
            </Avatar>

            <Stack
              spacing={1}
              alignItems={{
                xs: 'center',
                sm: 'flex-start',
              }}
              sx={{ minWidth: 0 }}
            >
              <Typography
                variant="h5"
                fontWeight={700}
                sx={{ overflowWrap: 'anywhere' }}
              >
                {fullName}
              </Typography>

              <Typography
                color="text.secondary"
                sx={{ overflowWrap: 'anywhere' }}
              >
                {account?.email || 'Calibo AI Academy'}
              </Typography>

              <Stack
                direction="row"
                spacing={1}
                useFlexGap
                flexWrap="wrap"
              >
                <Chip
                  label={ROLE_LABELS[role] ?? role}
                  color="primary"
                  variant="outlined"
                />

                {typeof account?.active === 'boolean' && (
                  <Chip
                    label={
                      account.active
                        ? 'Active Account'
                        : 'Inactive Account'
                    }
                    color={
                      account.active
                        ? 'success'
                        : 'default'
                    }
                  />
                )}
              </Stack>
            </Stack>
          </Stack>
        </CardContent>
      </Card>

      {/* Personal information */}
      <Card>
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6">
              Personal Information
            </Typography>

            <Divider />

            <ProfileGrid>
              <ProfileField
                label="Full Name"
                value={account?.fullName}
                icon={PersonOutlined}
              />

              <ProfileField
                label="Username"
                value={account?.username}
                icon={BadgeOutlined}
              />

              <ProfileField
                label="Email Address"
                value={account?.email}
                icon={EmailOutlined}
              />

              <ProfileField
                label="Phone Number"
                value={account?.phone}
                icon={PhoneOutlined}
              />

              <ProfileField
                label="Account Role"
                value={ROLE_LABELS[role] ?? role}
                icon={SecurityOutlined}
              />

              <ProfileField
                label="Last Login"
                value={formatDateTime(
                  account?.lastLoginAt
                )}
                icon={SecurityOutlined}
              />
            </ProfileGrid>
          </Stack>
        </CardContent>
      </Card>

      {/* Learner information */}
      {role === 'LEARNER' && (
        <Card>
          <CardContent>
            <Stack spacing={2}>
              <Typography variant="h6">
                Learner Information
              </Typography>

              <Divider />

              <ProfileGrid>
                <ProfileField
                  label="Learner Code"
                  value={profile?.learnerCode}
                  icon={BadgeOutlined}
                />

                <ProfileField
                  label="Institution"
                  value={profile?.institution}
                  icon={SchoolOutlined}
                />

                <ProfileField
                  label="Enrollment Date"
                  value={profile?.enrollmentDate}
                />

                <ProfileField
                  label="Current Batch"
                  value={profile?.currentBatchName}
                  icon={SchoolOutlined}
                />

                <ProfileField
                  label="Batch Code"
                  value={profile?.currentBatchCode}
                />
              </ProfileGrid>

              <Box>
                <Button
                  variant="outlined"
                  onClick={() =>
                    navigate('/learner/batches')
                  }
                >
                  View My Batches
                </Button>
              </Box>
            </Stack>
          </CardContent>
        </Card>
      )}

      {/* Trainer information */}
      {role === 'TRAINER' && (
        <Card>
          <CardContent>
            <Stack spacing={2}>
              <Typography variant="h6">
                Trainer Information
              </Typography>

              <Divider />

              <ProfileGrid>
                <ProfileField
                  label="Trainer Code"
                  value={profile?.trainerCode}
                  icon={BadgeOutlined}
                />

                <ProfileField
                  label="Specialization"
                  value={profile?.specialization}
                  icon={SchoolOutlined}
                />

                <ProfileField
                  label="Joining Date"
                  value={profile?.joiningDate}
                />

                <ProfileField
                  label="Currently Assigned Batches"
                  value={
                    profile
                      ? profile.currentBatchIds?.length ?? 0
                      : null
                  }
                  icon={SchoolOutlined}
                />
              </ProfileGrid>

              <Box>
                <Button
                  variant="outlined"
                  onClick={() =>
                    navigate('/trainer/batches')
                  }
                >
                  View Assigned Batches
                </Button>
              </Box>
            </Stack>
          </CardContent>
        </Card>
      )}

      {/* Account security */}
      <Card>
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6">
              Account Security
            </Typography>

            <Divider />

            <Alert severity="info">
              Never share your password with anyone.
              Use a strong and unique password to
              protect your account.
            </Alert>

            <Box>
              <Button
                variant="contained"
                startIcon={<LockOutlined />}
                onClick={() =>
                  navigate('/change-password')
                }
              >
                Change Password
              </Button>
            </Box>
          </Stack>
        </CardContent>
      </Card>

      {role !== 'ADMIN' && (
        <Typography
          variant="body2"
          color="text.secondary"
        >
          Use Change email to update your email address.
          Contact your administrator to update your academic information.
        </Typography>
      )}

      {/* Edit profile dialog */}
      <Dialog
        open={editing}
        onClose={closeEditProfile}
        fullWidth
        maxWidth="sm"
        disableEscapeKeyDown={saving}
        aria-labelledby="edit-profile-title"
      >
        <Box component="form" onSubmit={saveProfile}>
          <DialogTitle id="edit-profile-title">
            Edit Profile
          </DialogTitle>

          <DialogContent dividers>
            <Stack spacing={3}>
              {editError && (
                <Alert severity="error">
                  {editError}
                </Alert>
              )}

              {saving && <LinearProgress />}

              <TextField
                label="Full Name"
                value={fullNameInput}
                onChange={(event) =>
                  setFullNameInput(event.target.value)
                }
                required
                fullWidth
                autoFocus
                disabled={saving}
                slotProps={{
                  htmlInput: {
                    maxLength: 150,
                  },
                }}
              />

              <TextField
                label="Phone Number"
                type="tel"
                value={phoneInput}
                onChange={(event) =>
                  setPhoneInput(event.target.value)
                }
                fullWidth
                disabled={saving}
                slotProps={{
                  htmlInput: {
                    maxLength: 20,
                  },
                }}
                helperText="Optional. Include country code if needed."
              />

              <TextField
                label="Username"
                value={account?.username ?? ''}
                fullWidth
                slotProps={{
                  input: {
                    readOnly: true,
                  },
                }}
              />

              <TextField
                label="Email Address"
                value={account?.email ?? ''}
                fullWidth
                slotProps={{
                  input: {
                    readOnly: true,
                  },
                }}
              />

              <Alert severity="info">
                Only your full name and phone number
                can be updated here. Username, email,
                account role and academic information
                remain unchanged.
              </Alert>
            </Stack>
          </DialogContent>

          <DialogActions
            sx={{
              px: 3,
              py: 2,
              flexWrap: 'wrap',
            }}
          >
            <Button
              onClick={closeEditProfile}
              disabled={saving}
            >
              Cancel
            </Button>

            <Button
              type="submit"
              variant="contained"
              disabled={
                saving || !fullNameInput.trim()
              }
            >
              {saving ? 'Saving...' : 'Save Changes'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      {/* Success notification */}
      <Snackbar
        open={Boolean(success)}
        autoHideDuration={4000}
        onClose={() => setSuccess('')}
        anchorOrigin={{
          vertical: 'bottom',
          horizontal: 'center',
        }}
      >
        <Alert
          severity="success"
          variant="filled"
          onClose={() => setSuccess('')}
        >
          {success}
        </Alert>
      </Snackbar>
    </Stack>
  );
}
