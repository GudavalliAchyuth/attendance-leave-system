
import {
  Avatar,
  Box,
  Stack,
  Typography,
  IconButton,
  Tooltip,
} from '@mui/material';

import SmartToyOutlinedIcon from '@mui/icons-material/SmartToyOutlined';
import AddCommentOutlinedIcon from '@mui/icons-material/AddCommentOutlined';
import CloseRoundedIcon from '@mui/icons-material/CloseRounded';

import {
  CHATBOT_CONFIG,
} from '@/constants/chatbotConstants';

// =========================================
// Chatbot header
// =========================================

export default function ChatbotHeader({
  role,
  onClose,
  onNewConversation,
  isLoading = false,
}) {
  const normalizedRole = String(role || '')
    .replace(/^ROLE_/i, '')
    .toLowerCase();

  const roleLabel = normalizedRole
    ? normalizedRole.charAt(0).toUpperCase() +
      normalizedRole.slice(1)
    : 'Account';

  return (
    <Stack
      direction="row"
      alignItems="center"
      spacing={1.25}
      sx={{
        px: 2,
        py: 1.75,
        bgcolor: 'primary.dark',
        color: 'primary.contrastText',
        flexShrink: 0,
      }}
    >
      <Avatar
        sx={{
          width: 42,
          height: 42,
          bgcolor: 'rgba(255, 255, 255, 0.16)',
          color: 'inherit',
        }}
      >
        <SmartToyOutlinedIcon />
      </Avatar>

      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Typography
          variant="subtitle1"
          fontWeight={700}
          noWrap
        >
          {CHATBOT_CONFIG.NAME}
        </Typography>

        <Stack
          direction="row"
          alignItems="center"
          spacing={0.75}
        >
          <Box
            sx={{
              width: 7,
              height: 7,
              borderRadius: '50%',
              bgcolor: isLoading
                ? '#FCD34D'
                : '#86EFAC',
            }}
          />

          <Typography
            variant="caption"
            sx={{ opacity: 0.9 }}
          >
            {roleLabel} account
            {' · '}
            {isLoading ? 'Processing' : 'Ready'}
          </Typography>
        </Stack>
      </Box>

      <Tooltip title="New conversation">
        <IconButton
          onClick={onNewConversation}
          aria-label="Start new conversation"
          sx={{
            color: 'inherit',
            '&:hover': {
              bgcolor: 'rgba(255, 255, 255, 0.12)',
            },
          }}
        >
          <AddCommentOutlinedIcon fontSize="small" />
        </IconButton>
      </Tooltip>

      <Tooltip title="Close assistant">
        <IconButton
          onClick={onClose}
          aria-label="Close assistant"
          sx={{
            color: 'inherit',
            '&:hover': {
              bgcolor: 'rgba(255, 255, 255, 0.12)',
            },
          }}
        >
          <CloseRoundedIcon />
        </IconButton>
      </Tooltip>
    </Stack>
  );
}
