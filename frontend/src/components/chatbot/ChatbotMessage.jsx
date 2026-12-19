import {
  Avatar,
  Box,
  Paper,
  Stack,
  Typography,
  IconButton,
  Tooltip,
} from '@mui/material';

import SmartToyOutlinedIcon from '@mui/icons-material/SmartToyOutlined';
import PersonOutlineIcon from '@mui/icons-material/PersonOutlined';
import ContentCopyOutlinedIcon from '@mui/icons-material/ContentCopyOutlined';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutlined';
import ErrorOutlineIcon from '@mui/icons-material/ErrorOutlined';

import { useState } from 'react';

import {
  CHATBOT_MESSAGE_ROLE,
} from '@/constants/chatbotConstants';

function formatMessageTime(value) {
  if (!value) {
    return '';
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return '';
  }

  return date.toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
  });
}

function MessageContent({ content }) {
  const lines = String(content ?? '').split('\n');

  return (
    <Stack spacing={0.75} sx={{ minWidth: 0 }}>
      {lines.map((line, index) => {
        const text = line.trim();

        if (!text) {
          return (
            <Box key={index} sx={{ height: 3 }} />
          );
        }

        const isBullet = /^[-•]\s+/.test(text);

        const cleanText = isBullet
          ? text.replace(/^[-•]\s+/, '')
          : text;

        const parts = cleanText.split(
          /(\*\*.*?\*\*)/g
        );

        return (
          <Stack
            key={index}
            direction="row"
            spacing={0.75}
            alignItems="flex-start"
          >
            {isBullet && (
              <Typography
                variant="body2"
                sx={{ color: 'inherit' }}
              >
                •
              </Typography>
            )}

            <Typography
              variant="body2"
              component="div"
              sx={{
                lineHeight: 1.75,
                whiteSpace: 'pre-wrap',
                overflowWrap: 'anywhere',
                minWidth: 0,
              }}
            >
              {parts.map((part, partIndex) =>
                part.startsWith('**') &&
                part.endsWith('**') ? (
                  <Box
                    key={partIndex}
                    component="strong"
                    sx={{ fontWeight: 700 }}
                  >
                    {part.slice(2, -2)}
                  </Box>
                ) : (
                  part
                )
              )}
            </Typography>
          </Stack>
        );
      })}
    </Stack>
  );
}

export default function ChatbotMessage({
  message,
}) {
  const [copyStatus, setCopyStatus] =
    useState('idle');

  const isUser =
    message.role === CHATBOT_MESSAGE_ROLE.USER;

  const isError =
    !isUser && message.success === false;

  const messageTime = formatMessageTime(
    message.createdAt
  );

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(
        String(message.content ?? '')
          .replace(/\*\*/g, '')
      );

      setCopyStatus('success');
    } catch {
      setCopyStatus('error');
    }
  }

  return (
    <Stack
      direction={isUser ? 'row-reverse' : 'row'}
      spacing={1.25}
      alignItems="flex-start"
      sx={{
        width: '100%',
        mb: 2,
      }}
    >
      <Avatar
        sx={{
          width: 34,
          height: 34,
          bgcolor: isUser
            ? 'secondary.main'
            : 'primary.main',
          color: 'primary.contrastText',
        }}
      >
        {isUser ? (
          <PersonOutlineIcon fontSize="small" />
        ) : (
          <SmartToyOutlinedIcon fontSize="small" />
        )}
      </Avatar>

      <Box
        sx={{
          minWidth: 0,
          maxWidth: {
            xs: '84%',
            sm: '85%',
          },
        }}
      >
        <Stack
          direction="row"
          spacing={1}
          alignItems="center"
          justifyContent={
            isUser ? 'flex-end' : 'flex-start'
          }
          sx={{ mb: 0.5 }}
        >
          <Typography
            variant="caption"
            fontWeight={600}
            color="text.secondary"
          >
            {isUser
              ? 'You'
              : 'Attendance Assistant'}
          </Typography>

          <Typography
            variant="caption"
            color="text.secondary"
          >
            {messageTime}
          </Typography>
        </Stack>

        <Paper
          elevation={0}
          sx={{
            px: 1.75,
            py: 1.25,
            borderRadius: 3,
            bgcolor: isUser
              ? 'primary.main'
              : 'background.paper',
            color: isUser
              ? 'primary.contrastText'
              : 'text.primary',
            border: '1px solid',
            borderColor: isError
              ? 'error.main'
              : isUser
                ? 'primary.main'
                : 'divider',
            borderTopRightRadius: isUser ? 4 : 12,
            borderTopLeftRadius: isUser ? 12 : 4,
          }}
        >
          <Stack
            direction="row"
            spacing={1}
            alignItems="flex-start"
          >
            {isError && (
              <ErrorOutlineIcon
                color="error"
                fontSize="small"
                sx={{ mt: 0.25 }}
              />
            )}

            <MessageContent
              content={message.content}
            />
          </Stack>
        </Paper>

        {!isUser && (
          <Stack
            direction="row"
            alignItems="center"
            spacing={0.5}
            sx={{ mt: 0.25 }}
          >
            <Tooltip
              title={
                copyStatus === 'success'
                  ? 'Copied'
                  : copyStatus === 'error'
                    ? 'Unable to copy'
                    : 'Copy response'
              }
            >
              <IconButton
                size="small"
                onClick={handleCopy}
                aria-label="Copy response"
              >
                {copyStatus === 'success' ? (
                  <CheckCircleOutlineIcon
                    fontSize="small"
                    color="success"
                  />
                ) : (
                  <ContentCopyOutlinedIcon
                    fontSize="small"
                  />
                )}
              </IconButton>
            </Tooltip>
          </Stack>
        )}
      </Box>
    </Stack>
  );
}