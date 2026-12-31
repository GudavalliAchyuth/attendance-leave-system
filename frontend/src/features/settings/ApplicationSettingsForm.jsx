import { fieldUpdater } from '@/services/formFields';
import {
  useEffect,
  useRef,
  useState,
} from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Checkbox,
  CircularProgress,
  Divider,
  FormControlLabel,
  FormGroup,
  Stack,
  Switch,
  TextField,
  MenuItem,
  Typography,
} from '@mui/material';

import {
  LanguageOutlined,
  FactCheckOutlined,
  GroupsOutlined,
  EventAvailableOutlined,
  NotificationsOutlined,
  SaveOutlined,
  RestartAltOutlined,
} from '@mui/icons-material';

import ConfirmDialog
  from '@/components/common/ConfirmDialog';

import settingsService
  from '@/services/settingsService';

import { getErrorMessage } from '@/api/apiClient';

const WEEKDAYS = [
  { value: 1, label: 'Monday' },
  { value: 2, label: 'Tuesday' },
  { value: 3, label: 'Wednesday' },
  { value: 4, label: 'Thursday' },
  { value: 5, label: 'Friday' },
  { value: 6, label: 'Saturday' },
  { value: 7, label: 'Sunday' },
];

const BRD_POLICY = { lateCreditPercent: 100, countAbsence: true, approvedLeaveTreatment: 'EXCLUDED' };

function normalizeSettings(settings) {
  return {
    timezone: settings.timezone,
    attendanceWarningTarget: settings.attendanceWarningTarget ?? 75,
    attendanceCalculationPolicy: {
      ...BRD_POLICY,
      ...settings.attendanceCalculationPolicy,
    },

    attendanceCorrectionWindowDays:
      settings.attendanceCorrectionWindowDays,

    allowMultipleTrainers:
      settings.allowMultipleTrainers,

    defaultWorkingDays: [
      ...(settings.defaultWorkingDays ?? []),
    ].sort((a, b) => a - b),

    allowPastDateLeaveApplication:
      settings.allowPastDateLeaveApplication,

    trainerApprovalEnabled:
      settings.trainerApprovalEnabled,

    notificationsEnabled:
      settings.notificationsEnabled,
  };
}

function isValidTimezone(timezone) {
  try {
    new Intl.DateTimeFormat('en-US', {
      timeZone: timezone,
    });

    return true;
  } catch {
    return false;
  }
}

function SettingsSection({
  title,
  description,
  icon: Icon,
  children,
}) {
  return (
    <Card>
      <CardContent>
        <Stack spacing={3}>
          <Stack
            direction="row"
            spacing={2}
            alignItems="flex-start"
          >
            <Box
              sx={{
                p: 1.25,
                borderRadius: 2,
                bgcolor: 'action.hover',
                color: 'primary.main',
                display: 'flex',
              }}
            >
              <Icon />
            </Box>

            <Box>
              <Typography
                variant="h6"
                fontWeight={700}
              >
                {title}
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                {description}
              </Typography>
            </Box>
          </Stack>

          <Divider />

          {children}
        </Stack>
      </CardContent>
    </Card>
  );
}

function PolicySwitch({
  label,
  description,
  checked,
  disabled,
  onChange,
}) {
  return (
    <Stack
      direction="row"
      alignItems="center"
      justifyContent="space-between"
      spacing={2}
    >
      <Box sx={{ flex: 1 }}>
        <Typography
          variant="subtitle2"
          fontWeight={600}
        >
          {label}
        </Typography>

        <Typography
          variant="body2"
          color="text.secondary"
        >
          {description}
        </Typography>
      </Box>

      <Switch
        checked={checked}
        disabled={disabled}
        onChange={(event) =>
          onChange(event.target.checked)
        }
        slotProps={{
          input: {
            'aria-label': label,
          },
        }}
      />
    </Stack>
  );
}

export default function ApplicationSettingsForm({
  settings,
  onSaved,
  onDirtyChange,
}) {
  const [original, setOriginal] = useState(
    () => normalizeSettings(settings)
  );

  const [form, setForm] = useState(
    () => normalizeSettings(settings)
  );

  const [errors, setErrors] =
    useState({});

  const [serverError, setServerError] =
    useState('');

  const [saving, setSaving] =
    useState(false);

  const [confirmOpen, setConfirmOpen] =
    useState(false);

  const submitLock = useRef(false);

  const dirty =
    JSON.stringify(form) !==
    JSON.stringify(original);

  useEffect(() => {
    onDirtyChange?.(dirty);
  }, [dirty, onDirtyChange]);

  useEffect(() => {
    if (!dirty) return;

    function handleBeforeUnload(event) {
      event.preventDefault();
      event.returnValue = '';
    }

    window.addEventListener(
      'beforeunload',
      handleBeforeUnload
    );

    return () => {
      window.removeEventListener(
        'beforeunload',
        handleBeforeUnload
      );
    };
  }, [dirty]);

  const updateField = fieldUpdater(setForm, setErrors, setServerError);

  function updatePolicy(field, value) {
    updateField('attendanceCalculationPolicy', { ...form.attendanceCalculationPolicy, [field]: value });
  }

  const policy = form.attendanceCalculationPolicy;
  const lateCredit = Number(policy.lateCreditPercent);
  const validLate = String(policy.lateCreditPercent).trim() !== '' &&
    Number.isInteger(lateCredit) && lateCredit >= 0 && lateCredit <= 100;
  const exampleCountable = 18 + (policy.countAbsence ? 2 : 0)
    + (policy.approvedLeaveTreatment === 'EXCLUDED' ? 0 : 2);
  const exampleAttended = 16 + 2 * lateCredit / 100
    + (policy.approvedLeaveTreatment === 'COUNT_AS_PRESENT' ? 2 : 0);

  function toggleWorkingDay(day) {
    const selected =
      form.defaultWorkingDays.includes(day);

    const nextDays = selected
      ? form.defaultWorkingDays.filter(
          (value) => value !== day
        )
      : [...form.defaultWorkingDays, day];

    updateField(
      'defaultWorkingDays',
      nextDays.sort((a, b) => a - b)
    );
  }

  function validate() {
    const nextErrors = {};

    const timezone = form.timezone.trim();

    if (!timezone) {
      nextErrors.timezone =
        'Application timezone is required.';
    } else if (
      timezone.length > 100 ||
      !isValidTimezone(timezone)
    ) {
      nextErrors.timezone =
        'Enter a valid timezone, such as Asia/Kolkata.';
    }

    const target = Number(form.attendanceWarningTarget);
    if (!Number.isInteger(target) || target < 1 || target > 99) {
      nextErrors.attendanceWarningTarget = 'Enter a whole percentage from 1 to 99.';
    }

    if (!validLate) {
      nextErrors.attendanceCalculationPolicy = 'Enter a whole percentage from 0 to 100.';
    }

    const rawDays =
      form.attendanceCorrectionWindowDays;

    const correctionDays = Number(rawDays);

    if (
      String(rawDays).trim() === '' ||
      !Number.isInteger(correctionDays) ||
      correctionDays < 0 ||
      correctionDays > 365
    ) {
      nextErrors.attendanceCorrectionWindowDays =
        'Enter a whole number between 0 and 365.';
    }

    const workingDays =
      form.defaultWorkingDays;

    if (
      workingDays.length === 0 ||
      workingDays.some(
        (day) =>
          !Number.isInteger(day) ||
          day < 1 ||
          day > 7
      ) ||
      new Set(workingDays).size !==
        workingDays.length
    ) {
      nextErrors.defaultWorkingDays =
        'Select at least one valid working day.';
    }

    setErrors(nextErrors);

    return Object.keys(nextErrors).length === 0;
  }

  function handleSubmit(event) {
    event.preventDefault();

    if (
      saving ||
      !dirty ||
      !validate()
    ) {
      return;
    }

    setServerError('');
    setConfirmOpen(true);
  }

  async function handleSave() {
    if (submitLock.current) return;

    if (!validate()) {
      setConfirmOpen(false);
      return;
    }

    submitLock.current = true;
    setSaving(true);
    setServerError('');

    const payload = {
      ...form,

      timezone: form.timezone.trim(),
      attendanceWarningTarget: Number(form.attendanceWarningTarget),
      attendanceCalculationPolicy: { ...policy, lateCreditPercent: lateCredit },

      attendanceCorrectionWindowDays:
        Number(
          form.attendanceCorrectionWindowDays
        ),

      defaultWorkingDays: [
        ...form.defaultWorkingDays,
      ].sort((a, b) => a - b),
    };

    try {
      const result =
        await settingsService
          .updateApplicationSettings(payload);

      const updated =
        normalizeSettings(result);

      setOriginal(updated);
      setForm(updated);
      setConfirmOpen(false);

      onSaved?.(
        'Application settings updated successfully.'
      );
    } catch (requestError) {
      setServerError(
        getErrorMessage(requestError)
      );
    } finally {
      submitLock.current = false;
      setSaving(false);
    }
  }

  function resetChanges() {
    setForm(normalizeSettings(original));
    setErrors({});
    setServerError('');
  }

  return (
    <form onSubmit={handleSubmit} noValidate>
      <Stack spacing={3}>
        {dirty && (
          <Alert severity="warning">
            You have unsaved configuration changes.
          </Alert>
        )}

        {serverError && !confirmOpen && (
          <Alert severity="error">
            {serverError}
          </Alert>
        )}

        <SettingsSection
          title="General Settings"
          description="Configure the application's timezone."
          icon={LanguageOutlined}
        >
          <TextField
            label="Application Timezone"
            value={form.timezone}
            fullWidth
            required
            disabled={saving}
            error={Boolean(errors.timezone)}
            helperText={
              errors.timezone ||
              'Use an IANA timezone, for example Asia/Kolkata.'
            }
            onChange={(event) =>
              updateField(
                'timezone',
                event.target.value
              )
            }
            slotProps={{
              htmlInput: {
                maxLength: 100,
              },
            }}
            sx={{ maxWidth: 450 }}
          />

          <Alert severity="info">
            Changing the timezone affects how the
            backend determines the current business
            date. Review this setting carefully.
          </Alert>
        </SettingsSection>

        <SettingsSection
          title="Attendance Settings"
          description="Set the monthly warning target and correction window."
          icon={FactCheckOutlined}
        >
          <TextField
            type="number"
            label="Monthly attendance target (%)"
            value={form.attendanceWarningTarget}
            required disabled={saving}
            error={Boolean(errors.attendanceWarningTarget)}
            helperText={errors.attendanceWarningTarget ||
              'Used for low attendance alerts and early warnings. Changing the target leaves recorded attendance and percentages unchanged.'}
            onChange={(event) => updateField('attendanceWarningTarget', event.target.value)}
            slotProps={{ htmlInput: { min: 1, max: 99, step: 1 } }}
            sx={{ maxWidth: 450 }}
          />
          <TextField
            type="number"
            label="Attendance Correction Window"
            value={
              form.attendanceCorrectionWindowDays
            }
            required
            disabled={saving}
            error={Boolean(
              errors.attendanceCorrectionWindowDays
            )}
            helperText={
              errors.attendanceCorrectionWindowDays ||
              'Number of days allowed for trainer corrections. 0 means same-day corrections only.'
            }
            onChange={(event) =>
              updateField(
                'attendanceCorrectionWindowDays',
                event.target.value
              )
            }
            slotProps={{
              htmlInput: {
                min: 0,
                max: 365,
                step: 1,
              },
            }}
            sx={{ maxWidth: 450 }}
          />
        </SettingsSection>

        <SettingsSection
          title="Attendance Calculation"
          description="Configure how resolved attendance contributes to the percentage."
          icon={FactCheckOutlined}
        >
          <Alert severity="warning">
            Defaults match BRD section 5.6. Custom rules recalculate current and historical reports,
            alerts and exports for every batch. Recorded attendance and leave decisions are unchanged.
            Use the academy defaults unless a different policy is authorized.
          </Alert>
          <TextField
            type="number" label="Late attendance credit (%)"
            value={policy.lateCreditPercent} disabled={saving} required
            error={Boolean(errors.attendanceCalculationPolicy)}
            helperText={errors.attendanceCalculationPolicy || '100 = full credit; 50 = half credit; 0 = no credit.'}
            onChange={(event) => updatePolicy('lateCreditPercent', event.target.value)}
            slotProps={{ htmlInput: { min: 0, max: 100, step: 1 } }}
            sx={{ maxWidth: 450 }}
          />
          <TextField
            select label="Absent days" value={policy.countAbsence ? 'COUNT' : 'EXCLUDED'} disabled={saving}
            onChange={(event) => updatePolicy('countAbsence', event.target.value === 'COUNT')}
            helperText="Absences never receive attendance credit."
            sx={{ maxWidth: 450 }}
          >
            <MenuItem value="COUNT">Count as unattended (BRD default)</MenuItem>
            <MenuItem value="EXCLUDED">Exclude from countable days</MenuItem>
          </TextField>
          <TextField
            select label="Approved leave" value={policy.approvedLeaveTreatment} disabled={saving}
            onChange={(event) => updatePolicy('approvedLeaveTreatment', event.target.value)}
            helperText="Applies to the approved full-day or half-day portion."
            sx={{ maxWidth: 450 }}
          >
            <MenuItem value="EXCLUDED">Exclude (BRD default)</MenuItem>
            <MenuItem value="COUNT_AS_ABSENT">Count as unattended</MenuItem>
            <MenuItem value="COUNT_AS_PRESENT">Count as attended</MenuItem>
          </TextField>
          <Typography variant="body2" color="text.secondary">
            Present remains 100% credit. Pending attendance, holidays and non-working days are excluded.
          </Typography>
          <Alert severity="info">
            BRD example: 16 Present, 2 Late, 2 Absent, 2 Approved Leave.
            {validLate && ' Under this rule: ' + exampleAttended + ' ÷ ' + exampleCountable
              + ' × 100 = ' + (exampleAttended / exampleCountable * 100).toFixed(2) + '%.'}
          </Alert>
          <Box>
            <Button variant="outlined" disabled={saving}
              onClick={() => updateField('attendanceCalculationPolicy', { ...BRD_POLICY })}>
              Restore BRD defaults
            </Button>
          </Box>
        </SettingsSection>

        <SettingsSection
          title="Batch Settings"
          description="Set trainer rules and default working days."
          icon={GroupsOutlined}
        >
          <PolicySwitch
            label="Allow Multiple Trainers"
            description="Allow more than one trainer to be assigned to a batch during overlapping periods."
            checked={form.allowMultipleTrainers}
            disabled={saving}
            onChange={(value) =>
              updateField(
                'allowMultipleTrainers',
                value
              )
            }
          />

          {!form.allowMultipleTrainers && (
            <Alert severity="warning">
              Overlapping trainer dates
              may prevent this policy from being saved.
            </Alert>
          )}

          <Divider />

          <Box>
            <Typography
              variant="subtitle2"
              fontWeight={600}
              sx={{ mb: 1 }}
            >
              Default Working Days
            </Typography>

            <Typography
              variant="body2"
              color="text.secondary"
              sx={{ mb: 2 }}
            >
              Used when creating new batches with
              default working-day settings.
            </Typography>

            <FormGroup
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: 'repeat(2, minmax(0, 1fr))',
                  md: 'repeat(4, minmax(0, 1fr))',
                },
              }}
            >
              {WEEKDAYS.map((day) => (
                <FormControlLabel
                  key={day.value}
                  label={day.label}
                  control={
                    <Checkbox
                      checked={
                        form.defaultWorkingDays
                          .includes(day.value)
                      }
                      disabled={saving}
                      onChange={() =>
                        toggleWorkingDay(day.value)
                      }
                    />
                  }
                />
              ))}
            </FormGroup>

            {errors.defaultWorkingDays && (
              <Typography
                variant="caption"
                color="error"
              >
                {errors.defaultWorkingDays}
              </Typography>
            )}
          </Box>
        </SettingsSection>

        <SettingsSection
          title="Leave Settings"
          description="Manage leave application and approval policies."
          icon={EventAvailableOutlined}
        >
          <PolicySwitch
            label="Allow Past-date Leave Applications"
            description="Permit learners to submit leave applications for previous dates, subject to other business rules."
            checked={
              form.allowPastDateLeaveApplication
            }
            disabled={saving}
            onChange={(value) =>
              updateField(
                'allowPastDateLeaveApplication',
                value
              )
            }
          />

          <Divider />

          <PolicySwitch
            label="Enable Trainer Leave Approval"
            description="Allow authorized trainers to review leave applications for learners within their assigned scope."
            checked={form.trainerApprovalEnabled}
            disabled={saving}
            onChange={(value) =>
              updateField(
                'trainerApprovalEnabled',
                value
              )
            }
          />
        </SettingsSection>

        <SettingsSection
          title="Notification Settings"
          description="Manage application-generated notifications."
          icon={NotificationsOutlined}
        >
          <PolicySwitch
            label="Enable Notifications"
            description="Generate notifications for supported attendance, leave, batch and account events."
            checked={form.notificationsEnabled}
            disabled={saving}
            onChange={(value) =>
              updateField(
                'notificationsEnabled',
                value
              )
            }
          />

          {!form.notificationsEnabled && (
            <Alert severity="warning">
              New application notifications will not
              be generated while this setting is disabled.
            </Alert>
          )}
        </SettingsSection>

        <Card>
          <CardContent>
            <Stack
              direction={{
                xs: 'column',
                sm: 'row',
              }}
              spacing={2}
              alignItems={{
                xs: 'stretch',
                sm: 'center',
              }}
              justifyContent="space-between"
            >
              <Typography
                variant="body2"
                color="text.secondary"
              >
                {dirty
                  ? 'Save to apply your configuration changes.'
                  : 'All settings are up to date.'}
              </Typography>

              <Stack
                direction={{
                  xs: 'column',
                  sm: 'row',
                }}
                spacing={1}
              >
                <Button
                  variant="outlined"
                  startIcon={<RestartAltOutlined />}
                  disabled={!dirty || saving}
                  onClick={resetChanges}
                >
                  Reset Changes
                </Button>

                <Button
                  type="submit"
                  variant="contained"
                  disabled={!dirty || saving}
                  startIcon={
                    saving
                      ? <CircularProgress size={18} />
                      : <SaveOutlined />
                  }
                >
                  {saving
                    ? 'Saving...'
                    : 'Save Settings'}
                </Button>
              </Stack>
            </Stack>
          </CardContent>
        </Card>

        <ConfirmDialog
          open={confirmOpen}
          title="Apply System Settings"
          message="These changes affect academy-wide business rules and user permissions. Are you sure you want to apply the updated settings?"
          confirmLabel="Apply Settings"
          confirmColor="primary"
          loading={saving}
          error={serverError}
          onConfirm={handleSave}
          onClose={() => {
            if (!saving) {
              setConfirmOpen(false);
            }
          }}
        />
      </Stack>
    </form>
  );
}
