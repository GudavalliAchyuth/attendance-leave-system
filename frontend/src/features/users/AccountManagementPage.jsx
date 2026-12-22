import batchService from '@/services/batchService';
import { lazy, Suspense, useEffect, useState } from 'react';

import {
  Alert,
  Avatar,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  IconButton,
  InputAdornment,
  LinearProgress,
  MenuItem,
  Snackbar,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';

import {
  AddOutlined,
  EditOutlined,
  SearchOutlined,
  RefreshOutlined,
  PersonOffOutlined,
  PersonAddAltOutlined,
  VisibilityOutlined,
} from '@mui/icons-material';

import PageHeader from '@/components/common/PageHeader';
import ConfirmDialog from '@/components/common/ConfirmDialog';

import AccountFormDialog from '@/features/users/AccountFormDialog';

import accountService from '@/services/accountService';
import apiClient, { getErrorMessage } from '@/api/apiClient';

import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
} from '@mui/material';

const BulkImportDialog = lazy(() => import('./bulk/BulkImportDialog'));

function ApproveEmail({ user }) {
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [replacement, setReplacement] = useState('');
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);

  async function approve() {
    if (busy) return;
    setError('');
    setBusy(true);
    try {
      await apiClient.post('/users/bulk/temporary/' + user.id + '/approve-email', {
        email: user.email, replacement: replacement || null,
      });
      setDone(true);
      setOpen(false);
    } catch (e) {
      setError(getErrorMessage(e));
    } finally {
      setReplacement('');
      setBusy(false);
    }
  }

  if (done) return <Alert severity="success">Email approved. The user can request an OTP at sign-in.</Alert>;
  if (!open) return <Button variant="outlined" onClick={() => setOpen(true)}>Set up email OTP</Button>;
  return (
    <Stack spacing={2}>
      <Alert severity="warning" sx={{ overflowWrap: 'anywhere' }}>
        Confirm that {user.email} belongs to {user.username}. Anyone with access to this inbox
        can sign in after initial setup. Approving it cancels outstanding OTPs.
      </Alert>
      <TextField label="Replacement temporary password (optional)" autoComplete="new-password"
        type="password" disabled={busy} value={replacement} onChange={e => setReplacement(e.target.value)}
        helperText="Only for pending shared-password accounts. A new password is valid for 24 hours. Leave blank to keep the current password." />
      {error && <Alert severity="error">{error}</Alert>}
      <Button disabled={busy} variant="contained" onClick={approve}>I verified this inbox. Approve email</Button>
      <Button disabled={busy} onClick={() => { setOpen(false); setReplacement(''); setError(''); }}>Cancel</Button>
    </Stack>
  );
}

function CurrentCourse({ batchId }) {
  const [course, setCourse] = useState('Loading…');

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    batchService.getBatch(batchId, { signal })
      .then(batch => {
        if (!signal.aborted) setCourse(batch?.courseName || 'Not listed');
      })
      .catch(() => {
        if (!signal.aborted) setCourse('Unavailable. Reopen details to retry.');
      });
    return () => controller.abort();
  }, [batchId]);

  return <span role="status">{course}</span>;
}

function AccountDetailsDialog({
  account,
  role,
  onClose,
}) {
  const isLearner = role === 'LEARNER';

  const fields = [
    ['Full name', account.user?.fullName],
    ['Username', account.user?.username],
    ['Email', account.user?.email],
    ['Phone', account.user?.phone],
    [
      isLearner ? 'Learner code' : 'Trainer code',
      isLearner
        ? account.learnerCode
        : account.trainerCode,
    ],
    [
      isLearner ? 'Institution' : 'Specialization',
      isLearner
        ? account.institution
        : account.specialization,
    ],
    [
      isLearner ? 'Enrollment date' : 'Joining date',
      isLearner
        ? account.enrollmentDate
        : account.joiningDate,
    ],
    [
      isLearner ? 'Current batch' : 'Assigned batches',
      isLearner
        ? account.currentBatchName || 'Unassigned'
        : account.currentBatchIds?.length ?? 0,
    ],
    ...(isLearner ? [[
      'Course name',
      account.currentBatchId != null
        ? <CurrentCourse key={account.currentBatchId} batchId={account.currentBatchId} />
        : 'No current batch',
    ]] : []),
    [
      'Account status',
      account.user?.active ? 'Active' : 'Inactive',
    ],
  ];

  return (
    <Dialog
      open
      onClose={onClose}
      fullWidth
      maxWidth="sm"
      aria-labelledby="account-details-title"
    >
      <DialogTitle id="account-details-title">
        Account Details
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={2}>
          {fields.map(([label, value]) => (
            <Box
              key={label}
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: '1fr',
                  sm: '160px minmax(0, 1fr)',
                },
                gap: 1,
              }}
            >
              <Typography
                variant="body2"
                color="text.secondary"
              >
                {label}
              </Typography>

              <Typography
                variant="body2"
                fontWeight={500}
                sx={{ overflowWrap: 'anywhere' }}
              >
                {value ?? '—'}
              </Typography>
            </Box>
          ))}
          {account.user?.active && <ApproveEmail user={account.user} />}
        </Stack>
      </DialogContent>

      <DialogActions>
        <Button onClick={onClose}>
          Close
        </Button>
      </DialogActions>
    </Dialog>
  );
}

export default function AccountManagementPage({
  role,
}) {
  const isLearner = role === 'LEARNER';

  const roleName = isLearner
    ? 'Learner'
    : 'Trainer';

  const [bulkRole, setBulkRole] = useState(null);
  const [accounts, setAccounts] = useState([]);
  const [totalElements, setTotalElements] = useState(0);

  const [keyword, setKeyword] = useState('');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(20);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  const [form, setForm] = useState(null);
  const [details, setDetails] = useState(null);

  const [statusAccount, setStatusAccount] = useState(null);
  const [statusLoading, setStatusLoading] = useState(false);
  const [statusError, setStatusError] = useState('');

  const [successMessage, setSuccessMessage] = useState('');

  useEffect(() => {
    const timer = setTimeout(() => {
      setPage(0);
      setSearch(keyword.trim());
    }, 400);

    return () => clearTimeout(timer);
  }, [keyword]);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;

    async function loadAccounts() {
      setLoading(true);
      setError('');
      setAccounts([]);

      const params = {
        keyword: search,
        page,
        size: pageSize,
      };

      if (statusFilter !== 'ALL') {
        params.active = statusFilter === 'ACTIVE';
      }

      try {
        const result =
          await accountService.getAccounts(
            role,
            params,
            {
              signal: controller.signal,
            }
          );

        if (!active) return;

        const total = result.totalElements ?? 0;

        const lastPage = Math.max(
          0,
          Math.ceil(total / pageSize) - 1
        );

        setTotalElements(total);

        if (page > lastPage) {
          setPage(lastPage);
          return;
        }

        setAccounts(result.content ?? []);
      } catch (requestError) {
        if (
          active &&
          !controller.signal.aborted
        ) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadAccounts();

    return () => {
      active = false;
      controller.abort();
    };
  }, [
    role,
    search,
    statusFilter,
    page,
    pageSize,
    reloadKey,
  ]);

  function refreshAccounts() {
    setReloadKey((previous) => previous + 1);
  }

  function handleSaved(message) {
    setForm(null);
    setSuccessMessage(message);
    refreshAccounts();
  }

  function openStatusDialog(account) {
    setStatusError('');
    setStatusAccount(account);
  }

  function closeStatusDialog() {
    if (!statusLoading) {
      setStatusAccount(null);
      setStatusError('');
    }
  }

  async function confirmStatusChange() {
    if (!statusAccount || statusLoading) {
      return;
    }

    setStatusLoading(true);
    setStatusError('');

    const newStatus = !statusAccount.user.active;

    try {
      await accountService.updateAccountStatus(
        statusAccount.user.id,
        newStatus
      );

      setSuccessMessage(
        `${roleName} account ${
          newStatus ? 'activated' : 'deactivated'
        } successfully.`
      );

      setStatusAccount(null);
      refreshAccounts();
    } catch (requestError) {
      setStatusError(
        getErrorMessage(requestError)
      );
    } finally {
      setStatusLoading(false);
    }
  }

  return (
    <Stack spacing={3}>
      <PageHeader
        title={`${roleName} Management`}
        description={
          `Create, view and manage ${roleName.toLowerCase()} accounts.`
        }
        actions={
          <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1, alignItems: 'center' }}>
            <Button
              variant="outlined"
              startIcon={<RefreshOutlined />}
              onClick={refreshAccounts}
              disabled={loading}
            >
              Refresh
            </Button>

            <Button
              variant="contained"
              startIcon={<AddOutlined />}
              onClick={() =>
                setForm({
                  account: null,
                })
              }
            >
              Add {roleName}
            </Button>
            <Button variant="outlined" onClick={() => setBulkRole(role)}>
              Bulk Import
            </Button>
          </Box>
        }
      />

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={refreshAccounts}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      <Card>
        <CardContent>
          <Stack className="filter-controls" direction="row" useFlexGap spacing={2}>
            <TextField
              label={`Search ${roleName.toLowerCase()}s`}
              placeholder="Name, username, email or code"
              value={keyword}
              onChange={(event) =>
                setKeyword(event.target.value)
              }
              fullWidth
              slotProps={{
                input: {
                  startAdornment: (
                    <InputAdornment position="start">
                      <SearchOutlined />
                    </InputAdornment>
                  ),
                },
              }}
            />

            <TextField
              select
              label="Account Status"
              value={statusFilter}
              onChange={(event) => {
                setStatusFilter(event.target.value);
                setPage(0);
              }}
              sx={{
                minWidth: {
                  sm: 180,
                },
              }}
            >
              <MenuItem value="ALL">
                All accounts
              </MenuItem>

              <MenuItem value="ACTIVE">
                Active
              </MenuItem>

              <MenuItem value="INACTIVE">
                Inactive
              </MenuItem>
            </TextField>

            <Button
              variant="text"
              onClick={() => {
                setKeyword('');
                setSearch('');
                setStatusFilter('ALL');
                setPage(0);
              }}
            >
              Clear
            </Button>
          </Stack>
        </CardContent>

        {loading && <LinearProgress />}

        <TableContainer className="adaptive-list width-980">
          <Table sx={{ minWidth: 850 }}>
            <TableHead>
              <TableRow>
                <TableCell>{roleName}</TableCell>
                <TableCell>Code</TableCell>
                <TableCell>Email</TableCell>

                <TableCell>
                  {isLearner
                    ? 'Current Batch'
                    : 'Specialization'}
                </TableCell>

                <TableCell>Status</TableCell>

                <TableCell align="right">
                  Actions
                </TableCell>
              </TableRow>
            </TableHead>

            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell
                    colSpan={6}
                    align="center"
                    sx={{ py: 6 }}
                  >
                    <CircularProgress size={28} />

                    <Typography
                      variant="body2"
                      color="text.secondary"
                      sx={{ mt: 2 }}
                    >
                      Loading accounts...
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : accounts.length === 0 ? (
                <TableRow>
                  <TableCell
                    colSpan={6}
                    align="center"
                    sx={{ py: 6 }}
                  >
                    <Typography color="text.secondary">
                      {error
                        ? 'Accounts could not be loaded.'
                        : `No ${roleName.toLowerCase()} accounts found.`}
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                accounts.map((account) => (
                  <TableRow
                    key={account.id}
                    hover
                  >
                    <TableCell data-label={roleName}>
                      <Stack
                        direction="row"
                        spacing={1.5}
                        alignItems="center"
                      >
                        <Avatar
                          sx={{
                            bgcolor: 'primary.main',
                            width: 36,
                            height: 36,
                            fontSize: '0.9rem',
                          }}
                        >
                          {account.user?.fullName
                            ?.charAt(0)
                            ?.toUpperCase() || 'U'}
                        </Avatar>

                        <Box>
                          <Typography
                            variant="body2"
                            fontWeight={600}
                          >
                            {account.user?.fullName}
                          </Typography>

                          <Typography
                            variant="caption"
                            color="text.secondary"
                          >
                            @{account.user?.username}
                          </Typography>
                        </Box>
                      </Stack>
                    </TableCell>

                    <TableCell data-label="Code">
                      {isLearner
                        ? account.learnerCode
                        : account.trainerCode}
                    </TableCell>

                    <TableCell data-label="Email">
                      {account.user?.email}
                    </TableCell>

                    <TableCell data-label={isLearner ? 'Current Batch' : 'Specialization'}>
                      {isLearner
                        ? account.currentBatchName ||
                          'Unassigned'
                        : account.specialization || '—'}
                    </TableCell>

                    <TableCell data-label="Status">
                      <Chip
                        label={
                          account.user?.active
                            ? 'Active'
                            : 'Inactive'
                        }
                        color={
                          account.user?.active
                            ? 'success'
                            : 'default'
                        }
                        size="small"
                        variant="outlined"
                      />
                    </TableCell>

                    <TableCell data-label="Actions" align="right">
                      <Stack
                        direction="row"
                        spacing={0.5}
                        justifyContent="flex-end"
                      >
                        <Tooltip title="View details">
                          <IconButton
                            size="small"
                            aria-label="View account details"
                            onClick={() =>
                              setDetails(account)
                            }
                          >
                            <VisibilityOutlined
                              fontSize="small"
                            />
                          </IconButton>
                        </Tooltip>

                        <Tooltip title="Edit account">
                          <IconButton
                            size="small"
                            color="primary"
                            aria-label="Edit account"
                            onClick={() =>
                              setForm({ account })
                            }
                          >
                            <EditOutlined
                              fontSize="small"
                            />
                          </IconButton>
                        </Tooltip>

                        <Tooltip
                          title={
                            account.user?.active
                              ? 'Deactivate account'
                              : 'Activate account'
                          }
                        >
                          <IconButton
                            size="small"
                            color={
                              account.user?.active
                                ? 'error'
                                : 'success'
                            }
                            aria-label={
                              account.user?.active
                                ? 'Deactivate account'
                                : 'Activate account'
                            }
                            onClick={() =>
                              openStatusDialog(account)
                            }
                          >
                            {account.user?.active
                              ? (
                                <PersonOffOutlined
                                  fontSize="small"
                                />
                              )
                              : (
                                <PersonAddAltOutlined
                                  fontSize="small"
                                />
                              )}
                          </IconButton>
                        </Tooltip>
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>

        <TablePagination
          component="div"
          count={totalElements}
          page={page}
          rowsPerPage={pageSize}
          rowsPerPageOptions={[10, 20, 50, 100]}
          onPageChange={(_, nextPage) =>
            setPage(nextPage)
          }
          onRowsPerPageChange={(event) => {
            setPageSize(Number(event.target.value));
            setPage(0);
          }}
        />
      </Card>

      {bulkRole === role && (
        <Suspense fallback={<LinearProgress aria-label="Opening bulk import" />}>
          <BulkImportDialog
            key={role}
            role={role}
            onClose={() => setBulkRole(null)}
            onSaved={(count) => {
              setBulkRole(null);
              setPage(0);
              setKeyword('');
              setSearch('');
              setStatusFilter('ALL');
              handleSaved(`Created ${count} ${roleName.toLowerCase()} account${count === 1 ? '' : 's'}.`);
            }}
          />
        </Suspense>
      )}

      {form && (
        <AccountFormDialog
          key={
            form.account
              ? `edit-${form.account.id}`
              : 'create'
          }
          role={role}
          account={form.account}
          onClose={() => setForm(null)}
          onSaved={handleSaved}
        />
      )}

      {details && (
        <AccountDetailsDialog
          account={details}
          role={role}
          onClose={() => setDetails(null)}
        />
      )}

      <ConfirmDialog
        open={Boolean(statusAccount)}
        title={
          statusAccount?.user?.active
            ? 'Deactivate account?'
            : 'Activate account?'
        }
        message={
          statusAccount?.user?.active
            ? `Deactivate ${statusAccount.user.fullName}'s account? They will no longer be able to sign in. Existing records will be preserved.`
            : `Activate ${statusAccount?.user?.fullName || ''}'s account and restore their access?`
        }
        confirmLabel={
          statusAccount?.user?.active
            ? 'Deactivate'
            : 'Activate'
        }
        confirmColor={
          statusAccount?.user?.active
            ? 'error'
            : 'success'
        }
        loading={statusLoading}
        error={statusError}
        onClose={closeStatusDialog}
        onConfirm={confirmStatusChange}
      />

      <Snackbar
        open={Boolean(successMessage)}
        autoHideDuration={4000}
        onClose={() => setSuccessMessage('')}
        anchorOrigin={{
          vertical: 'bottom',
          horizontal: 'right',
        }}
      >
        <Alert
          severity="success"
          variant="filled"
          onClose={() => setSuccessMessage('')}
        >
          {successMessage}
        </Alert>
      </Snackbar>
    </Stack>
  );
}
