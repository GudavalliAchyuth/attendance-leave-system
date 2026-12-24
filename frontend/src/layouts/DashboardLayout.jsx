import { Suspense, useState } from 'react';

import AcademyLogo from '@/components/common/AcademyLogo';
import ChatbotWidget from '@/components/chatbot/ChatbotWidget';

import {
  Alert,
  AppBar,
  Avatar,
  Badge,
  Box,
  Divider,
  Drawer,
  IconButton,
  LinearProgress,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Snackbar,
  Stack,
  Toolbar,
  Tooltip,
  Typography,
  useMediaQuery,
} from '@mui/material';

import { useColorScheme, useTheme } from '@mui/material/styles';

import {
  DashboardOutlined,
  PeopleOutlined,
  SchoolOutlined,
  GroupsOutlined,
  AssignmentIndOutlined,
  FactCheckOutlined,
  EventNoteOutlined,
  CalendarMonthOutlined,
  AssessmentOutlined,
  NotificationsOutlined,
  SettingsOutlined,
  PersonOutlined,
  LockOutlined,
  LogoutOutlined,
  MenuOutlined,
  CloseOutlined,
  HistoryOutlined,
} from '@mui/icons-material';

import {
  NavLink,
  Outlet,
  useLocation,
  useNavigate,
} from 'react-router-dom';

import { useAuth } from '@/context/AuthContext';
import { getErrorMessage } from '@/api/apiClient';

import useNotificationCount
  from '@/hooks/useNotificationCount';

const DRAWER_WIDTH = 260;

const navigation = {
  ADMIN: [
    {
      label: 'Dashboard',
      path: '/admin/dashboard',
      icon: DashboardOutlined,
    },
    {
      label: 'Learners',
      path: '/admin/learners',
      icon: PeopleOutlined,
    },
    {
      label: 'Trainers',
      path: '/admin/trainers',
      icon: SchoolOutlined,
    },
    {
      label: 'Batches',
      path: '/admin/batches',
      icon: GroupsOutlined,
    },
    {
      label: 'Batch Segregation',
      path: '/admin/assignments',
      icon: AssignmentIndOutlined,
    },
    {
      label: 'Attendance',
      path: '/admin/attendance',
      icon: FactCheckOutlined,
    },
    {
      label: 'Leave Management',
      path: '/admin/leaves',
      icon: EventNoteOutlined,
    },
    {
      label: 'Holidays',
      path: '/admin/holidays',
      icon: CalendarMonthOutlined,
    },
    {
      label: 'Reports',
      path: '/admin/reports',
      icon: AssessmentOutlined,
    },
    {
      label: 'Attendance Audit',
      path: '/admin/attendance-audit',
      icon: HistoryOutlined,
    },
    {
      label: 'Settings',
      path: '/admin/settings',
      icon: SettingsOutlined,
    },
  ],

  TRAINER: [
    {
      label: 'Dashboard',
      path: '/trainer/dashboard',
      icon: DashboardOutlined,
    },
    {
      label: 'My Batches',
      path: '/trainer/batches',
      icon: GroupsOutlined,
    },
    {
      label: 'Attendance',
      path: '/trainer/attendance',
      icon: FactCheckOutlined,
    },
    {
      label: 'Leave Applications',
      path: '/trainer/leaves',
      icon: EventNoteOutlined,
    },
    {
      label: 'Reports',
      path: '/trainer/reports',
      icon: AssessmentOutlined,
    },
  ],

  LEARNER: [
    {
      label: 'Dashboard',
      path: '/learner/dashboard',
      icon: DashboardOutlined,
    },
    {
      label: 'My Batches',
      path: '/learner/batches',
      icon: GroupsOutlined,
    },
    {
      label: 'My Attendance',
      path: '/learner/attendance',
      icon: FactCheckOutlined,
    },
    {
      label: 'Attendance Calendar',
      path: '/learner/calendar',
      icon: CalendarMonthOutlined,
    },
    {
      label: 'My Leaves',
      path: '/learner/leaves',
      icon: EventNoteOutlined,
    },
    {
      label: 'My Reports',
      path: '/learner/reports',
      icon: AssessmentOutlined,
    },
  ],
};

const commonNavigation = [
  {
    label: 'Notifications',
    path: '/notifications',
    icon: NotificationsOutlined,
  },
  {
    label: 'My Profile',
    path: '/profile',
    icon: PersonOutlined,
  },
  {
    label: 'Change Password',
    path: '/change-password',
    icon: LockOutlined,
  },
];

const roleLabels = {
  ADMIN: 'Administrator',
  TRAINER: 'Trainer',
  LEARNER: 'Learner',
};

function getInitials(name) {
  return (name || 'User')
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('');
}

export default function DashboardLayout() {
  const theme = useTheme();
  const { mode, setMode } = useColorScheme();

  const desktop = useMediaQuery(
    theme.breakpoints.up('lg')
  );

  const navigate = useNavigate();
  const location = useLocation();

  const { user, logout } = useAuth();

  const {
    unreadCount,
    loading: notificationLoading,
    error: notificationError,
  } = useNotificationCount();

  const [mobileOpen, setMobileOpen] = useState(false);
  const [anchorEl, setAnchorEl] = useState(null);
  const [loggingOut, setLoggingOut] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  const roleItems = navigation[user?.role] || [];

  const allItems = [
    ...roleItems,
    ...commonNavigation,
  ];

  const currentPage =
    allItems.find(
      (item) =>
        location.pathname === item.path ||
        location.pathname.startsWith(`${item.path}/`)
    )?.label || 'Calibo AI Academy';

  function closeMobileDrawer() {
    setMobileOpen(false);
  }

  function closeAccountMenu() {
    setAnchorEl(null);
  }

  function navigateTo(path) {
    closeAccountMenu();
    closeMobileDrawer();
    navigate(path);
  }

  async function handleLogout() {
    closeAccountMenu();
    setLoggingOut(true);

    try {
      await logout();

      navigate('/login', {
        replace: true,
      });
    } catch (error) {
      setErrorMessage(
        getErrorMessage(error) +
          ' Server logout could not be confirmed.'
      );
    } finally {
      setLoggingOut(false);
    }
  }

  function renderNavigation(items) {
    return items.map((item) => {
      const Icon = item.icon;

      return (
        <ListItemButton
          key={item.path}
          component={NavLink}
          to={item.path}
          onClick={closeMobileDrawer}
          sx={{
            mx: 1.5,
            my: 0.5,
            px: 1.5,
            py: 1,
            borderRadius: 2,
            color: 'text.secondary',

            '&:hover': {
              backgroundColor: 'action.hover',
              color: 'text.primary',
            },

            '&.active': {
              backgroundColor: '#2563eb',
              color: '#ffffff',

              '& .MuiListItemIcon-root': {
                color: '#ffffff',
              },
            },
          }}
        >
          <ListItemIcon
            sx={{
              minWidth: 38,
              color: 'inherit',
            }}
          >
            <Icon fontSize="small" />
          </ListItemIcon>

          <ListItemText
            primary={item.label}
            slotProps={{
              primary: {
                fontSize: '0.875rem',
                fontWeight: 500,
              },
            }}
          />
        </ListItemButton>
      );
    });
  }

  const drawerContent = (
    <Box
      sx={{
        height: '100%',
        display: 'flex',
        flexDirection: 'column',
        backgroundColor: 'background.paper',
        color: 'text.primary',
      }}
    >
      <Toolbar
        sx={{
          minHeight: '80px !important',
          px: 2.5,
          gap: 1.5,
        }}
      >
        <AcademyLogo size={48} />

        <Box sx={{ flexGrow: 1 }}>
          <Typography fontWeight={700}>
            Calibo AI Academy
          </Typography>

          <Typography
            variant="caption"
            sx={{ color: 'text.secondary' }}
          >
            Attendance Portal
          </Typography>
        </Box>

        {!desktop && (
          <IconButton
            onClick={closeMobileDrawer}
            aria-label="Close navigation"
            sx={{ color: 'text.primary' }}
          >
            <CloseOutlined />
          </IconButton>
        )}
      </Toolbar>

      <Divider sx={{ borderColor: 'divider' }} />

      <Box
        sx={{
          flexGrow: 1,
          overflowY: 'auto',
          py: 2,
        }}
      >
        <Typography
          variant="caption"
          sx={{
            px: 3,
            color: 'text.secondary',
            fontWeight: 600,
          }}
        >
          WORKSPACE
        </Typography>

        <List disablePadding>
          {renderNavigation(roleItems)}
        </List>

        <Divider
          sx={{
            my: 2,
            mx: 2,
            borderColor: 'divider',
          }}
        />

        <Typography
          variant="caption"
          sx={{
            px: 3,
            color: 'text.secondary',
            fontWeight: 600,
          }}
        >
          ACCOUNT
        </Typography>

        <List disablePadding>
          {renderNavigation(commonNavigation)}
        </List>
      </Box>

      <Divider sx={{ borderColor: 'divider' }} />

      <Box sx={{ p: 2 }}>
        <ListItemButton
          onClick={handleLogout}
          disabled={loggingOut}
          sx={{
            borderRadius: 2,
            color: 'error.main',

            '&:hover': {
              backgroundColor: 'action.hover',
            },
          }}
        >
          <ListItemIcon
            sx={{
              color: 'inherit',
              minWidth: 38,
            }}
          >
            <LogoutOutlined fontSize="small" />
          </ListItemIcon>

          <ListItemText
            primary={
              loggingOut ? 'Signing out...' : 'Sign out'
            }
          />
        </ListItemButton>

        <Typography
          variant="caption"
          sx={{
            display: 'block',
            textAlign: 'center',
            mt: 2,
            color: 'text.secondary',
          }}
        >
          Version 1.0.0
        </Typography>
      </Box>
    </Box>
  );

  return (
    <Box
      sx={{
        display: 'flex',
        minHeight: '100vh',
        backgroundColor: 'background.default',
      }}
    >
      <AppBar
        position="fixed"
        elevation={0}
        color="inherit"
        sx={{
          width: {
            lg: `calc(100% - ${DRAWER_WIDTH}px)`,
          },
          ml: {
            lg: `${DRAWER_WIDTH}px`,
          },
          borderBottom: '1px solid',
          borderColor: 'divider',
        }}
      >
        <Toolbar
          sx={{
            gap: { xs: 0.5, sm: 1.5, lg: 2 },
            px: { xs: 1.5, sm: 3 },
            minWidth: 0,
          }}
          >
          {!desktop && (
            <IconButton
              edge="start"
              aria-label="Open navigation"
              onClick={() => setMobileOpen(true)}
            >
              <MenuOutlined />
            </IconButton>
          )}

      <Typography
        variant="h6"
        noWrap
        sx={{
          flexGrow: 1,
          minWidth: 0,
          fontSize: {
            xs: '1rem',
            sm: '1.125rem',
            lg: '1.25rem',
           },
        }}
      >
        {currentPage}
      </Typography>

          {/* Notification icon with unread count */}

          <Tooltip
            title={
              notificationLoading
                ? 'Loading notifications'
                : notificationError
                  ? 'Notification count may be outdated'
                  : unreadCount > 0
                    ? `${unreadCount} unread notifications`
                    : 'Notifications'
            }
          >
            <IconButton
              color="inherit"
              aria-label={
                `Notifications, ${unreadCount} unread`
              }
              onClick={() =>
                navigate('/notifications')
              }
            >
              <Badge
                badgeContent={unreadCount}
                color="error"
                max={99}
                invisible={unreadCount === 0}
              >
                <NotificationsOutlined />
              </Badge>
            </IconButton>
          </Tooltip>

          <Divider
            orientation="vertical"
            flexItem
            sx={{ my: 1.5 }}
          />

          <Stack
            direction="row"
            spacing={1.5}
            sx={{ alignItems: 'center' }}
          >
            <Box
              sx={{
                display: {
                  xs: 'none',
                  sm: 'block',
                },
                maxWidth: 'min(30vw, 18rem)',
                '& > *': { display: 'block', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' },
                textAlign: 'right',
              }}
            >
              <Typography
                variant="body2"
                fontWeight={600}
              >
                {user?.fullName || 'User'}
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
              >
                {roleLabels[user?.role]}
              </Typography>
            </Box>

            <Tooltip title="Account settings">
              <IconButton
                aria-label="Account settings"
                aria-haspopup="menu"
                aria-expanded={Boolean(anchorEl)}
                onClick={(event) =>
                  setAnchorEl(event.currentTarget)
                }
              >
                <Avatar
                  sx={{
                    width: 38,
                    height: 38,
                    bgcolor: 'primary.main',
                    fontSize: '0.9rem',
                  }}
                >
                  {getInitials(user?.fullName)}
                </Avatar>
              </IconButton>
            </Tooltip>
          </Stack>

          <Menu
            anchorEl={anchorEl}
            open={Boolean(anchorEl)}
            onClose={closeAccountMenu}
            anchorOrigin={{
              vertical: 'bottom',
              horizontal: 'right',
            }}
            transformOrigin={{
              vertical: 'top',
              horizontal: 'right',
            }}
          >
            <MenuItem
              onClick={() => navigateTo('/profile')}
            >
              <ListItemIcon>
                <PersonOutlined fontSize="small" />
              </ListItemIcon>

              My Profile
            </MenuItem>

            <MenuItem
              onClick={() =>
                navigateTo('/change-password')
              }
            >
              <ListItemIcon>
                <LockOutlined fontSize="small" />
              </ListItemIcon>

              Change Password
            </MenuItem>

            <Divider />

            <MenuItem disabled sx={{ opacity: '1 !important' }}>
              <Typography variant="caption" color="text.secondary">
                Appearance
              </Typography>
            </MenuItem>

            {[
              { value: 'light', label: 'Light mode' },
              { value: 'dark', label: 'Dark mode' },
              { value: 'system', label: 'System default' },
            ].map((option) => (
              <MenuItem
                key={option.value}
                selected={mode === option.value}
                disabled={!mode}
                onClick={() => {
                  setMode(option.value);
                  closeAccountMenu();
                }}
              >
                <ListItemText primary={option.label} />
                {mode === option.value && (
                  <Typography component="span" color="primary.main" sx={{ ml: 2 }}>
                    {'\u2713'}
                  </Typography>
                )}
              </MenuItem>
            ))}

            <Divider />

            <MenuItem
              onClick={handleLogout}
              disabled={loggingOut}
            >
              <ListItemIcon>
                <LogoutOutlined
                  fontSize="small"
                  color="error"
                />
              </ListItemIcon>

              Sign out
            </MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>

      <Box
        component="nav"
        aria-label="Main navigation"
        sx={{
          width: {
            lg: DRAWER_WIDTH,
          },
          flexShrink: {
            lg: 0,
          },
        }}
      >
        {desktop ? (
          <Drawer
            variant="permanent"
            open
            sx={{
              '& .MuiDrawer-paper': {
                width: DRAWER_WIDTH,
                maxWidth: '85vw',
                border: 0,
              },
            }}
          >
            {drawerContent}
          </Drawer>
        ) : (
          <Drawer
            variant="temporary"
            open={mobileOpen}
            onClose={closeMobileDrawer}
            ModalProps={{
              keepMounted: true,
            }}
            sx={{
              '& .MuiDrawer-paper': {
                width: DRAWER_WIDTH,
                border: 0,
              },
            }}
          >
            {drawerContent}
          </Drawer>
        )}
      </Box>

      <Box
        component="main"
        className="academy-main"
        sx={{
  flexGrow: 1,
  minWidth: 0,
  maxWidth: '100%',
  width: {
    xs: '100%',
    lg: `calc(100% - ${DRAWER_WIDTH}px)`,
  },
  p: {
    xs: 1.5,
    sm: 2.5,
    lg: 3,
    xl: 4,
  },
}}
      >
        <Toolbar />

        <Suspense fallback={<LinearProgress aria-label="Loading page" />}>
          <Outlet />
        </Suspense>
      </Box>

      <ChatbotWidget
        role={user?.role}
        userId={user?.userId ?? user?.id}
        enabled={Boolean(user) && !loggingOut}
      />

      <Snackbar
        open={Boolean(errorMessage)}
        autoHideDuration={6000}
        onClose={() => setErrorMessage('')}
      >
        <Alert
          severity="error"
          onClose={() => setErrorMessage('')}
        >
          {errorMessage}
        </Alert>
      </Snackbar>
    </Box>
  );
}
