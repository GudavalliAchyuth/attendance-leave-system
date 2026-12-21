import { useEffect, useRef, useState } from 'react';
import {
  Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle,
  Checkbox, FormControlLabel, Radio, RadioGroup, LinearProgress, Pagination, Stack, Tab, Tabs, Table, TableBody, TableCell,
  TableContainer, TableHead, TableRow, TextField, Typography, useMediaQuery,
} from '@mui/material';
import { getErrorMessage } from '@/api/apiClient';
import { bulkColumns, emptyBulkRow, MAX_ROWS, templateUrl } from './bulkColumns';
import { parseBulkFile, parseBulkText } from './bulkParser';
import bulkUserService from './bulkUserService';
import BulkRowEditor from './BulkRowEditor';

const PAGE = 5;
const modes = {
  GENERATED: 'Generate unique passwords',
  COMMON: 'One common password',
  INDIVIDUAL: 'Enter individual passwords',
};

function DeliveryDialog({ deliveries, mode, onDone, small }) {
  const [visible, setVisible] = useState(null);
  const [saved, setSaved] = useState(false);
  const common = mode === 'COMMON';
  const label = 'temporary password';
  if (common) return (
    <Dialog open fullWidth maxWidth="sm" onClose={onDone}>
      <DialogTitle>{deliveries.length} accounts created</DialogTitle>
      <DialogContent>
        Share the temporary password privately. Each person requests an email OTP at first sign-in
        and chooses a new password. No email has been sent yet.
        The temporary password expires on {new Date(deliveries[0].expiresAt).toLocaleString()} (local time).
      </DialogContent>
      <DialogActions><Button variant="contained" onClick={onDone}>Done</Button></DialogActions>
    </Dialog>
  );
  return (
    <Dialog open fullScreen={small} fullWidth maxWidth="sm" aria-labelledby="delivery-title"
      onClose={() => setVisible(null)}>
      <DialogTitle id="delivery-title">{deliveries.length} {deliveries.length === 1 ? 'account' : 'accounts'} created</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          <Alert severity="warning">
            Save these {label}s privately before closing. You cannot view them again.
            They expire on {new Date(deliveries[0].expiresAt).toLocaleString()} (local time).
          </Alert>
          <Typography variant="body2">
            Verify each recipient and share only their own temporary password privately.
            {' '}Each person must set a new password at first sign-in. No emails were sent.
          </Typography>
          {deliveries.map(item => (
            <Box key={item.username} sx={{ borderBottom: 1, borderColor: 'divider', pb: 1 }}>
              <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', gap: 1 }}>
                <Typography sx={{ overflowWrap: 'anywhere' }}>{item.username}</Typography>
                <Button aria-expanded={visible === item.username}
                  aria-label={(visible === item.username ? 'Hide ' : 'Show ') + label + ' for ' + item.username}
                  onClick={() => setVisible(visible === item.username ? null : item.username)}>
                  {visible === item.username ? 'Hide' : 'Show'}
                </Button>
              </Stack>
              {visible === item.username && (
                <Box component="code" dir="ltr" sx={{ userSelect: 'all', overflowWrap: 'anywhere' }}>
                  {item.temporaryPassword}
                </Box>
              )}
            </Box>
          ))}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ flexWrap: 'wrap', justifyContent: 'space-between', px: 2 }}>
        <FormControlLabel label={'I saved all ' + label + 's privately'}
          control={<Checkbox checked={saved} onChange={e => {
            setVisible(null);
            setSaved(e.target.checked);
          }} />} />
        <Button variant="contained" disabled={!saved} onClick={onDone}>Done</Button>
      </DialogActions>
    </Dialog>
  );
}

async function downloadErrors(entries, issues) {
  const { default: Papa } = await import('papaparse');
  const data = issues.map(({ row, field, message }) => ({
    Account: row,
    'Source row': entries[row - 1]?.line ?? '',
    Field: field,
    Issue: field === 'password' ? 'Enter a valid initial password.' : message,
  }));
  const csv = Papa.unparse(data, { escapeFormulae: true });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(new Blob(['\uFEFF', csv], { type: 'text/csv;charset=utf-8' }));
  link.download = 'import-errors.csv';
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

export default function BulkImportDialog({ role, onClose, onSaved }) {
  const small = useMediaQuery('(max-width:600px)');
  const [source, setSource] = useState('file');
  const [text, setText] = useState('');
  const [mode, setMode] = useState('GENERATED');
  const [commonPassword, setCommonPassword] = useState('');
  const [deliveries, setDeliveries] = useState(null);
  const [entries, setEntries] = useState([]);
  const [page, setPage] = useState(1);
  const [result, setResult] = useState(null);
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [discard, setDiscard] = useState(false);
  const pending = useRef(null);
  const panel = useRef(null);
  const counter = useRef(0);
  const columns = bulkColumns(role);
  const name = role === 'LEARNER' ? 'learners' : 'trainers';
  const ready = !result?.edited && result?.valid === entries.length && result?.invalid === 0 && entries.length > 0;
  const offset = (page - 1) * PAGE;

  useEffect(() => () => pending.current?.abort(), []);

  function go(nextPage) {
    setPage(nextPage);
    panel.current?.scrollTo(0, 0);
  }

  function changeMode(next) {
    if (pending.current || next === mode) return;
    setMode(next);
    setCommonPassword('');
    edit(entries.map(item => ({ ...item, row: { ...item.row, password: '' } })));
    go(1);
  }

  function edit(next) {
    if (!next.length) {
      setMode('GENERATED');
      setCommonPassword('');
    }
    setResult(null);
    setError('');
    setEntries(next);
  }

  function add() {
    if (entries.length >= MAX_ROWS) return;
    edit([...entries, { id: ++counter.current, row: emptyBulkRow(role) }]);
    go(Math.floor(entries.length / PAGE) + 1);
  }

  async function load(file) {
    if (pending.current) return;
    const job = new AbortController();
    pending.current = job;
    setBusy('Reading rows');
    setError('');
    try {
      const parsed = file ? await parseBulkFile(file, role) : await parseBulkText(text, role);
      if (job.signal.aborted) return;
      edit(parsed.map(entry => ({ ...entry, id: ++counter.current })));
      setText('');
      go(1);
    } catch (e) {
      if (!job.signal.aborted) setError(e.message || 'Unable to read rows.');
    } finally {
      pending.current = null;
      if (!job.signal.aborted) setBusy('');
    }
  }

  async function submit() {
    if (pending.current || !entries.length) return;
    const job = new AbortController();
    pending.current = job;
    setBusy(ready ? 'Creating accounts' : 'Checking rows');
    setError('');
    try {
      const action = ready ? 'confirm' : 'preview';
      const { result: report, deliveries: issued } = await bulkUserService[action](
        role, entries, { mode, commonPassword }, job.signal
      );
      if (job.signal.aborted) return;
      if (ready && report?.created === entries.length) {
        setCommonPassword('');
        setEntries([]);
        setText('');
        setResult(null);
        if (mode === 'INDIVIDUAL') onSaved(report.created);
        else setDeliveries(issued);
        return;
      }
      setResult(report);
      const first = report.issues[0]?.row ?? 1;
      go(Math.floor((first - 1) / PAGE) + 1);
    } catch (e) {
      if (job.signal.aborted) return;
      setResult(null);
      setError(ready
        ? 'Creation could not be confirmed. Check the account list before retrying.'
        : getErrorMessage(e));
      go(ready ? page : 1);
    } finally {
      pending.current = null;
      if (!job.signal.aborted) setBusy('');
    }
  }

  function close() {
    if (pending.current) return;
    if (entries.length || text) setDiscard(true);
    else onClose();
  }

  if (deliveries) {
    return <DeliveryDialog deliveries={deliveries} mode={mode} small={small}
      onDone={() => {
        setDeliveries(null);
        onSaved(deliveries.length);
      }} />;
  }

  return (
    <Dialog open fullWidth fullScreen={small} maxWidth="lg" onClose={close}
      aria-labelledby="bulk-title">
      <DialogTitle id="bulk-title">Import {name}</DialogTitle>
      {busy && <LinearProgress aria-label={busy} />}
      <DialogContent dividers ref={panel} aria-busy={Boolean(busy)}>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          {!entries.length ? (
            <>
              <Typography variant="body2">
                Up to {MAX_ROWS} accounts per import. Choose a password option on the next screen.
              </Typography>
              <Tabs value={source} onChange={(_, value) => { setSource(value); setError(''); }}
                variant="fullWidth" aria-label="Import method">
                <Tab value="file" label="Upload" disabled={Boolean(busy)} />
                <Tab value="paste" label="Paste" disabled={Boolean(busy)} />
                <Tab value="manual" label="Manual" disabled={Boolean(busy)} />
              </Tabs>
              {source !== 'manual' && (
                <Box>
                  <Typography variant="subtitle2">Download a template for {name}</Typography>
                  <Button href={templateUrl(role, 'xlsx')} download>Excel template</Button>
                  <Button href={templateUrl(role, 'csv')} download>CSV template</Button>
                  <Typography variant="body2" color="text.secondary">
                    Include the column headings. Keep codes and phone numbers as text.
                    Use YYYY-MM-DD for dates. Leave passwords out of the spreadsheet.
                  </Typography>
                </Box>
              )}
              {source === 'file' && (
                <Box>
                  <Button component="label" variant="contained" disabled={Boolean(busy)}>
                    Choose file
                    <input hidden type="file" accept=".csv,.xlsx" disabled={Boolean(busy)}
                      onChange={event => {
                        const file = event.target.files?.[0];
                        event.target.value = '';
                        if (file) load(file);
                      }} />
                  </Button>
                  <Typography variant="caption" sx={{ ml: 1 }}>Excel or UTF-8 CSV · 1 MiB max</Typography>
                </Box>
              )}
              {source === 'paste' && (
                <>
                  <TextField multiline minRows={5} maxRows={12} label="Spreadsheet rows with headings"
                    value={text} onChange={e => setText(e.target.value)} disabled={Boolean(busy)}
                    placeholder={columns.map(col => col.label).join('  ')} />
                  <Box><Button variant="contained" disabled={Boolean(busy) || !text.trim()}
                    onClick={() => load()}>Read rows</Button></Box>
                </>
              )}
              {source === 'manual' && (
                <Box><Button variant="contained" onClick={add}>Enter accounts</Button></Box>
              )}
            </>
          ) : ready ? (
            <>
              <Alert severity="success">
                {entries.length} validated. No accounts created yet. Review the list before confirming.
                {' '}{modes[mode]} · 24-hour expiry · Password change required at first sign-in.
                {mode === 'COMMON' && ' Each person needs a separate inbox for email verification.'}
              </Alert>
              <TableContainer className="adaptive-list width-1180">
                <Table size="small" aria-label="Import preview">
                  <TableHead><TableRow>
                    <TableCell>#</TableCell>
                    {columns.map(col => <TableCell key={col.key}>{col.label}</TableCell>)}
                  </TableRow></TableHead>
                  <TableBody>
                    {entries.map(({ id, row }, i) => (
                      <TableRow key={id}>
                        <TableCell data-label="Row">{i + 1}</TableCell>
                        {columns.map(col => (
                          <TableCell key={col.key} data-label={col.label} sx={{ overflowWrap: 'anywhere', minWidth: 100 }}>
                            {row[col.key] || '—'}
                          </TableCell>
                        ))}
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            </>
          ) : (
            <>
              {result?.invalid > 0 && (
                <Alert severity="error">
                  {result.edited
                    ? 'Rows changed. Preview again to refresh the remaining errors.'
                    : result.invalid + ' invalid, ' + result.valid + ' valid. No accounts created.'}
                  Correct all flagged rows and preview again.
                  <Button size="small" color="inherit" disabled={Boolean(result.edited)} onClick={() =>
                    downloadErrors(entries, result.issues).catch(() => setError('Download failed.'))}>
                    Download errors
                  </Button>
                </Alert>
              )}
              <Stack spacing={1}>
                <Typography variant="subtitle2" id="password-option">Temporary passwords</Typography>
                <RadioGroup row value={mode} aria-labelledby="password-option"
                  onChange={e => changeMode(e.target.value)}>
                  {Object.entries(modes).map(([key, label]) => (
                    <FormControlLabel key={key} value={key} label={label}
                      disabled={Boolean(busy)} control={<Radio size="small" />} />
                  ))}
                </RadioGroup>
                {mode === 'COMMON' && (
                  <TextField label="Common temporary password" required type="password" size="small"
                    disabled={Boolean(busy)} autoComplete="new-password" value={commonPassword}
                    helperText="12+ characters, up to 72 UTF-8 bytes. Enter once for the entire import."
                    onChange={e => {
                      setCommonPassword(e.target.value);
                      setResult(null);
                      setError('');
                    }} />
                )}
                <Alert severity="info">
                  {mode === 'COMMON' && 'Confirm each address belongs to the intended user. It will be used for first sign-in and future email OTP login.'}
                  {mode === 'GENERATED' && 'After creation, save each unique password from the one-time results screen.'}
                  {mode === 'INDIVIDUAL' && 'Enter a different password for each user. Save them privately before confirming.'}
                  {' '}Passwords expire in 24 hours. Each user must change theirs at first sign-in.
                  {mode !== 'GENERATED' && ' Switching options clears the passwords you entered.'}
                </Alert>
                <Typography variant="body2">
                  {entries.length} of {MAX_ROWS} accounts. Preview checks every page.
                </Typography>
              </Stack>
              <Box component="fieldset" disabled={Boolean(busy)} sx={{ border: 0, p: 0, m: 0, minWidth: 0 }}>
                <Stack spacing={2}>
                  {entries.slice(offset, offset + PAGE).map((entry, i) => (
                    <BulkRowEditor key={entry.id} individual={mode === 'INDIVIDUAL'} role={role} entry={entry} number={offset + i + 1}
                      issues={result?.issues.filter(issue => issue.row === offset + i + 1) ?? []}
                      onEdit={(key, value) => {
                        setEntries(entries.map(item => item !== entry ? item : {
                          ...item, row: { ...item.row, [key]: value },
                        }));
                        setResult(previous => previous && ({
                          ...previous,
                          edited: true,
                          issues: previous.issues.filter(issue =>
                            issue.row !== offset + i + 1 || issue.field !== key),
                        }));
                        setError('');
                      }}
                      onRemove={() => {
                        edit(entries.filter(item => item !== entry));
                        go(Math.max(1, Math.min(page, Math.ceil((entries.length - 1) / PAGE))));
                      }} />
                  ))}
                  <Box><Button onClick={add} disabled={entries.length >= MAX_ROWS}>Add row</Button></Box>
                </Stack>
              </Box>
              {entries.length > PAGE && (
                <Pagination count={Math.ceil(entries.length / PAGE)} page={page}
                  disabled={Boolean(busy)} onChange={(_, value) => go(value)} />
              )}
            </>
          )}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ flexWrap: 'wrap', gap: 1 }}>
        <Button disabled={Boolean(busy)} onClick={close}>Cancel</Button>
        {ready && <Button disabled={Boolean(busy)} onClick={() => { setResult(null); go(1); }}>Edit rows</Button>}
        {entries.length > 0 && (
          <Button variant="contained" disabled={Boolean(busy)} onClick={submit}>
            {busy || (ready ? 'Create ' + entries.length + (entries.length === 1 ? ' account' : ' accounts') : 'Preview')}
          </Button>
        )}
      </DialogActions>
      <Dialog open={discard} onClose={() => setDiscard(false)} aria-labelledby="discard-title">
        <DialogTitle id="discard-title">Discard this import?</DialogTitle>
        <DialogActions>
          <Button onClick={() => setDiscard(false)}>Keep editing</Button>
          <Button color="error" onClick={onClose}>Discard</Button>
        </DialogActions>
      </Dialog>
    </Dialog>
  );
}
