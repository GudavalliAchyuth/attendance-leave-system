import { Chip } from '@mui/material';

import {
  AccessTimeOutlined,
  CheckCircleOutlined,
  CancelOutlined,
  BlockOutlined,
} from '@mui/icons-material';

const STATUS_CONFIG = {
  PENDING: {
    label: 'Pending',
    color: 'warning',
    icon: AccessTimeOutlined,
  },

  APPROVED: {
    label: 'Approved',
    color: 'success',
    icon: CheckCircleOutlined,
  },

  REJECTED: {
    label: 'Rejected',
    color: 'error',
    icon: CancelOutlined,
  },

  CANCELLED: {
    label: 'Cancelled',
    color: 'default',
    icon: BlockOutlined,
  },
};

export default function LeaveStatusChip({
  status,
  size = 'small',
}) {
  const config = STATUS_CONFIG[status];

  if (!config) {
    return (
      <Chip
        label="Unknown"
        size={size}
        variant="outlined"
      />
    );
  }

  const StatusIcon = config.icon;

  return (
    <Chip
      icon={<StatusIcon />}
      label={config.label}
      color={config.color}
      size={size}
      variant="outlined"
    />
  );
}