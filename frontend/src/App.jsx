import {
  CssBaseline,
  ThemeProvider,
} from '@mui/material';

import { BrowserRouter } from 'react-router-dom';

import { AuthProvider } from '@/context/AuthContext';

import AppRouter from '@/routes/AppRouter';

import appTheme from '@/theme/appTheme';

import ErrorBoundary
  from '@/components/feedback/ErrorBoundary';

export default function App() {
  return (
    <ThemeProvider theme={appTheme} defaultMode="light" modeStorageKey="calibo-theme-mode">
      <CssBaseline />

      <ErrorBoundary>
        <BrowserRouter>
          <AuthProvider>
            <AppRouter />
          </AuthProvider>
        </BrowserRouter>
      </ErrorBoundary>
    </ThemeProvider>
  );
}