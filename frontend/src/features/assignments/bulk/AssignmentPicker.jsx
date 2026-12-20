import { useEffect, useState } from 'react';
import {
  Alert, Box, Button, Checkbox, Chip, LinearProgress, List, ListItemButton,
  ListItemText, MenuItem, Radio, Stack, TablePagination, TextField, Typography,
} from '@mui/material';
import { getErrorMessage } from '@/api/apiClient';
import { MAX_SELECTION, searchOptions } from './bulkAssignmentService';

function label(row) {
  return row.batchName
    ? `${row.batchName} · ${row.batchCode}`
    : `${row.fullName} · ${row.code}`;
}

function details(row) {
  if (row.batchName) return `${row.startDate} to ${row.endDate || 'open end'}`;
  if (!row.assigned) return 'Unassigned on the start date';
  return 'Assigned to ' + row.assignments.map(a => a.batchCode).join(', ');
}

export default function AssignmentPicker({ kind, date, multiple, value, onChange, limit = MAX_SELECTION }) {
  const isBatch = kind === 'BATCH';
  const noun = { BATCH: 'batch', TRAINER: 'trainer', LEARNER: 'learner' }[kind];
  const [expanded, setExpanded] = useState(false);
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState(kind === 'TRAINER' ? 'ALL' : 'UNASSIGNED');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(5);
  const [retry, setRetry] = useState(0);
  const [response, setResponse] = useState(null);
  const key = JSON.stringify([kind, date, keyword, status, page, size, retry]);
  const current = response?.key === key ? response : null;
  const matches = current?.data?.content ?? [];
  const rows = matches.slice(0, size);
  const requestSize = multiple && !isBatch && page === 0 ? MAX_SELECTION : size;
  const selected = new Set(value.map(item => item.id));
  const remaining = matches.filter(row => !selected.has(row.id));
  const missing = rows.filter(row => !selected.has(row.id));
  const fullPage = rows.length > 0 && !missing.length;

  useEffect(() => {
    if (!isBatch && !date) return;
    const controller = new AbortController();
    const { signal } = controller;
    const timer = setTimeout(async () => {
      try {
        const data = await searchOptions(kind, {
          date, keyword: keyword.trim(), status, page, size: requestSize,
        }, signal);
        if (!signal.aborted) setResponse({ key, data });
      } catch (error) {
        if (!signal.aborted) setResponse({ key, error: getErrorMessage(error) });
      }
    }, 250);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [isBatch, kind, date, keyword, status, page, requestSize, key]);

  function remove(id) {
    onChange(value.filter(item => item.id !== id));
  }

  function toggle(row) {
    if (!multiple) return onChange([row]);
    if (selected.has(row.id)) return remove(row.id);
    if (value.length < limit) onChange([...value, row]);
  }

  function togglePage() {
    if (fullPage) {
      const ids = new Set(rows.map(row => row.id));
      onChange(value.filter(item => !ids.has(item.id)));
    } else if (value.length + missing.length <= limit) {
      onChange([...value, ...missing]);
    }
  }

  const Indicator = multiple ? Checkbox : Radio;
  return (
    <Stack spacing={1.5}>
      <Stack direction="row" alignItems="center" justifyContent="space-between">
        <Typography variant="subtitle1" fontWeight={600}>
          {multiple ? `Select ${isBatch ? 'batches' : noun + 's'} · ${value.length}/${limit}`
            : `Choose one ${noun}`}
        </Typography>
        {value.length > 0 && <Button size="small" onClick={() => onChange([])}>Clear selection</Button>}
      </Stack>
      {value.length > 0 && (
        <Box sx={{ display: 'flex', gap: 0.75, flexWrap: 'wrap', overflowWrap: 'anywhere' }}>
          {value.slice(0, expanded ? value.length : 4).map(row => (
            <Chip sx={{ maxWidth: '100%' }} key={row.id} size="small" label={label(row)} onDelete={() => remove(row.id)} />
          ))}
          {value.length > 4 && (
            <Chip size="small" onClick={() => setExpanded(!expanded)}
              label={expanded ? 'Show fewer' : '+' + (value.length - 4) + ' more'} />
          )}
        </Box>
      )}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
        <TextField fullWidth size="small" label={isBatch ? 'Search active batches' : 'Name, username, email or code'}
          value={keyword} slotProps={{ htmlInput: { maxLength: 150 } }}
          onChange={event => {
            setKeyword(event.target.value);
            setPage(0);
          }} />
        {!isBatch && (
          <TextField select size="small" label="On start date" value={status} sx={{ minWidth: 175 }}
            onChange={event => {
              setStatus(event.target.value);
              setPage(0);
            }}>
            <MenuItem value="UNASSIGNED">Unassigned</MenuItem>
            <MenuItem value="ASSIGNED">Assigned</MenuItem>
            <MenuItem value="ALL">All active</MenuItem>
          </TextField>
        )}
      </Stack>
      {!isBatch && !date ? <Alert severity="info">Select a start date to search.</Alert>
        : !current ? <LinearProgress aria-label="Searching" />
        : current.error ? (
          <Alert severity="error" action={<Button onClick={() => setRetry(r => r + 1)}>Retry</Button>}>
            {current.error}
          </Alert>
        ) : (
          <Box sx={{ border: 1, borderColor: 'divider', borderRadius: 2 }}>
            {multiple && rows.length > 0 && (
              <Button size="small" sx={{ ml: 1 }} onClick={togglePage}
                disabled={!fullPage && value.length + missing.length > limit}>
                {fullPage ? 'Deselect this page' : 'Select this page'}
              </Button>
            )}
            {multiple && matches.length > rows.length && matches.length === current.data.totalElements && (
              <Button size="small" onClick={() => onChange([...value, ...remaining])}
                disabled={!remaining.length || value.length + remaining.length > limit}>
                Select all {matches.length} matches
              </Button>
            )}
            {!rows.length && (
              <Typography color="text.secondary" sx={{ p: 2 }}>
                {!isBatch ? 'No matching accounts. Try another filter.'
                  : keyword.trim() ? 'No active batches match. Clear the search or try another code.'
                  : 'No active batches are available. Create or activate a batch in Batch Management.'}
              </Typography>
            )}
            <List disablePadding>
              {rows.map(row => {
                const checked = selected.has(row.id);
                return (
                  <ListItemButton dense key={row.id} selected={checked} onClick={() => toggle(row)}
                    role={multiple ? 'checkbox' : 'radio'} aria-checked={checked}
                    disabled={multiple && !checked && value.length >= limit}>
                    <Indicator checked={checked} tabIndex={-1} disableRipple
                      aria-hidden="true" sx={{ pointerEvents: 'none', pl: 0 }} />
                    <ListItemText primary={label(row)} secondary={details(row)}
                      sx={{ overflowWrap: 'anywhere' }} />
                  </ListItemButton>
                );
              })}
            </List>
            <TablePagination component="div"
              sx={{ '& .MuiTablePagination-toolbar': { flexWrap: 'wrap', justifyContent: 'center', pl: 0 },
                '& .MuiTablePagination-actions': { ml: 0 } }} count={current.data.totalElements}
              page={page} rowsPerPage={size} rowsPerPageOptions={[5, 10, 20, 50]}
              labelRowsPerPage="Rows" onPageChange={(_, next) => setPage(next)}
              onRowsPerPageChange={event => {
                setSize(Number(event.target.value));
                setPage(0);
              }} />
          </Box>
        )}
    </Stack>
  );
}
