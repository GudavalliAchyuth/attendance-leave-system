
import {
  Box,
  Button,
  Stack,
  Typography,
} from '@mui/material';

import AutoAwesomeOutlinedIcon from '@mui/icons-material/AutoAwesomeOutlined';
import ArrowForwardRoundedIcon from '@mui/icons-material/ArrowForwardRounded';

import {
  CHATBOT_CONFIG,
} from '@/constants/chatbotConstants';

// =========================================
// Chatbot suggested questions
// =========================================

export default function ChatbotSuggestions({
  suggestions = [],
  onSelect,
  disabled = false,
}) {
  if (
    !Array.isArray(suggestions) ||
    suggestions.length === 0
  ) {
    return null;
  }

  const visibleSuggestions = suggestions.slice(
    0,
    CHATBOT_CONFIG.MAX_SUGGESTIONS
  );

  return (
    <Box sx={{ px: 1, py: 1.5 }}>
      <Stack
        direction="row"
        spacing={0.75}
        alignItems="center"
        sx={{ mb: 1.25 }}
      >
        <AutoAwesomeOutlinedIcon
          color="primary"
          fontSize="small"
        />

        <Typography
          variant="subtitle2"
          fontWeight={600}
        >
          Suggested questions
        </Typography>
      </Stack>

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            sm: 'repeat(2, minmax(0, 1fr))',
          },
          gap: 1,
        }}
      >
        {visibleSuggestions.map((question) => (
          <Button
            key={question}
            variant="outlined"
            disabled={disabled}
            onClick={() => onSelect?.(question)}
            endIcon={
              <ArrowForwardRoundedIcon
                fontSize="small"
              />
            }
            sx={{
              minHeight: 56,
              justifyContent: 'space-between',
              textAlign: 'left',
              textTransform: 'none',
              fontWeight: 400,
              fontSize: 12,
              lineHeight: 1.5,
              borderRadius: 2,
              borderColor: 'divider',
              color: 'text.primary',
              bgcolor: 'background.paper',
              px: 1.5,
              py: 1,
              '&:hover': {
                borderColor: 'primary.main',
                color: 'primary.main',
                bgcolor: 'action.hover',
              },
            }}
          >
            {question}
          </Button>
        ))}
      </Box>
    </Box>
  );
}
