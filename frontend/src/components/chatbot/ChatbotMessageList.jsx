
import {
  useEffect,
  useRef,
} from 'react';

import {
  Avatar,
  Box,
  Paper,
  Stack,
  Typography,
  CircularProgress,
} from '@mui/material';

import SmartToyOutlinedIcon from '@mui/icons-material/SmartToyOutlined';

import ChatbotMessage from './ChatbotMessage';
import ChatbotSuggestions from './ChatbotSuggestions';

import {
  CHATBOT_MESSAGE_ROLE,
} from '@/constants/chatbotConstants';

// =========================================
// Assistant loading indicator
// =========================================

function ChatbotLoadingIndicator() {
  return (
    <Stack
      direction="row"
      spacing={1.25}
      alignItems="flex-start"
      sx={{ mb: 2 }}
      role="status"
    >
      <Avatar
        sx={{
          width: 34,
          height: 34,
          bgcolor: 'primary.main',
          color: 'primary.contrastText',
        }}
      >
        <SmartToyOutlinedIcon fontSize="small" />
      </Avatar>

      <Paper
        elevation={0}
        sx={{
          px: 2,
          py: 1.5,
          borderRadius: 3,
          border: '1px solid',
          borderColor: 'divider',
        }}
      >
        <Stack
          direction="row"
          spacing={1.25}
          alignItems="center"
        >
          <CircularProgress
            size={17}
            thickness={5}
          />

          <Typography
            variant="body2"
            color="text.secondary"
          >
            Retrieving information...
          </Typography>
        </Stack>
      </Paper>
    </Stack>
  );
}

// =========================================
// Chatbot message list
// =========================================

export default function ChatbotMessageList({
  messages = [],
  suggestions = [],
  isLoading = false,
  disabled = false,
  onSuggestionSelect,
}) {
  const containerRef = useRef(null);

  const hasUserMessages = messages.some(
    (message) =>
      message.role === CHATBOT_MESSAGE_ROLE.USER
  );

  const showSuggestions =
    !hasUserMessages &&
    !isLoading &&
    suggestions.length > 0;

  // =========================================
  // Scroll to latest message
  // =========================================

  useEffect(() => {
    const container = containerRef.current;

    if (!container) {
      return;
    }

    container.scrollTo({
      top: container.scrollHeight,
      behavior: 'auto',
    });
  }, [messages, isLoading, showSuggestions]);

  return (
    <Box
      ref={containerRef}
      role="log"
      aria-label="Chatbot conversation"
      aria-live="polite"
      sx={{
        flex: 1,
        minHeight: 0,
        overflowY: 'auto',
        overflowX: 'hidden',
        bgcolor: 'background.default',
        px: {
          xs: 1.5,
          sm: 2,
        },
        py: 2,
        scrollbarWidth: 'thin',
        '&::-webkit-scrollbar': {
          width: 6,
        },
        '&::-webkit-scrollbar-thumb': {
          bgcolor: 'action.disabled',
          borderRadius: 4,
        },
      }}
    >
      {messages.map((message) => (
        <ChatbotMessage
          key={message.id}
          message={message}
        />
      ))}

      {showSuggestions && (
        <ChatbotSuggestions
          suggestions={suggestions}
          onSelect={onSuggestionSelect}
          disabled={disabled}
        />
      )}

      {isLoading && (
        <ChatbotLoadingIndicator />
      )}
    </Box>
  );
}
