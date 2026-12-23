import { useEffect, useRef } from 'react';

import {
  Box,
  Stack,
  TextField,
  IconButton,
  Typography,
  Tooltip,
} from '@mui/material';

import SendRoundedIcon from '@mui/icons-material/SendRounded';
import StopCircleOutlinedIcon from '@mui/icons-material/StopCircleOutlined';

import {
  CHATBOT_CONFIG,
} from '@/constants/chatbotConstants';

// =========================================
// Chatbot input component
// =========================================

export default function ChatbotInput({
  input = '',
  setInput,
  canSend = false,
  isLoading = false,
  disabled = false,
  onSend,
  onCancel,
}) {
  const inputRef = useRef(null);
  const wasLoading = useRef(false);

  useEffect(() => {
    if (wasLoading.current && !isLoading && !disabled) {
      const active = document.activeElement;
      if (active === document.body || active === inputRef.current || active?.closest?.('[aria-label="Attendance Assistant"]')) {
        inputRef.current?.focus({ preventScroll: true });
      }
    }
    wasLoading.current = isLoading;
  }, [isLoading, disabled]);

  const remainingCharacters =
    CHATBOT_CONFIG.MAX_QUESTION_LENGTH -
    input.length;

  // =========================================
  // Submit question
  // =========================================

  function handleSubmit(event) {
    event.preventDefault();

    if (
      disabled ||
      isLoading ||
      !canSend
    ) {
      return;
    }

    onSend?.(input);
  }

  // =========================================
  // Keyboard handling
  // =========================================

  function handleKeyDown(event) {
    if (event.nativeEvent.isComposing) {
      return;
    }

    if (
      event.key === 'Enter' &&
      !event.shiftKey
    ) {
      event.preventDefault();

      if (
        canSend &&
        !isLoading &&
        !disabled
      ) {
        onSend?.(input);
      }
    }
  }

  return (
    <Box
      component="form"
      onSubmit={handleSubmit}
      sx={{
        p: 2,
        borderTop: '1px solid',
        borderColor: 'divider',
        bgcolor: 'background.paper',
      }}
    >
      <Stack
        direction="row"
        spacing={1}
        alignItems="flex-end"
      >
        <TextField
          fullWidth
          multiline
          minRows={1}
          maxRows={4}
          size="small"
          placeholder="Ask me a question..."
          value={input}
          disabled={disabled || isLoading}
          onChange={(event) =>
            setInput?.(event.target.value)
          }
          onKeyDown={handleKeyDown}
          slotProps={{
            htmlInput: {
              maxLength:
                CHATBOT_CONFIG.MAX_QUESTION_LENGTH,
              'aria-label': 'Chatbot question',
            },
          }}
          sx={{
            '& .MuiOutlinedInput-root': {
              borderRadius: 3,
              bgcolor: 'background.default',
            },
          }}
        />

        {isLoading ? (
          <Tooltip title="Cancel request">
            <IconButton
              type="button"
              onClick={onCancel}
              aria-label="Cancel request"
              sx={{
                width: 42,
                height: 42,
                borderRadius: 2,
                bgcolor: 'error.main',
                color: 'common.white',
                '&:hover': {
                  bgcolor: 'error.dark',
                },
              }}
            >
              <StopCircleOutlinedIcon />
            </IconButton>
          </Tooltip>
        ) : (
          <Tooltip title="Send message">
            <Box component="span">
              <IconButton
                type="submit"
                disabled={
                  disabled || !canSend
                }
                aria-label="Send message"
                sx={{
                  width: 42,
                  height: 42,
                  borderRadius: 2,
                  bgcolor: 'primary.main',
                  color: 'primary.contrastText',
                  '&:hover': {
                    bgcolor: 'primary.dark',
                  },
                  '&.Mui-disabled': {
                    bgcolor: 'action.disabledBackground',
                    color: 'action.disabled',
                  },
                }}
              >
                <SendRoundedIcon fontSize="small" />
              </IconButton>
            </Box>
          </Tooltip>
        )}
      </Stack>

      <Stack
        direction="row"
        justifyContent="space-between"
        spacing={1}
        sx={{ mt: 0.75 }}
      >
        <Typography
          variant="caption"
          color="text.secondary"
        >
          Enter to send · Shift + Enter for new line
        </Typography>

        <Typography
          variant="caption"
          color={
            remainingCharacters < 30
              ? 'warning.main'
              : 'text.secondary'
          }
        >
          {input.length}/
          {CHATBOT_CONFIG.MAX_QUESTION_LENGTH}
        </Typography>
      </Stack>

      <Typography
        variant="caption"
        color="text.secondary"
        display="block"
        textAlign="center"
        sx={{ mt: 1 }}
      >
        Responses are based on your authorized
        platform information.
      </Typography>
    </Box>
  );
}
