import { useEffect, useRef, useState } from 'react';

import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Fab,
  IconButton,
  Paper,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';

import SmartToyOutlined from '@mui/icons-material/SmartToyOutlined';
import CloseOutlined from '@mui/icons-material/CloseOutlined';
import SendOutlined from '@mui/icons-material/SendOutlined';
import RestartAltOutlined from '@mui/icons-material/RestartAltOutlined';

import { useAuth } from '@/context/AuthContext';
import AcademyLogo from '@/components/common/AcademyLogo';
import chatbotService from '@/services/chatbotService';
import ChatMessage from './ChatMessage';

function createMessage(role, text) {
  return {
    id: crypto.randomUUID(),
    role,
    text,
    createdAt: new Date().toISOString(),
  };
}

function createWelcomeMessage() {
  return createMessage(
    'assistant',
    "Hello! I'm your Calibo Academy Assistant. " +
      'How can I help you today?'
  );
}

function ChatbotContent({ role }) {
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState(
    () => [createWelcomeMessage()]
  );
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const messagesEndRef = useRef(null);
  const requestLock = useRef(false);

  const suggestions =
    chatbotService.getSuggestedQuestions(role);

  useEffect(() => {
    if (open) {
      messagesEndRef.current?.scrollIntoView({
        behavior: 'smooth',
        block: 'nearest',
      });
    }
  }, [messages, loading, open]);

  async function handleSend(value = input) {
    const question = value.trim();

    if (
      !question ||
      question.length > 500 ||
      requestLock.current
    ) {
      return;
    }

    requestLock.current = true;

    setError('');
    setInput('');
    setLoading(true);

    setMessages((previous) => [
      ...previous,
      createMessage('user', question),
    ]);

    try {
      const response = await chatbotService.sendMessage(
        question,
        role
      );

      setMessages((previous) => [
        ...previous,
        createMessage('assistant', response.text),
      ]);
    } catch (err) {
      setError(
        err.message || 'Unable to process your question.'
      );
    } finally {
      requestLock.current = false;
      setLoading(false);
    }
  }

  function handleReset() {
    if (requestLock.current) return;

    setMessages([createWelcomeMessage()]);
    setInput('');
    setError('');
  }

  return (
    <>
      {!open && (
        <Tooltip title="Calibo Academy Assistant">
          <Fab
            color="primary"
            aria-label="Open academy assistant"
            onClick={() => setOpen(true)}
            sx={{
              position: 'fixed',
              bottom: 24,
              right: 24,
              zIndex: 1200,
              bgcolor: 'primary.dark',
            }}
          >
            <SmartToyOutlined />
          </Fab>
        </Tooltip>
      )}

      {open && (
        <Paper
          elevation={12}
          role="region"
          aria-label="Calibo Academy Assistant"
          sx={{
            position: 'fixed',
            right: { xs: 8, sm: 24 },
            bottom: { xs: 8, sm: 24 },
            width: { xs: 'calc(100% - 16px)', sm: 390 },
            height: 540,
            maxHeight: 'calc(100dvh - 24px)',
            zIndex: 1200,
            borderRadius: 3,
            display: 'flex',
            flexDirection: 'column',
            overflow: 'hidden',
          }}
        >
          {/* Chatbot header */}

          <Box
            sx={{
              bgcolor: 'primary.dark',
              color: '#FFFFFF',
              p: 2,
              display: 'flex',
              alignItems: 'center',
              gap: 1.5,
            }}
          >
            <AcademyLogo size={40} />

            <Box sx={{ flex: 1, minWidth: 0 }}>
              <Typography fontWeight={700}>
                Calibo Academy Assistant
              </Typography>

              <Typography variant="caption">
                Attendance & Leave Support
              </Typography>
            </Box>

            <Tooltip title="Clear conversation">
              <span>
                <IconButton
                  color="inherit"
                  aria-label="Clear conversation"
                  onClick={handleReset}
                  disabled={loading}
                  size="small"
                >
                  <RestartAltOutlined />
                </IconButton>
              </span>
            </Tooltip>

            <IconButton
              color="inherit"
              aria-label="Close assistant"
              onClick={() => setOpen(false)}
              size="small"
            >
              <CloseOutlined />
            </IconButton>
          </Box>

          {/* Conversation */}

          <Box
            role="log"
            aria-live="polite"
            sx={{
              flex: 1,
              minHeight: 0,
              overflowY: 'auto',
              p: 2,
            }}
          >
            {messages.map((message) => (
              <ChatMessage
                key={message.id}
                message={message}
              />
            ))}

            {messages.length === 1 && (
              <Stack spacing={1}>
                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Suggested questions
                </Typography>

                {suggestions.map((question) => (
                  <Button
                    key={question}
                    variant="outlined"
                    size="small"
                    disabled={loading}
                    onClick={() => handleSend(question)}
                    sx={{
                      justifyContent: 'flex-start',
                      textAlign: 'left',
                      textTransform: 'none',
                    }}
                  >
                    {question}
                  </Button>
                ))}
              </Stack>
            )}

            {loading && (
              <Stack
                direction="row"
                spacing={1}
                alignItems="center"
                sx={{ mt: 2 }}
              >
                <CircularProgress size={18} />

                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Processing your question...
                </Typography>
              </Stack>
            )}

            {error && (
              <Alert severity="error" sx={{ mt: 1 }}>
                {error}
              </Alert>
            )}

            <div ref={messagesEndRef} />
          </Box>

          {/* Message input */}

          <Box
            component="form"
            onSubmit={(event) => {
              event.preventDefault();
              handleSend();
            }}
            sx={{
              p: 1.5,
              borderTop: 1,
              borderColor: 'divider',
            }}
          >
            <Stack
              direction="row"
              spacing={1}
              alignItems="flex-end"
            >
              <TextField
                fullWidth
                size="small"
                multiline
                maxRows={3}
                value={input}
                placeholder="Ask me a question..."
                onChange={(event) =>
                  setInput(event.target.value.slice(0, 500))
                }
                onKeyDown={(event) => {
                  if (
                    event.key === 'Enter' &&
                    !event.shiftKey &&
                    !event.nativeEvent.isComposing
                  ) {
                    event.preventDefault();
                    handleSend();
                  }
                }}
                slotProps={{
                  htmlInput: {
                    maxLength: 500,
                    'aria-label': 'Your question',
                  },
                }}
              />

              <IconButton
                type="submit"
                color="primary"
                aria-label="Send message"
                disabled={loading || !input.trim()}
              >
                <SendOutlined />
              </IconButton>
            </Stack>

            <Typography
              variant="caption"
              color="text.secondary"
              sx={{
                display: 'block',
                textAlign: 'center',
                mt: 1,
              }}
            >
              Do not share passwords or sensitive information.
            </Typography>
          </Box>
        </Paper>
      )}
    </>
  );
}

export default function ChatbotWidget() {
  const { user, authenticated } = useAuth();

  if (!authenticated || !user) {
    return null;
  }

  return (
    <ChatbotContent
      key={`${user.id}-${user.role}`}
      role={user.role}
    />
  );
}