import './individualLayout.css';
import {
  Box,
  Card,
  CardContent,
  Chip,
  Divider,
  Stack,
  Typography,
} from '@mui/material';

import {
  DescriptionOutlined,
  EventAvailableOutlined,
  CheckCircleOutlined,
  CancelOutlined,
  AccessTimeOutlined,
  EventBusyOutlined,
} from '@mui/icons-material';

import ReportLeaveHistory from './ReportLeaveHistory';

import KpiCard from '@/components/common/KpiCard';

import LearnerReportTable
  from '@/features/reports/LearnerReportTable';

import DailyReportTable
  from '@/features/reports/DailyReportTable';

export default function IndividualReportDetails({
  report,
  page = 0,
  pageSize = 20,
  loading = false,
  onPageChange,
  onPageSizeChange,
}) {
  if (!report) return null;

  const learner = report.learner;
  const leave = report.leaveSummary;

  const leaveMetrics = [
    {
      title: 'Total Applications',
      value: leave?.totalApplications,
      icon: DescriptionOutlined,
      color: '#2563eb',
    },
    {
      title: 'Approved Applications',
      value: leave?.approvedApplications,
      icon: CheckCircleOutlined,
      color: '#16a34a',
    },
    {
      title: 'Rejected Applications',
      value: leave?.rejectedApplications,
      icon: CancelOutlined,
      color: '#dc2626',
    },
    {
      title: 'Pending Applications',
      value: leave?.pendingApplications,
      icon: AccessTimeOutlined,
      color: '#d97706',
    },
    {
      title: 'Cancelled Applications',
      value: leave?.cancelledApplications,
      icon: EventBusyOutlined,
      color: '#64748b',
    },
    {
      title: 'Approved Leave Days in Period',
      value: leave?.approvedLeaveDays,
      icon: EventAvailableOutlined,
      color: '#0284c7',
    },
    {
      title: 'Full-day Applications',
      value: leave?.fullDayApplications,
      icon: EventAvailableOutlined,
      color: '#2563eb',
    },
    {
      title: 'Half-day Applications',
      value: leave?.halfDayApplications,
      icon: EventAvailableOutlined,
      color: '#7c3aed',
    },
  ];

  return (
    <Stack spacing={3}>
      <Card>
        <CardContent>
          <Stack spacing={2}>
            <Typography
              variant="h6"
              fontWeight={700}
            >
              Learner Information
            </Typography>

            <Divider />

            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: '1fr',
                  sm: 'repeat(2, minmax(0, 1fr))',
                  lg: 'repeat(4, minmax(0, 1fr))',
                },
                gap: 2,
              }}
            >
              <Box>
                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Learner Name
                </Typography>

                <Typography fontWeight={600}>
                  {learner?.fullName || '—'}
                </Typography>
              </Box>

              <Box>
                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Learner Code
                </Typography>

                <Typography fontWeight={600}>
                  {learner?.learnerCode || '—'}
                </Typography>
              </Box>

              <Box>
                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  Selected Report Period
                </Typography>

                <Typography variant="body2">
                  {report.fromDate || '—'}
                  {' to '}
                  {report.toDate || '—'}
                </Typography>
              </Box>

              <Box sx={{ display: 'grid', justifyItems: 'start', gap: 0.75 }}>
                <Typography
                  variant="caption"
                  color="text.secondary"
                  display="block"
                >
                  Account Status
                </Typography>

                <Chip
                  label={
                    learner?.active == null
                      ? 'Unavailable'
                      : learner.active
                        ? 'Active'
                        : 'Inactive'
                  }
                  color={
                    learner?.active
                      ? 'success'
                      : 'default'
                  }
                  size="small"
                  variant="outlined"
                />
              </Box>
            </Box>
          </Stack>
        </CardContent>
      </Card>

      {leave && (
        <Stack spacing={2}>
          <Typography
            variant="h6"
            fontWeight={700}
          >
            Leave Application Summary
          </Typography>

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: {
                xs: 'repeat(2, minmax(0, 1fr))',
                md: 'repeat(4, minmax(0, 1fr))',
              },
              gap: 2,
            }}
          >
            {leaveMetrics.map((metric) => (
              <KpiCard
                key={metric.title}
                {...metric}
              />
            ))}
          </Box>
        </Stack>
      )}

      <ReportLeaveHistory
        key={JSON.stringify([learner?.id, report.fromDate, report.toDate])}
        rows={report.leaveHistory}
        loading={loading}
      />

      <LearnerReportTable
        title="Batch-wise Attendance Breakdown"
        data={report.batchBreakdown ?? []}
        showLearner={false}
        paginated={false}
      />

      <DailyReportTable
        title="Detailed Attendance History"
        data={report.attendanceRecords}
        page={page}
        pageSize={pageSize}
        loading={loading}
        showLearner={false}
        onPageChange={onPageChange}
        onPageSizeChange={onPageSizeChange}
      />
    </Stack>
  );
}