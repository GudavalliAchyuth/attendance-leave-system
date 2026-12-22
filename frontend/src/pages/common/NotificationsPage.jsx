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
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Snackbar,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import {
  NotificationsOutlined,
  NotificationsActiveOutlined,
  DoneAllOutlined,
  RefreshOutlined,
} from '@mui/icons-material';

import PageHeader
  from '@/components/common/PageHeader';

import KpiCard
  from '@/components/common/KpiCard';

import ConfirmDialog
  from '@/components/common/ConfirmDialog';

import NotificationList
  from '@/features/notifications/NotificationList';

import notificationService
  from '@/services/notificationService';

import { getErrorMessage } from '@/api/apiClient';

const FILTER_OPTIONS = [
  {
    value: 'ALL',
    label: 'All Notifications',
  },
  {
    value: 'UNREAD',
    label: 'Unread Notifications',
  },
  {
    value: 'READ',
    label: 'Read Notifications',
  },
  {
    value: 'ATTENDANCE',
    label: 'Attendance Updates',
  },
  {
    value: 'LEAVE',
    label: 'Leave Updates',
  },
  {
    value: 'BATCH',
    label: 'Batch Updates',
  },
  {
    value: 'ACCOUNT',
    label: 'Account Updates',
  },
  {
    value: 'SYSTEM',
    label: 'System Notifications',
  },
];

function buildFilters(filter) {
  switch (filter) {
    case 'ALL':
      return {};

    case 'UNREAD':
      return { read: false };

    case 'READ':
      return { read: true };

    default:
      return { type: filter };
  }
}

export default function NotificationsPage() {
  const [summary, setSummary] =
    useState(null);

  const [notifications, setNotifications] =
    useState([]);

  const [total, setTotal] =
    useState(0);

  const [filter, setFilter] =
    useState('ALL');

  const [page, setPage] =
    useState(0);

  const [pageSize, setPageSize] =
    useState(20);

  const [loading, setLoading] =
    useState(true);

  const [error, setError] =
    useState('');

  const [reloadKey, setReloadKey] =
    useState(0);

  const [opened, setOpened] = useState(null);

  const [busyId, setBusyId] =
    useState(null);

  const [markingAll, setMarkingAll] =
    useState(false);

  const [confirmOpen, setConfirmOpen] =
    useState(false);

  const [actionError, setActionError] =
    useState('');

  const [success, setSuccess] =
    useState('');

  const actionLock = useRef(false);

  const mountedRef = useRef(false);

  const actionInProgress =
    busyId !== null || markingAll;

  useEffect(() => {
    mountedRef.current = true;

    return () => {
      mountedRef.current = false;
    };
  }, []);

  useEffect(() => {
    const controller = new AbortController();

    async function loadNotifications() {
      setLoading(true);
      setError('');

      try {
        const result =
          await notificationService.getNotifications(
            {
              ...buildFilters(filter),
              page,
              size: pageSize,
            },
            {
              signal: controller.signal,
            }
          );

        if (controller.signal.aborted) {
          return;
        }

        const pageData = result.notifications;

        const totalElements =
          pageData?.totalElements ?? 0;

        const maximumPage = Math.max(
          0,
          Math.ceil(
            totalElements / pageSize
          ) - 1
        );

        setSummary(result.summary);
        setTotal(totalElements);

        if (page > maximumPage) {
          setNotifications([]);
          setPage(maximumPage);
          return;
        }

        setNotifications(
          pageData?.content ?? []
        );
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(
            getErrorMessage(requestError)
          );

          setNotifications([]);
          setSummary(null);
          setTotal(0);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadNotifications();

    return () => controller.abort();
  }, [
    filter,
    page,
    pageSize,
    reloadKey,
  ]);

  function refresh() {
    setLoading(true);

    setReloadKey(
      (previous) => previous + 1
    );
  }

  function changeFilter(value) {
    setLoading(true);
    setNotifications([]);
    setFilter(value);
    setPage(0);
    setActionError('');
  }

  function changePage(nextPage) {
    if (loading || actionInProgress) {
      return;
    }

    setLoading(true);
    setPage(nextPage);
  }

  function changePageSize(nextSize) {
    if (loading || actionInProgress) {
      return;
    }

    setLoading(true);
    setPageSize(nextSize);
    setPage(0);
  }

  async function openNotification(item) {
    if (loading || actionLock.current || !item) return;
    setOpened(item);
    setActionError('');
    if (item.read) return;

    actionLock.current = true;
    setBusyId(item.id);
    try {
      await notificationService.markAsRead(item.id);
      if (!mountedRef.current) return;
      setOpened((current) => current?.id === item.id ? { ...current, read: true } : current);
      refresh();
    } catch (reason) {
      if (mountedRef.current) {
        setActionError('Could not update read status. ' + getErrorMessage(reason));
      }
    } finally {
      actionLock.current = false;
      if (mountedRef.current) setBusyId(null);
    }
  }

  async function handleMarkAllRead() {
    if (
      loading ||
      actionLock.current
    ) {
      return;
    }

    actionLock.current = true;

    setMarkingAll(true);
    setActionError('');

    try {
      const result =
        await notificationService.markAllAsRead();

      if (!mountedRef.current) return;

      setConfirmOpen(false);

      setSuccess(
        result.message ||
        'All notifications marked as read.'
      );

      setPage(0);

      refresh();
    } catch (requestError) {
      if (mountedRef.current) {
        setActionError(
          getErrorMessage(requestError)
        );
      }
    } finally {
      actionLock.current = false;

      if (mountedRef.current) {
        setMarkingAll(false);
      }
    }
  }

  const unreadCount =
    summary?.unreadNotifications ?? 0;

  const metrics = [
    {
      title: 'Total Notifications',
      value: summary?.totalNotifications,
      icon: NotificationsOutlined,
      color: '#2563eb',
    },
    {
      title: 'Unread Notifications',
      value: summary?.unreadNotifications,
      icon: NotificationsActiveOutlined,
      color: '#d97706',
    },
    {
      title: 'Read Notifications',
      value: summary?.readNotifications,
      icon: DoneAllOutlined,
      color: '#16a34a',
    },
  ];

  return (
    <Stack spacing={3}>
      <PageHeader
        title="Notifications"
        description="Open a notification to read it. Other notifications stay unread."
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
              disabled={
                loading || actionInProgress
              }
              onClick={refresh}
            >
              Refresh
            </Button>

            <Button
              variant="contained"
              startIcon={<DoneAllOutlined />}
              disabled={
                loading ||
                actionInProgress ||
                unreadCount === 0
              }
              onClick={() => {
                setActionError('');
                setConfirmOpen(true);
              }}
            >
              Mark All as Read
            </Button>
          </Stack>
        }
      />

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              onClick={refresh}
              disabled={loading}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {actionError && !confirmOpen && !opened && (
        <Alert
          severity="error"
          onClose={() => setActionError('')}
        >
          {actionError}
        </Alert>
      )}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            sm: 'repeat(3, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        {metrics.map((metric) => (
          <KpiCard
            key={metric.title}
            {...metric}
            loading={loading && !summary}
          />
        ))}
      </Box>

      <Card>
        <CardContent>
          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            alignItems={{
              xs: 'stretch',
              sm: 'center',
            }}
            justifyContent="space-between"
            spacing={2}
          >
            <Box>
              <Typography
                variant="h6"
                fontWeight={600}
              >
                Notification Inbox
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                {summary
                  ? `${unreadCount} unread notification(s)`
                  : 'View your notifications'}
              </Typography>
            </Box>

            <TextField
              select
              size="small"
              label="Filter Notifications"
              value={filter}
              disabled={
                loading || actionInProgress
              }
              onChange={(event) =>
                changeFilter(event.target.value)
              }
              sx={{
                minWidth: {
                  xs: '100%',
                  sm: 240,
                },
              }}
            >
              {FILTER_OPTIONS.map((option) => (
                <MenuItem
                  key={option.value}
                  value={option.value}
                >
                  {option.label}
                </MenuItem>
              ))}
            </TextField>
          </Stack>
        </CardContent>
      </Card>

      <NotificationList
        notifications={notifications}
        total={total}
        page={page}
        pageSize={pageSize}
        loading={loading}
        busyId={busyId}
        disabled={actionInProgress}
        onOpen={openNotification}
        onPageChange={changePage}
        onPageSizeChange={changePageSize}
      />

      <Dialog open={Boolean(opened)} onClose={() => setOpened(null)}
        fullWidth maxWidth="sm" aria-labelledby="notification-detail">
        <DialogTitle id="notification-detail" sx={{ overflowWrap: 'anywhere' }}>
          {opened?.title}
        </DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2}>
            <Typography variant="caption" color="text.secondary">
              {opened?.createdAt && new Date(opened.createdAt).toLocaleString()}
            </Typography>
            <Typography sx={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
              {opened?.message}
            </Typography>
            {busyId !== null && <Typography role="status">Updating read status…</Typography>}
            {actionError && (
              <Alert severity="error" action={
                <Button color="inherit" onClick={() => openNotification(opened)}>Retry</Button>
              }>{actionError}</Alert>
            )}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setOpened(null)}>Close</Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={confirmOpen}
        title="Mark All Notifications as Read"
        message={
          `Mark all ${unreadCount} unread ` +
          'notifications as read? This applies ' +
          'to your entire notification inbox.'
        }
        confirmLabel="Mark All as Read"
        confirmColor="primary"
        loading={markingAll}
        error={actionError}
        onConfirm={handleMarkAllRead}
        onClose={() => {
          if (!markingAll) {
            setConfirmOpen(false);
            setActionError('');
          }
        }}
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
