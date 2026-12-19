import { Avatar, Box, Paper, Typography } from '@mui/material';
import SmartToyOutlined from '@mui/icons-material/SmartToyOutlined';
import PersonOutlined from '@mui/icons-material/PersonOutlined';

export default function ChatMessage({ message }) {
  const isUser = message.role === 'user';

  return (
    <Box
      sx={{
        display: 'flex',
        flexDirection: isUser ? 'row-reverse' : 'row',
        alignItems: 'flex-start',
        gap: 1,
        mb: 2,
      }}
    >
      <Avatar
        sx={{
          width: 32,
          height: 32,
          bgcolor: isUser ? 'secondary.main' : 'primary.dark',
        }}
      >
        {isUser ? (
          <PersonOutlined fontSize="small" />
        ) : (
          <SmartToyOutlined fontSize="small" />
        )}
      </Avatar>

      <Box sx={{ maxWidth: '82%', minWidth: 0 }}>
        <Paper
          elevation={0}
          sx={{
            p: 1.5,
            borderRadius: 2,
            bgcolor: isUser ? 'primary.dark' : 'action.hover',
            color: isUser ? '#FFFFFF' : 'text.primary',
          }}
        >
          <Typography
            variant="body2"
            sx={{
              whiteSpace: 'pre-wrap',
              overflowWrap: 'anywhere',
            }}
          >
            {message.text}
          </Typography>
        </Paper>

        <Typography
          variant="caption"
          color="text.secondary"
          sx={{
            display: 'block',
            mt: 0.5,
            textAlign: isUser ? 'right' : 'left',
          }}
        >
          {new Date(message.createdAt).toLocaleTimeString(
            [],
            { hour: '2-digit', minute: '2-digit' }
          )}
        </Typography>
      </Box>
    </Box>
  );
}