import {
  useEffect,
  useState,
} from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  LinearProgress,
  Snackbar,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';

import {
  RefreshOutlined,
  SettingsOutlined,
  HistoryOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import PageHeader
  from '@/components/common/PageHeader';

import ConfirmDialog
  from '@/components/common/ConfirmDialog';

import ApplicationSettingsForm
  from '@/features/settings/ApplicationSettingsForm';

import settingsService
  from '@/services/settingsService';

import { getErrorMessage } from '@/api/apiClient';

const SETTING_LABELS = {
  'attendance.calculation_policy': 'Attendance Calculation Policy',
  'attendance.warning_target_percent': 'Monthly Attendance Target',
  'application.timezone':
    'Application Timezone',

  'attendance.correction_window_days':
    'Attendance Correction Window',

  'batch.allow_multiple_trainers':
    'Multiple trainers per batch',

  'batch.default_working_days':
    'Default Working Days',

  'leave.allow_past_date_application':
    'Past-date Leave Applications',

  'leave.trainer_approval_enabled':
    'Trainer Leave Approval',

  'notifications.enabled':
    'System Notifications',
};

const DAY_NAMES = {
  1: 'Mon',
  2: 'Tue',
  3: 'Wed',
  4: 'Thu',
  5: 'Fri',
  6: 'Sat',
  7: 'Sun',
};

function SettingValue({ setting }) {
  const value = setting.settingValue;

  if (setting.settingKey === 'attendance.calculation_policy' && value && typeof value === 'object') {
    const leave = { EXCLUDED: 'Excluded', COUNT_AS_ABSENT: 'Unattended', COUNT_AS_PRESENT: 'Attended' };
    return (
      <Typography variant="body2">
        Late: {value.lateCreditPercent}% · Absent: {value.countAbsence ? 'Counted' : 'Excluded'}
        {' · '}Approved leave: {leave[value.approvedLeaveTreatment] ?? 'Unknown'}
      </Typography>
    );
  }

  if (typeof value === 'boolean') {
    return (
      <Chip
        label={
          value ? 'Enabled' : 'Disabled'
        }
        color={
          value ? 'success' : 'default'
        }
        size="small"
        variant="outlined"
      />
    );
  }

  if (
    setting.settingKey ===
      'batch.default_working_days' &&
    Array.isArray(value)
  ) {
    return (
      <Stack
        direction="row"
        spacing={0.5}
        useFlexGap
        flexWrap="wrap"
      >
        {value.map((day) => (
          <Chip
            key={day}
            label={DAY_NAMES[day] ?? day}
            size="small"
            variant="outlined"
          />
        ))}
      </Stack>
    );
  }

  if (
    setting.settingKey ===
    'attendance.correction_window_days'
  ) {
    return (
      <Typography variant="body2">
        {value ?? '—'} day(s)
      </Typography>
    );
  }

  return (
    <Typography
      variant="body2"
      sx={{ overflowWrap: 'anywhere' }}
    >
      {value == null
        ? '—'
        : typeof value === 'object'
          ? JSON.stringify(value)
          : String(value)}
    </Typography>
  );
}

function formatDateTime(value) {
  if (!value || !dayjs(value).isValid()) {
    return '—';
  }

  return dayjs(value).format(
    'DD MMM YYYY, hh:mm A'
  );
}

function SettingsMetadata({
  settings = [],
  loading,
  error,
  onRefresh,
}) {
  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Stack
            direction="row"
            spacing={2}
            alignItems="center"
          >
            <HistoryOutlined color="primary" />

            <Box sx={{ flex: 1 }}>
              <Typography
                variant="h6"
                fontWeight={700}
              >
                Current Configuration Records
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                Latest stored values and modification details.
              </Typography>
            </Box>

            <Button
              size="small"
              variant="outlined"
              disabled={loading}
              startIcon={<RefreshOutlined />}
              onClick={onRefresh}
            >
              Refresh
            </Button>
          </Stack>

          {loading && <LinearProgress />}

          {error && (
            <Alert severity="error">
              {error}
            </Alert>
          )}

          <TableContainer className="adaptive-list width-760"
            sx={{ overflowX: 'auto' }}
          >
            <Table
              size="small"
              sx={{ minWidth: 750 }}
            >
              <TableHead>
                <TableRow>
                  <TableCell>Setting</TableCell>
                  <TableCell>Current Value</TableCell>
                  <TableCell>Updated By</TableCell>
                  <TableCell>Last Updated</TableCell>
                </TableRow>
              </TableHead>

              <TableBody>
                {settings.map((setting) => (
                  <TableRow
                    key={setting.settingKey}
                    hover
                  >
                    <TableCell data-label="Setting">
                      <Typography
                        variant="body2"
                        fontWeight={600}
                      >
                        {SETTING_LABELS[
                          setting.settingKey
                        ] ?? setting.settingKey}
                      </Typography>

                      <Typography
                        variant="caption"
                        color="text.secondary"
                        display="block"
                      >
                        {setting.description ||
                          setting.settingKey}
                      </Typography>
                    </TableCell>

                    <TableCell data-label="Current Value">
                      <SettingValue
                        setting={setting}
                      />
                    </TableCell>

                    <TableCell data-label="Updated By">
                      {setting.updatedByName ||
                        'System / Not recorded'}
                    </TableCell>

                    <TableCell data-label="Last Updated">
                      {formatDateTime(
                        setting.updatedAt
                      )}
                    </TableCell>
                  </TableRow>
                ))}

                {settings.length === 0 && (
                  <TableRow>
                    <TableCell
                      colSpan={4}
                      align="center"
                      sx={{ py: 4 }}
                    >
                      <Typography
                        variant="body2"
                        color="text.secondary"
                      >
                        {loading
                          ? 'Loading configuration records...'
                          : 'No configuration records available.'}
                      </Typography>
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          </TableContainer>
        </Stack>
      </CardContent>
    </Card>
  );
}

export default function SettingsPage() {
  const [settings, setSettings] =
    useState(null);

  const [metadata, setMetadata] =
    useState([]);

  const [loading, setLoading] =
    useState(true);

  const [metadataLoading, setMetadataLoading] =
    useState(true);

  const [error, setError] =
    useState('');

  const [metadataError, setMetadataError] =
    useState('');

  const [reloadKey, setReloadKey] =
    useState(0);

  const [metadataReloadKey, setMetadataReloadKey] =
    useState(0);

  const [dirty, setDirty] =
    useState(false);

  const [confirmRefresh, setConfirmRefresh] =
    useState(false);

  const [success, setSuccess] =
    useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadSettings() {
      setLoading(true);
      setError('');

      try {
        const result =
          await settingsService
            .getApplicationSettings({
              signal: controller.signal,
            });

        if (!controller.signal.aborted) {
          setSettings(result);
          setDirty(false);
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(
            getErrorMessage(requestError)
          );

          setSettings(null);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadSettings();

    return () => controller.abort();
  }, [reloadKey]);

  useEffect(() => {
    const controller = new AbortController();

    async function loadMetadata() {
      setMetadataLoading(true);
      setMetadataError('');

      try {
        const result =
          await settingsService.getSettings({
            signal: controller.signal,
          });

        if (!controller.signal.aborted) {
          setMetadata(
            Array.isArray(result)
              ? result
              : result?.content ?? []
          );
        }
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setMetadataError(
            getErrorMessage(requestError)
          );

          setMetadata([]);
        }
      } finally {
        if (!controller.signal.aborted) {
          setMetadataLoading(false);
        }
      }
    }

    loadMetadata();

    return () => controller.abort();
  }, [
    reloadKey,
    metadataReloadKey,
  ]);

  function refreshSettings() {
    setConfirmRefresh(false);
    setDirty(false);
    setLoading(true);
    setSettings(null);

    setReloadKey(
      (previous) => previous + 1
    );
  }

  function handleRefresh() {
    if (dirty) {
      setConfirmRefresh(true);
      return;
    }

    refreshSettings();
  }

  function handleSaved(message) {
    setSuccess(message);
    setDirty(false);

    setMetadataReloadKey(
      (previous) => previous + 1
    );
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title="System Settings"
        description="Configure academy-wide application policies and business rules."
        actions={
          <Button
            variant="outlined"
            startIcon={<RefreshOutlined />}
            disabled={loading}
            onClick={handleRefresh}
          >
            Refresh Settings
          </Button>
        }
      />

      <Alert severity="info">
        These settings control attendance, leave,
        batch membership and notifications.
        Only authorized administrators can modify them.
      </Alert>

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              onClick={refreshSettings}
              disabled={loading}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {loading && (
        <Card>
          <LinearProgress />

          <CardContent>
            <Stack
              spacing={2}
              alignItems="center"
              sx={{ py: 5 }}
            >
              <SettingsOutlined
                color="primary"
                sx={{ fontSize: 48 }}
              />

              <Typography
                variant="h6"
                fontWeight={600}
              >
                Loading System Settings
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                Retrieving current configuration...
              </Typography>
            </Stack>
          </CardContent>
        </Card>
      )}

      {!loading && settings && (
        <ApplicationSettingsForm
          key={reloadKey}
          settings={settings}
          onSaved={handleSaved}
          onDirtyChange={setDirty}
        />
      )}

      <SettingsMetadata
        settings={metadata}
        loading={metadataLoading}
        error={metadataError}
        onRefresh={() =>
          setMetadataReloadKey(
            (previous) => previous + 1
          )
        }
      />

      <ConfirmDialog
        open={confirmRefresh}
        title="Discard Unsaved Changes?"
        message="Refreshing the settings will discard your unsaved changes and retrieve the latest stored configuration."
        confirmLabel="Discard and Refresh"
        confirmColor="warning"
        onConfirm={refreshSettings}
        onClose={() =>
          setConfirmRefresh(false)
        }
      />

      <Snackbar
        open={Boolean(success)}
        autoHideDuration={4000}
        onClose={() => setSuccess('')}
        anchorOrigin={{
          vertical: 'bottom',
          horizontal: 'right',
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
