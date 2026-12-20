import { useState } from 'react';
import leaveService from '@/services/leaveService';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Stack,
  Typography,
} from '@mui/material';

import dayjs from 'dayjs';

import LeaveStatusChip
  from '@/features/leaves/LeaveStatusChip';

function formatTimestamp(value) {
  return value
    ? dayjs(value).format('DD MMM YYYY, HH:mm')
    : '—';
}

function DetailItem({ label, value }) {
  return (
    <Box>
      <Typography
        variant="caption"
        color="text.secondary"
      >
        {label}
      </Typography>

      <Typography
        variant="body1"
        fontWeight={500}
        sx={{
          whiteSpace: 'pre-wrap',
          overflowWrap: 'anywhere',
        }}
      >
        {value ?? '—'}
      </Typography>
    </Box>
  );
}

export default function LeaveDetailsDialog({
  application,
  onClose,
}) {
  const [downloading, setDownloading] = useState(false);
  const [failed, setFailed] = useState(false);
  if (!application) return null;

  async function download() {
    setDownloading(true);
    setFailed(false);
    try {
      await leaveService.downloadDocument(application.id);
    } catch {
      setFailed(true);
    } finally {
      setDownloading(false);
    }
  }

  const approval = application.approval;

  const details = [
    ['Application ID', application.id],
    ['Learner Name', application.learner?.fullName],
    ['Learner Code', application.learner?.learnerCode],
    [
      'Leave Type',
      application.leaveType === 'HALF_DAY'
        ? 'Half-day Leave'
        : 'Full-day Leave',
    ],
    ['From Date', application.fromDate],
    ['To Date', application.toDate],
    ['Calendar Days', application.calendarDays],
    ['Requested Leave Days', application.requestedLeaveDays],
    ['Submitted At', formatTimestamp(application.submittedAt)],
    ['Last Updated', formatTimestamp(application.updatedAt)],
    [
      'Supporting Document',
      application.supportingDocumentAvailable
        ? 'Available'
        : 'Not Provided',
    ],
  ];

  return (
    <Dialog
      open
      fullWidth
      maxWidth="md"
      onClose={onClose}
      aria-labelledby="leave-details-title"
    >
      <DialogTitle id="leave-details-title">
        Leave Application Details
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={3}>
          {application.supportingDocumentAvailable && (
            <Button variant="outlined" onClick={download} disabled={downloading}>
              {downloading ? 'Downloading…' : 'Download supporting document'}
            </Button>
          )}
          {failed && <Alert severity="error">Document unavailable or access denied.</Alert>}
          <Stack
            direction="row"
            useFlexGap
            flexWrap="wrap"
            gap={1.5}
            justifyContent="space-between"
            alignItems="center"
          >
            <Typography variant="h6" sx={{ minWidth: 0, overflowWrap: 'anywhere' }}>
              Application #{application.id}
            </Typography>

            <LeaveStatusChip
              status={application.status}
            />
          </Stack>

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: {
                xs: '1fr',
                sm: 'repeat(2, minmax(0, 1fr))',
              },
              gap: 2,
            }}
          >
            {details.map(([label, value]) => (
              <DetailItem
                key={label}
                label={label}
                value={value}
              />
            ))}
          </Box>

          <Divider />

          <Typography
            variant="h6"
            fontWeight={600}
          >
            Reason for Leave
          </Typography>

          <Box
            sx={{
              p: 2,
              bgcolor: 'background.default',
              borderRadius: 2,
              border: 1,
              borderColor: 'divider',
              whiteSpace: 'pre-wrap',
              overflowWrap: 'anywhere',
            }}
          >
            {application.reason || '—'}
          </Box>

          <Divider />

          <Typography variant="h6">
            Review Information
          </Typography>

          {approval ? (
            <Stack spacing={2}>
              <LeaveStatusChip
                status={approval.decision}
              />

              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: {
                    xs: '1fr',
                    sm: '1fr 1fr',
                  },
                  gap: 2,
                }}
              >
                <DetailItem
                  label="Reviewed By"
                  value={approval.reviewedByName}
                />

                <DetailItem
                  label="Reviewer Role"
                  value={approval.reviewerRole}
                />

                <DetailItem
                  label="Reviewed At"
                  value={formatTimestamp(
                    approval.reviewedAt
                  )}
                />
              </Box>

              <DetailItem
                label="Reviewer Remarks"
                value={approval.remarks || 'No remarks provided.'}
              />
            </Stack>
          ) : (
            <Typography
              variant="body2"
              color="text.secondary"
            >
              {application.status === 'CANCELLED'
                ? 'This application was cancelled.'
                : 'No review decision has been recorded.'}
            </Typography>
          )}
        </Stack>
      </DialogContent>

      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose}>
          Close
        </Button>
      </DialogActions>
    </Dialog>
  );
}