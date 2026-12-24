import {
  createTheme,
  responsiveFontSizes,
} from '@mui/material/styles';

let appTheme = createTheme({
  cssVariables: { colorSchemeSelector: 'class' },
  colorSchemes: {
    light: { palette: {
    mode: 'light',

    primary: {
      main: '#0D9488',
      light: '#2DD4BF',
      dark: '#0F766E',
      contrastText: '#FFFFFF',
    },

    secondary: {
      main: '#334155',
      light: '#64748B',
      dark: '#0F172A',
      contrastText: '#FFFFFF',
    },

    background: {
      default: '#F8FAFC',
      paper: '#FFFFFF',
    },

    text: {
      primary: '#0F172A',
      secondary: '#475569',
    },

    success: {
      main: '#15803D',
    },

    error: {
      main: '#DC2626',
    },

    warning: {
      main: '#B45309',
    },

    info: {
      main: '#0369A1',
    },

    divider: '#E2E8F0',
  } },
    dark: { palette: {
    mode: 'dark',
    primary: { main: '#5EEAD4', contrastText: '#042F2E' },
    secondary: { main: '#94A3B8', contrastText: '#0F172A' },
    background: { default: '#0F172A', paper: '#1E293B' },
    text: { primary: '#F1F5F9', secondary: '#CBD5E1' },
    success: { main: '#86EFAC' },
    error: { main: '#FCA5A5' },
    warning: { main: '#FCD34D' },
    info: { main: '#7DD3FC' },
    divider: '#475569',
  } },
  },

  typography: {
    fontFamily: [
      'Inter',
      'Segoe UI',
      'Roboto',
      'Arial',
      'sans-serif',
    ].join(','),

    h1: {
      fontWeight: 700,
    },

    h2: {
      fontWeight: 700,
    },

    h3: {
      fontWeight: 700,
    },

    h4: {
      fontWeight: 700,
    },

    h5: {
      fontWeight: 600,
    },

    h6: {
      fontWeight: 600,
    },

    button: {
      textTransform: 'none',
      fontWeight: 600,
    },

    body1: {
      lineHeight: 1.6,
    },

    body2: {
      lineHeight: 1.6,
    },
  },

  shape: {
    borderRadius: 10,
  },

  components: {
    MuiCssBaseline: {
      styleOverrides: {
        body: {
          backgroundColor: 'var(--mui-palette-background-default)',
        },
      },
    },

    MuiButton: {
      defaultProps: {
        disableElevation: true,
      },

      styleOverrides: {
        root: {
          borderRadius: 8,
          minHeight: 40,
          paddingInline: 16,
        },
      },
    },

    MuiIconButton: {
      styleOverrides: {
        root: {
          '&.Mui-focusVisible': {
            outline: '3px solid #2563eb',
            outlineOffset: 2,
          },
        },
      },
    },

    MuiCard: {
      styleOverrides: {
        root: {
          border: '1px solid var(--mui-palette-divider)',
          borderRadius: 12,
          boxShadow:
            '0 2px 8px rgba(15, 23, 42, 0.04)',
        },
      },
    },

    MuiPaper: {
      styleOverrides: {
        root: {
          backgroundImage: 'none',
        },
      },
    },

    MuiTextField: {
      defaultProps: {
        variant: 'outlined',
      },
    },

    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          borderRadius: 8,
        },
      },
    },

    MuiTableCell: {
      styleOverrides: {
        root: {
          borderBottom:
            '1px solid var(--mui-palette-divider)',
          padding: '12px 16px',
        },

        head: {
          fontWeight: 700,
          color: 'var(--mui-palette-text-primary)',
          backgroundColor: 'var(--mui-palette-action-hover)',
          whiteSpace: 'nowrap',
        },
      },
    },

    MuiTableRow: {
      styleOverrides: {
        root: {
          '&.MuiTableRow-hover:hover': {
            backgroundColor: 'var(--mui-palette-background-default)',
          },
        },
      },
    },

    MuiChip: {
      styleOverrides: {
        root: {
          fontWeight: 500,
        },
      },
    },

    MuiDialog: {
      styleOverrides: {
        paper: {
          borderRadius: 14,
        },
      },
    },

    MuiAlert: {
      styleOverrides: {
        root: {
          borderRadius: 8,
        },
      },
    },

    MuiTooltip: {
      styleOverrides: {
        tooltip: {
          fontSize: '0.75rem',
          backgroundColor: '#1e293b',
        },
      },
    },

    MuiLinearProgress: {
      styleOverrides: {
        root: {
          borderRadius: 4,
        },
      },
    },
  },
});

appTheme = responsiveFontSizes(appTheme);

export default appTheme;
