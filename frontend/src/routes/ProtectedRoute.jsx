import {
  Navigate,
  Outlet,
  useLocation,
} from 'react-router-dom';

import { useAuth } from '@/context/AuthContext';

import LoadingState
  from '@/components/feedback/LoadingState';

export default function ProtectedRoute({
  allowedRoles = [],
  children,
}) {
  const {
    user,
    authenticated,
    initializing,
  } = useAuth();

  const location = useLocation();

  if (initializing) {
    return (
      <LoadingState
        fullScreen
        message="Restoring your session..."
      />
    );
  }

  if (!authenticated || !user) {
    return (
      <Navigate
        to="/login"
        state={{ from: location.pathname }}
        replace
      />
    );
  }

  if (
    allowedRoles.length > 0 &&
    !allowedRoles.includes(user.role)
  ) {
    return (
      <Navigate
        to="/unauthorized"
        replace
      />
    );
  }

  return children ?? <Outlet />;
}