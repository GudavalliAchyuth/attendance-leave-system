
import {
  Fab,
  Tooltip,
  Zoom,
} from '@mui/material';

import SmartToyOutlinedIcon from '@mui/icons-material/SmartToyOutlined';

// =========================================
// Floating chatbot launcher
// =========================================

export default function ChatbotLauncher({
  open = false,
  onOpen,
  disabled = false,
}) {
  return (
    <Zoom in={!open && !disabled}>
      <Fab
        color="primary"
        onClick={onOpen}
        disabled={disabled}
        aria-label="Open Attendance Assistant"
        aria-haspopup="dialog"
        aria-expanded={open}
        sx={{
          position: 'fixed',

          bottom: {
            xs: 16,
            sm: 24,
          },

          right: {
            xs: 16,
            sm: 24,
          },

          width: 58,
          height: 58,

          zIndex: (theme) =>
            theme.zIndex.drawer + 1,

          boxShadow: 6,

          transition:
            'background-color 0.2s, transform 0.2s',

          '&:hover': {
            bgcolor: 'primary.dark',
            transform: 'scale(1.06)',
            boxShadow: 8,
          },

          '&:active': {
            transform: 'scale(0.96)',
          },
        }}
      >
        <Tooltip
          title="Ask Attendance Assistant"
          placement="left"
        >
          <SmartToyOutlinedIcon
            sx={{ fontSize: 28 }}
          />
        </Tooltip>
      </Fab>
    </Zoom>
  );
}
