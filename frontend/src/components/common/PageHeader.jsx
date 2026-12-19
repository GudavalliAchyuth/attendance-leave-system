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
      direction={{
        xs: 'column',
        sm: 'row',
      }}
      justifyContent="space-between"
      alignItems={{
        xs: 'stretch',
        sm: 'center',
      }}
      spacing={2}
    >
      <Box sx={{ minWidth: 0 }}>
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
          alignItems="center"
        >
          {actions}
        </Stack>
      )}
    </Stack>
  );
}