import { Box, Button, Paper, Stack, TextField, Typography } from '@mui/material';
import { bulkColumns } from './bulkColumns';

export default function BulkRowEditor({ role, entry, number, individual, issues, onEdit, onRemove }) {
  const fields = [
    ...bulkColumns(role),
    ...(individual ? [{ key: 'password', label: 'Temporary password', required: true }] : []),
  ];

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center', mb: 1.5 }}>
        <Typography variant="subtitle2">
          Account {number}{entry.line ? ' · Source row ' + entry.line : ''}
        </Typography>
        <Button color="error" size="small" onClick={onRemove} aria-label={'Remove account ' + number}>
          Remove
        </Button>
      </Stack>
      <Box sx={{
        display: 'grid', gap: 2,
        gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0,1fr))', md: 'repeat(4, minmax(0,1fr))' },
      }}>
        {fields.map(({ key, label, required }) => {
          const errors = issues.filter(issue => issue.field === key);
          const secret = key === 'password';
          return (
            <TextField
              key={key}
              size="small"
              type={secret ? 'password' : key === 'email' ? 'email' : 'text'}
              label={label}
              required={required}
              autoComplete={secret ? 'new-password' : 'off'}
              value={entry.row[key]}
              onChange={event => onEdit(key, event.target.value)}
              error={errors.length > 0}
              helperText={errors.map(issue => issue.message).join(' ') ||
                (key === 'date' ? 'YYYY-MM-DD' : secret ? '12+ characters, up to 72 UTF-8 bytes' : '')}
            />
          );
        })}
      </Box>
    </Paper>
  );
}
