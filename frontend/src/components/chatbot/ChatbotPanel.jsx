
import {
  Alert,
  Box,
  Button,
  Dialog,
  LinearProgress,
} from '@mui/material';

import useChatbot from '@/hooks/useChatbot';

import ChatbotHeader from './ChatbotHeader';
import ChatbotMessageList from './ChatbotMessageList';
import ChatbotInput from './ChatbotInput';

import {
  normalizeChatbotRole,
} from '@/constants/chatbotConstants';

// =========================================
// Chatbot panel
// =========================================

export default function ChatbotPanel({
  open = false,
  onClose,
  role,
  userId,
}) {
  const normalizedRole =
    normalizeChatbotRole(role);

  const hasValidRole = [
    'ADMIN',
    'TRAINER',
    'LEARNER',
  ].includes(normalizedRole);

  const hasValidUser =
    userId !== null &&
    userId !== undefined &&
    String(userId).trim() !== '';

  const enabled =
    open &&
    hasValidRole &&
    hasValidUser;

  const {
    messages,
    input,
    setInput,
    isLoading,
    capabilities,
    isCapabilitiesLoading,
    capabilitiesError,
    suggestions,
    canSend,
    sendMessage,
    cancelRequest,
    clearConversation,
    loadCapabilities,
  } = useChatbot({
    role: normalizedRole,
    userId,
    enabled,
  });

  const isReady =
    enabled &&
    capabilities !== null &&
    !isCapabilitiesLoading &&
    !capabilitiesError;

  // =========================================
  // Close chatbot
  // =========================================

  function handleClose() {
    cancelRequest();

    onClose?.();
  }

  // =========================================
  // Submit suggested question
  // =========================================

  function handleSuggestionSelect(question) {
    if (!isReady || isLoading) {
      return;
    }

    sendMessage(question);
  }

  // =========================================
  // Submit manually entered question
  // =========================================

  function handleSend(question) {
    if (!isReady || isLoading) {
      return;
    }

    sendMessage(question);
  }

  return (
    <Dialog
      open={open && hasValidRole && hasValidUser}
      onClose={handleClose}
      maxWidth={false}
      aria-label="Attendance Assistant"
      slotProps={{
        paper: {
          sx: {
            position: 'fixed',

            right: {
              xs: 8,
              sm: 24,
            },

            bottom: {
              xs: 8,
              sm: 24,
            },

            m: 0,

            width: {
              xs: 'calc(100vw - 16px)',
              sm: 440,
            },

            maxWidth: 'none',

            height: {
              xs: 'calc(100dvh - 16px)',
              sm: 650,
            },

            maxHeight: {
              xs: 'calc(100dvh - 16px)',
              sm: 'calc(100dvh - 48px)',
            },

            borderRadius: {
              xs: 3,
              sm: 4,
            },

            overflow: 'hidden',
            display: 'flex',
            flexDirection: 'column',
            boxShadow: 12,
          },
        },
      }}
    >
      <ChatbotHeader
        role={normalizedRole}
        isLoading={isLoading}
        onClose={handleClose}
        onNewConversation={clearConversation}
      />

      {isCapabilitiesLoading && (
        <LinearProgress
          color="primary"
          aria-label="Loading assistant capabilities"
        />
      )}

      {capabilitiesError && (
        <Box sx={{ p: 1.5 }}>
          <Alert
            severity="warning"
            action={
              <Button
                color="inherit"
                size="small"
                onClick={loadCapabilities}
                disabled={isCapabilitiesLoading}
              >
                Retry
              </Button>
            }
          >
            {capabilitiesError}
          </Alert>
        </Box>
      )}

      <ChatbotMessageList
        messages={messages}
        suggestions={suggestions}
        isLoading={isLoading}
        disabled={!isReady || isLoading}
        onSuggestionSelect={handleSuggestionSelect}
      />

      <ChatbotInput
        input={input}
        setInput={setInput}
        canSend={canSend && isReady}
        isLoading={isLoading}
        disabled={!isReady}
        onSend={handleSend}
        onCancel={cancelRequest}
      />
    </Dialog>
  );
}
