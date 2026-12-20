import {
  Box,
  Stack,
  Typography,
} from '@mui/material';

export default function PageHeader({
  title,
  description,
  actions,
}) {
  return (
    <Stack
      className="page-heading"
      direction="row"
      spacing={2}
      useFlexGap
      sx={{
        flexWrap: 'wrap',
        justifyContent: 'space-between',
        alignItems: 'center',
      }}
    >
      <Box sx={{ minWidth: 0, flex: '1 1 22rem' }}>
        <Typography
          component="h1"
          variant="h4"
          sx={{
            overflowWrap: 'anywhere',
          }}
        >
          {title}
        </Typography>

        {description && (
          <Typography
            variant="body2"
            color="text.secondary"
            sx={{ mt: 0.75 }}
          >
            {description}
          </Typography>
        )}
      </Box>

      {actions && (
        <Stack
          direction="row"
          spacing={1}
          useFlexGap
          flexWrap="wrap"
          sx={{ alignItems: 'center', minWidth: 0, maxWidth: '100%' }}
        >
          {actions}
        </Stack>
      )}
    </Stack>
  );
}