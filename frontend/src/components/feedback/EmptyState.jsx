import {
  Box,
  Button,
  Stack,
  Typography,
} from '@mui/material';

import {
  InboxOutlined,
  AddOutlined,
} from '@mui/icons-material';

export default function EmptyState({
  title = 'No Records Found',

  description =
    'There are no records available at the moment.',

  icon: Icon = InboxOutlined,

  actionLabel,

  actionIcon: ActionIcon = AddOutlined,

  onAction,

  actionDisabled = false,

  minHeight = 240,
}) {
  const hasAction =
    Boolean(actionLabel) &&
    typeof onAction === 'function';

  return (
    <Box
      sx={{
        minHeight,
        width: '100%',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        p: 3,
      }}
    >
      <Stack
        spacing={2}
        alignItems="center"
        textAlign="center"
        sx={{
          maxWidth: 440,
          width: '100%',
        }}
      >
        <Box
          sx={{
            width: 88,
            height: 88,
            borderRadius: '50%',
            bgcolor: 'action.hover',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          <Icon
            aria-hidden="true"
            sx={{
              fontSize: 48,
              color: 'text.secondary',
            }}
          />
        </Box>

        <Typography
          variant="h6"
          fontWeight={600}
        >
          {title}
        </Typography>

        <Typography
          variant="body2"
          color="text.secondary"
          sx={{
            overflowWrap: 'anywhere',
          }}
        >
          {description}
        </Typography>

        {hasAction && (
          <Button
            variant="contained"
            startIcon={
              ActionIcon
                ? <ActionIcon />
                : undefined
            }
            disabled={actionDisabled}
            onClick={onAction}
          >
            {actionLabel}
          </Button>
        )}
      </Stack>
    </Box>
  );
}