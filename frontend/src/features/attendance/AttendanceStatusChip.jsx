import {
  Chip,
  Stack,
} from '@mui/material';

import {
  CheckCircleOutlined,
  CancelOutlined,
  AccessTimeOutlined,
  EventAvailableOutlined,
  PendingOutlined,
} from '@mui/icons-material';

const STATUS_CONFIG = {
  PRESENT: {
    label: 'Present',
    color: 'success',
    icon: CheckCircleOutlined,
  },

  ABSENT: {
    label: 'Absent',
    color: 'error',
    icon: CancelOutlined,
  },

  LATE: {
    label: 'Late',
    color: 'warning',
    icon: AccessTimeOutlined,
  },

  ON_LEAVE: {
    label: 'On Leave',
    color: 'info',
    icon: EventAvailableOutlined,
  },

  PENDING: {
    label: 'Pending',
    color: 'default',
    icon: PendingOutlined,
  },
};

export default function AttendanceStatusChip({
  status,
  leaveFraction = 0,
  size = 'small',
}) {
  const config = STATUS_CONFIG[status];

  if (!config) {
    return (
      <Chip
        label="Not Available"
        size={size}
        variant="outlined"
      />
    );
  }

  const StatusIcon = config.icon;

  return (
    <Stack
      direction="row"
      spacing={0.75}
      useFlexGap
      flexWrap="wrap"
      alignItems="center"
    >
      <Chip
        icon={<StatusIcon />}
        label={config.label}
        color={config.color}
        size={size}
        variant="outlined"
      />

      {Number(leaveFraction) === 0.5 && (
        <Chip
          label="Half-day Leave"
          color="info"
          size={size}
          variant="outlined"
        />
      )}
    </Stack>
  );
}