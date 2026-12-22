import {
  Avatar,
  Box,
  CardActionArea,
  Card,
  Chip,
  CircularProgress,
  Divider,
  LinearProgress,
  Stack,
  TablePagination,
  Typography,
} from '@mui/material';

import {
  NotificationsNoneOutlined,
  FactCheckOutlined,
  EventAvailableOutlined,
  SchoolOutlined,
  PersonOutlined,
  InfoOutlined,
  ChevronRightOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

const NOTIFICATION_TYPES = {
  ATTENDANCE: {
    label: 'Attendance',
    icon: FactCheckOutlined,
    color: '#16a34a',
    background: '#dcfce7',
  },

  LEAVE: {
    label: 'Leave',
    icon: EventAvailableOutlined,
    color: '#d97706',
    background: '#fef3c7',
  },

  BATCH: {
    label: 'Batch',
    icon: SchoolOutlined,
    color: '#2563eb',
    background: '#dbeafe',
  },

  ACCOUNT: {
    label: 'Account',
    icon: PersonOutlined,
    color: '#7c3aed',
    background: '#ede9fe',
  },

  SYSTEM: {
    label: 'System',
    icon: InfoOutlined,
    color: '#475569',
    background: '#e2e8f0',
  },
};

function formatDateTime(value) {
  if (!value || !dayjs(value).isValid()) {
    return '—';
  }

  return dayjs(value).format(
    'DD MMM YYYY, hh:mm A'
  );
}

function NotificationItem({
  notification,
  busyId,
  disabled,
  onOpen,
}) {
  const config =
    NOTIFICATION_TYPES[notification.type] ??
    NOTIFICATION_TYPES.SYSTEM;

  const Icon = config.icon;

  const unread = !notification.read;

  const processing =
    busyId === notification.id;

  return (
    <Box
      component="article"
      sx={{
        bgcolor: unread
          ? 'action.hover'
          : 'background.paper',
        borderLeft: 4,
        borderLeftColor: unread
          ? 'primary.main'
          : 'transparent',
      }}
    >
      <CardActionArea
        component="div"
        aria-label={'Open ' + (unread ? 'unread notification, ' : 'notification, ') + notification.title}
        aria-haspopup="dialog"
        disabled={disabled}
        onClick={() => onOpen(notification)}
        sx={{ p: { xs: 2, sm: 3 }, textAlign: 'left' }}
      >
      <Stack
        direction="row"
        spacing={2}
        alignItems="flex-start"
      >
        <Avatar
          sx={{
            bgcolor: config.background,
            color: config.color,
            width: 44,
            height: 44,
          }}
        >
          <Icon />
        </Avatar>

        <Stack
          spacing={1.5}
          sx={{
            flex: 1,
            minWidth: 0,
          }}
        >
          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            justifyContent="space-between"
            alignItems={{
              xs: 'flex-start',
              sm: 'center',
            }}
            spacing={1}
          >
            <Typography
              variant="subtitle1"
              fontWeight={unread ? 700 : 500}
              sx={{
                overflowWrap: 'anywhere',
              }}
            >
              {notification.title}
            </Typography>

            <Stack
              direction="row"
              spacing={1}
              useFlexGap
              flexWrap="wrap"
            >
              <Chip
                label={config.label}
                size="small"
                variant="outlined"
              />

              {unread && (
                <Chip
                  label="Unread"
                  color="primary"
                  size="small"
                />
              )}
            </Stack>
          </Stack>

          <Typography
            variant="body2"
            color="text.secondary"
            sx={{
              display: '-webkit-box',
              WebkitLineClamp: 2,
              WebkitBoxOrient: 'vertical',
              overflow: 'hidden',
              whiteSpace: 'pre-wrap',
              overflowWrap: 'anywhere',
            }}
          >
            {notification.message}
          </Typography>

          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            justifyContent="space-between"
            alignItems={{
              xs: 'flex-start',
              sm: 'center',
            }}
            spacing={1}
          >
            <Box>
              <Typography
                variant="caption"
                color="text.secondary"
                display="block"
              >
                Received: {' '}
                {formatDateTime(
                  notification.createdAt
                )}
              </Typography>

              {notification.read &&
                notification.readAt && (
                  <Typography
                    variant="caption"
                    color="text.secondary"
                    display="block"
                  >
                    Read: {' '}
                    {formatDateTime(
                      notification.readAt
                    )}
                  </Typography>
                )}
            </Box>

            {processing
              ? <CircularProgress size={18} aria-label="Updating read status" />
              : <ChevronRightOutlined color="action" />}
          </Stack>
        </Stack>
      </Stack>
      </CardActionArea>
    </Box>
  );
}

export default function NotificationList({
  notifications = [],
  total = 0,
  page = 0,
  pageSize = 20,
  loading = false,
  busyId = null,
  disabled = false,
  onOpen,
  onPageChange,
  onPageSizeChange,
}) {
  const maximumPage = Math.max(
    0,
    Math.ceil(total / pageSize) - 1
  );

  return (
    <Card>
      {loading && <LinearProgress />}

      {notifications.map(
        (notification, index) => (
          <Box key={notification.id}>
            <NotificationItem
              notification={notification}
              busyId={busyId}
              disabled={disabled || loading}
              onOpen={onOpen}
            />

            {index < notifications.length - 1 && (
              <Divider />
            )}
          </Box>
        )
      )}

      {notifications.length === 0 && (
        <Stack
          spacing={2}
          alignItems="center"
          sx={{ py: 7, px: 2 }}
        >
          <NotificationsNoneOutlined
            sx={{
              fontSize: 64,
              color: 'text.secondary',
            }}
          />

          <Typography
            variant="h6"
            fontWeight={600}
          >
            {loading
              ? 'Loading Notifications'
              : 'No Notifications Found'}
          </Typography>

          <Typography
            variant="body2"
            color="text.secondary"
            textAlign="center"
          >
            {loading
              ? 'Please wait while notifications are retrieved.'
              : 'There are no notifications matching the selected filters.'}
          </Typography>
        </Stack>
      )}

      <Divider />

      <TablePagination
        component="div"
        count={total}
        page={Math.min(page, maximumPage)}
        rowsPerPage={pageSize}
        rowsPerPageOptions={[10, 20, 50, 100]}
        onPageChange={(_, nextPage) => {
          if (!loading && !disabled) {
            onPageChange(nextPage);
          }
        }}
        onRowsPerPageChange={(event) => {
          if (!loading && !disabled) {
            onPageSizeChange(
              Number(event.target.value)
            );
          }
        }}
        slotProps={{
          select: {
            disabled: loading || disabled,
          },
          actions: {
            previousButton: {
              disabled:
                loading ||
                disabled ||
                page === 0,
            },
            nextButton: {
              disabled:
                loading ||
                disabled ||
                page >= maximumPage,
            },
          },
        }}
      />
    </Card>
  );
}
