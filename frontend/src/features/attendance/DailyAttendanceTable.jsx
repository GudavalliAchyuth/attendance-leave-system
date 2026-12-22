import './dailyAttendanceLayout.css';
import { useState } from 'react';

import {
  Alert,
  Button,
  Card,
  CardContent,
  IconButton,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';

import {
  EditOutlined,
  CheckCircleOutlined,
  SaveOutlined,
} from '@mui/icons-material';

import AttendanceStatusChip
  from '@/features/attendance/AttendanceStatusChip';

const STATUSES = [
  'PRESENT',
  'ABSENT',
  'LATE',
];

export default function DailyAttendanceTable({
  records = [],
  markingAllowed = false,
  correctionAllowed = false,
  drafts = {},
  onDraftsChange,
  onSave,
  onCorrect,
  saving = false,
}) {
  const [keyword, setKeyword] = useState('');

  const [statusFilter, setStatusFilter] = useState('ALL');

  function canMark(record) {
    const leaveFraction = Number(
      record.leaveFraction ?? 0
    );

    return (
      markingAllowed &&
      record.status === 'PENDING' &&
      record.learner?.active === true &&
      (
        record.id == null ||
        leaveFraction === 0.5
      ) &&
      (
        record.leaveApplicationId == null ||
        leaveFraction === 0.5
      )
    );
  }

  function canCorrect(record) {
    return (
      correctionAllowed &&
      record.id != null &&
      record.version != null &&
      STATUSES.includes(record.status) &&
      Number(record.leaveFraction ?? 0) < 1
    );
  }

  const search = keyword.trim().toLowerCase();
  const filteredRecords = records.filter((record) =>
    (statusFilter === 'ALL' || record.status === statusFilter) &&
    `${record.learner?.fullName ?? ''} ${
      record.learner?.learnerCode ?? ''
    }`
      .toLowerCase()
      .includes(search)
  );

  const eligibleRecords = records.filter(canMark);

  const selectedCount = eligibleRecords.filter(
    (record) =>
      STATUSES.includes(
        drafts[record.learner.id]?.status
      )
  ).length;

  const visibleEligible = filteredRecords.filter(canMark);
  const visibleSelected = visibleEligible.filter((row) =>
    STATUSES.includes(drafts[row.learner.id]?.status)
  ).length;
  const hiddenSelected = selectedCount - visibleSelected;

  function updateDraft(learnerId, field, value) {
    onDraftsChange((previous) => ({
      ...previous,
      [learnerId]: {
        ...previous[learnerId],
        [field]: value,
      },
    }));
  }

  function markAllPresent() {
    onDraftsChange((previous) => {
      const next = { ...previous };

      visibleEligible.forEach((record) => {
        const id = record.learner.id;

        if (!STATUSES.includes(next[id]?.status)) {
          next[id] = {
            ...next[id],
            status: 'PRESENT',
          };
        }
      });

      return next;
    });
  }

  return (
    <Card className="daily-roll">
      <CardContent>
        <Stack spacing={2}>
          <Stack
            className="daily-tools"
            useFlexGap
            direction={{ xs: 'column', md: 'row' }}
            spacing={2}
          >
            <TextField
              fullWidth
              label="Search Learners"
              placeholder="Name or learner code"
              value={keyword}
              onChange={(event) =>
                setKeyword(event.target.value)
              }
            />

            <TextField select label="Recorded status" value={statusFilter}
              sx={{ minWidth: 170 }} onChange={(event) => setStatusFilter(event.target.value)}>
              <MenuItem value="ALL">All statuses</MenuItem>
              {[...STATUSES, 'ON_LEAVE', 'PENDING'].map((item) => (
                <MenuItem key={item} value={item}>{item.replaceAll('_', ' ')}</MenuItem>
              ))}
            </TextField>
            <Button onClick={() => { setKeyword(''); setStatusFilter('ALL'); }}
              disabled={!keyword && statusFilter === 'ALL'}>Reset filters</Button>
          </Stack>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
            <Button
              variant="outlined"
              startIcon={<CheckCircleOutlined />}
              disabled={
                saving ||
                visibleSelected === visibleEligible.length
              }
              onClick={markAllPresent}
              sx={{ whiteSpace: 'normal' }}
            >
              Mark visible unselected as present
            </Button>

            <Button
              disabled={
                saving || !Object.keys(drafts).length
              }
              onClick={() => onDraftsChange({})}
            >
              Clear all drafts
            </Button>
          </Stack>

          {hiddenSelected > 0 && (
            <Alert severity="warning">
              {hiddenSelected} selected outside this view. Saving includes all {selectedCount} selected learners.
              Reset filters to review everyone.
            </Alert>
          )}
          <Alert severity="info">
            {selectedCount} of {eligibleRecords.length}
            {' '}eligible unrecorded learners selected.
            Existing attendance must be changed through
            the correction workflow.
          </Alert>
        </Stack>
      </CardContent>

      <TableContainer className="daily-list">
        <Table aria-label="Daily attendance">
          <TableHead>
            <TableRow>
              <TableCell>Learner</TableCell>
              <TableCell>Current Status</TableCell>
              <TableCell>Mark Attendance</TableCell>
              <TableCell>Remarks</TableCell>
              <TableCell>Marked By</TableCell>
              <TableCell align="right">
                Actions
              </TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {filteredRecords.map((record) => {
              const learnerId = record.learner.id;
              const draft = drafts[learnerId] ?? {};
              const editable = canMark(record);

              return (
                <TableRow key={learnerId} hover>
                  <TableCell data-label="Learner">
                    <Typography fontWeight={600}>
                      {record.learner.fullName}
                    </Typography>

                    <Typography
                      variant="caption"
                      color="text.secondary"
                    >
                      {record.learner.learnerCode}
                    </Typography>
                  </TableCell>

                  <TableCell data-label="Current status">
                    <AttendanceStatusChip
                      status={record.status}
                      leaveFraction={record.leaveFraction}
                    />
                  </TableCell>

                  <TableCell data-label="Mark attendance">
                    {editable ? (
                      <TextField
                        select
                        size="small"
                        value={draft.status ?? ''}
                        disabled={saving}
                        onChange={(event) =>
                          updateDraft(
                            learnerId,
                            'status',
                            event.target.value
                          )
                        }
                        slotProps={{
                          select: {
                            displayEmpty: true,
                          },
                          htmlInput: {
                            'aria-label':
                              `Attendance for ${record.learner.fullName}`,
                          },
                        }}
                        fullWidth
                      >
                        <MenuItem value="">
                          Not selected
                        </MenuItem>

                        <MenuItem value="PRESENT">
                          Present
                        </MenuItem>

                        <MenuItem value="ABSENT">
                          Absent
                        </MenuItem>

                        <MenuItem value="LATE">
                          Late
                        </MenuItem>
                      </TextField>
                    ) : (
                      <Typography
                        variant="body2"
                        color="text.secondary"
                      >
                        {record.id != null
                          ? 'Recorded'
                          : 'Unavailable'}
                      </Typography>
                    )}
                  </TableCell>

                  <TableCell data-label="Remarks">
                    {editable ? (
                      <TextField
                        size="small"
                        placeholder="Optional remarks"
                        value={draft.remarks ?? ''}
                        disabled={saving}
                        onChange={(event) =>
                          updateDraft(
                            learnerId,
                            'remarks',
                            event.target.value
                          )
                        }
                        slotProps={{
                          htmlInput: {
                            maxLength: 1000,
                            'aria-label':
                              `Remarks for ${record.learner.fullName}`,
                          },
                        }}
                        fullWidth
                      />
                    ) : (
                      <Typography
                        variant="body2"
                        sx={{
                          maxWidth: 250,
                          overflowWrap: 'anywhere',
                        }}
                      >
                        {record.remarks || '—'}
                      </Typography>
                    )}
                  </TableCell>

                  <TableCell data-label="Marked by">
                    {record.markedByName || '—'}
                  </TableCell>

                  <TableCell data-label="Actions" align="right">
                    {canCorrect(record) && (
                      <Tooltip title="Correct attendance">
                        <IconButton
                          color="primary"
                          size="small"
                          disabled={saving}
                          aria-label="Correct attendance"
                          onClick={() => onCorrect(record)}
                        >
                          <EditOutlined fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    )}
                  </TableCell>
                </TableRow>
              );
            })}

            {filteredRecords.length === 0 && (
              <TableRow>
                <TableCell
                  colSpan={6}
                  align="center"
                  sx={{ py: 5 }}
                >
                  No matching attendance records found.
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>

      <CardContent>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          justifyContent="space-between"
          alignItems={{ xs: 'stretch', sm: 'center' }}
          spacing={2}
        >
          <Typography
            variant="body2"
            color="text.secondary"
          >
            {filteredRecords.length} of {records.length}
            {' '}learners displayed
          </Typography>

          <Button
            variant="contained"
            startIcon={<SaveOutlined />}
            disabled={
              saving ||
              !markingAllowed ||
              selectedCount === 0
            }
            onClick={() => {
              const entries = eligibleRecords
                .filter((record) =>
                  STATUSES.includes(
                    drafts[record.learner.id]?.status
                  )
                )
                .map((record) => ({
                  learnerId: record.learner.id,
                  status: drafts[record.learner.id].status,
                  remarks:
                    drafts[record.learner.id]
                      .remarks?.trim() || null,
                }));

              onSave(entries);
            }}
          >
            {saving
              ? 'Saving Attendance...'
              : `Save Attendance (${selectedCount})`}
          </Button>
        </Stack>
      </CardContent>
    </Card>
  );
}
