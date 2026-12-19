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
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import dayjs from 'dayjs';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';
import accountService from '@/services/accountService';

import { getErrorMessage } from '@/api/apiClient';

const ROLE_LABELS = {
  ADMIN: 'Administrator',
  TRAINER: 'Trainer',
  LEARNER: 'Learner',
};

function ProfileField({
  label,
  value,
  icon: Icon,
}) {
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
  const { user } = useAuth();
  const navigate = useNavigate();

  const role = user?.role;

  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadProfile() {
      setProfile(null);
      setError('');

      if (!['LEARNER', 'TRAINER'].includes(role)) {
      setLoading(false);

      return;
      }

      setLoading(true);

      try {
        const result =
          await accountService.getOwnProfile(role);

        if (active) {
          setProfile(result);
        }
      } catch (requestError) {
        if (active) {
          setError(
            getErrorMessage(requestError)
          );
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

  const account = profile?.user ?? user;

  const fullName =
    account?.fullName || 'User';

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

  return (
    <Stack spacing={3}>
      <PageHeader
        title="My Profile"
        description="View your personal information and account details."
        actions={
          role !== 'ADMIN' && (
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              disabled={loading}
              onClick={refresh}
            >
              Refresh
            </Button>
          )
        }
      />

      {loading && <LinearProgress />}

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              onClick={refresh}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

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

              <Typography color="text.secondary">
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

      {role === 'ADMIN' && (
        <Alert severity="info">
          Administrator information is displayed
          from the current authenticated session.
          Some account details may be unavailable
          after refreshing the application.
        </Alert>
      )}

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
          Contact your administrator if any personal
          or academic information needs to be updated.
        </Typography>
      )}
    </Stack>
  );
}