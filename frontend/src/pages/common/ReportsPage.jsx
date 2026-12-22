import { useEffect, useState } from 'react';

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  LinearProgress,
  Stack,
  Typography,
} from '@mui/material';

import {
  RefreshOutlined,
  AssessmentOutlined,
} from '@mui/icons-material';

import dayjs from 'dayjs';

import { useAuth } from '@/context/AuthContext';

import PageHeader from '@/components/common/PageHeader';

import ReportFilters
  from '@/features/reports/ReportFilters';

import ReportSummaryCards
  from '@/features/reports/ReportSummaryCards';

import DailyReportTable
  from '@/features/reports/DailyReportTable';

import LearnerReportTable
  from '@/features/reports/LearnerReportTable';

import IndividualReportDetails
  from '@/features/reports/IndividualReportDetails';

import ReportExport
  from '@/features/reports/ReportExport';

import reportService
  from '@/services/reportService';

import { getErrorMessage } from '@/api/apiClient';

const REPORT_LABELS = {
  DAILY: 'Daily Attendance Report',
  MONTHLY: 'Monthly Attendance Report',
  BATCH: 'Batch-wise Attendance Report',
  INDIVIDUAL: 'Individual Attendance Report',
};

const ROLE_DESCRIPTIONS = {
  ADMIN:
    'Generate academy-wide, batch-wise and individual attendance reports.',

  TRAINER:
    'Generate attendance reports for your assigned batches.',

  LEARNER:
    'View and download your personal attendance and leave reports.',
};

async function fetchReport({
  role,
  selection,
  page,
  pageSize,
  signal,
}) {
  const { reportType, filters } = selection;

  const pagination = {
    page,
    size: pageSize,
  };

  const dateRange = {
    fromDate: filters.fromDate,
    toDate: filters.toDate,
  };

  const batchFilter =
    filters.batchId != null
      ? { batchId: filters.batchId }
      : {};

  const config = { signal };

  switch (reportType) {
    case 'DAILY':
      return reportService.getDailyReport(
        {
          date: filters.fromDate,
          ...batchFilter,
          ...pagination,
        },
        config
      );

    case 'MONTHLY':
      return reportService.getMonthlyReport(
        {
          month: filters.fromDate.slice(0, 7),
          ...batchFilter,
          ...pagination,
        },
        config
      );

    case 'BATCH':
      return reportService.getBatchReport(
        filters.batchId,
        {
          ...dateRange,
          ...pagination,
        },
        config
      );

    case 'INDIVIDUAL':
      if (role === 'LEARNER') {
        return reportService.getOwnReport(
          {
            ...dateRange,
            ...pagination,
          },
          config
        );
      }

      return reportService.getLearnerReport(
        filters.learnerId,
        {
          ...dateRange,
          ...pagination,
        },
        config
      );

    default:
      throw new Error(
        'Unsupported report type.'
      );
  }
}

function getReportPage(reportType, report) {
  switch (reportType) {
    case 'DAILY':
      return report?.records;

    case 'MONTHLY':
    case 'BATCH':
      return report?.learners;

    case 'INDIVIDUAL':
      return report?.attendanceRecords;

    default:
      return null;
  }
}

function ReportInformation({
  coverage,
  selection,
  report,
}) {
  const { reportType, filters } = selection;

  const batchName =
    report?.batch?.batchName ??
    report?.batchName ??
    (
      filters.batchId
        ? `Batch #${filters.batchId}`
        : 'All Batches'
    );

  const generatedAt =
    report?.generatedAt &&
    dayjs(report.generatedAt).isValid()
      ? dayjs(report.generatedAt).format(
          'DD MMM YYYY, HH:mm:ss'
        )
      : null;

  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            justifyContent="space-between"
            alignItems={{
              xs: 'flex-start',
              sm: 'center',
            }}
            spacing={1}
          >
            <Typography
              variant="h5"
              fontWeight={700}
            >
              {REPORT_LABELS[reportType]}
            </Typography>

            <Chip
              label="Generated Report"
              color="primary"
              variant="outlined"
              size="small"
            />
          </Stack>

          <Divider />

          <Typography variant="body2">
            <strong>{coverage ? 'Your assigned dates' : 'Report period'}</strong>
            {' · '}{coverage || (filters.fromDate + ' to ' + filters.toDate)}
          </Typography>

          {reportType !== 'INDIVIDUAL' && (
            <Typography variant="body2">
              <strong>Batch:</strong>
              {' '}{batchName}
            </Typography>
          )}

          {reportType === 'MONTHLY' && (
            <Typography variant="body2">
              <strong>Month:</strong>
              {' '}
              {dayjs(
                `${filters.fromDate.slice(0, 7)}-01`
              ).format('MMMM YYYY')}
            </Typography>
          )}

          {generatedAt && (
            <Typography
              variant="caption"
              color="text.secondary"
            >
              Generated at: {generatedAt}
            </Typography>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
}

function BatchReportInformation({ report }) {
  const metrics = [
    {
      label: 'Total Learners',
      value: report.totalLearners,
    },
    {
      label: 'Currently Active Learners',
      value: report.currentlyActiveLearners,
    },
    {
      label: 'Complete Attendance',
      value: report.learnersWithCompleteAttendance,
    },
    {
      label: 'Pending Attendance',
      value: report.learnersWithPendingAttendance,
    },
  ];

  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Typography
            variant="h6"
            fontWeight={600}
          >
            Batch Information
          </Typography>

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: {
                xs: 'minmax(0, 1fr)',
                sm: 'repeat(2, minmax(0, 1fr))',
                xl: 'repeat(4, minmax(0, 1fr))',
              },
              gap: { xs: 1.5, sm: 2 },
            }}
          >
            {metrics.map((metric) => (
              <Box
                key={metric.label}
                sx={{
                  p: { xs: 1.5, sm: 2 },
                  minWidth: 0,
                  overflowWrap: 'break-word',
                  border: 1,
                  borderColor: 'divider',
                  borderRadius: 2,
                }}
              >
                <Typography
                  variant="caption"
                  color="text.secondary"
                >
                  {metric.label}
                </Typography>

                <Typography
                  variant="h5"
                  fontWeight={700}
                >
                  {metric.value ?? '—'}
                </Typography>
              </Box>
            ))}
          </Box>

          <Divider />

          <Typography fontWeight={600}>
            Assigned Trainers
          </Typography>

          <Stack
            direction="row"
            spacing={1}
            useFlexGap
            flexWrap="wrap"
          >
            {(report.trainers ?? []).map(
              (trainer) => (
                <Chip
                  key={trainer.id}
                  label={
                    `${trainer.fullName} ` +
                    `(${trainer.trainerCode})`
                  }
                  variant="outlined"
                />
              )
            )}

            {!report.trainers?.length && (
              <Typography
                variant="body2"
                color="text.secondary"
              >
                No trainer information available.
              </Typography>
            )}
          </Stack>
        </Stack>
      </CardContent>
    </Card>
  );
}

export default function ReportsPage() {
  const { user } = useAuth();

  const role = user?.role;

  const [selection, setSelection] =
    useState(null);

  const [report, setReport] =
    useState(null);

  const [loading, setLoading] =
    useState(false);

  const [error, setError] =
    useState('');

  const [page, setPage] =
    useState(0);

  const [pageSize, setPageSize] =
    useState(20);

  const [reloadKey, setReloadKey] =
    useState(0);

  useEffect(() => {
    if (!selection || !role) return;

    const controller = new AbortController();

    async function loadReport() {
      setLoading(true);
      setError('');
      setReport(null);

      try {
        const result = await fetchReport({
          role,
          selection,
          page,
          pageSize,
          signal: controller.signal,
        });

        if (controller.signal.aborted) {
          return;
        }

        const pageData = getReportPage(
          selection.reportType,
          result
        );

        const maximumPage = Math.max(
          0,
          Math.ceil(
            (pageData?.totalElements ?? 0) /
            pageSize
          ) - 1
        );

        if (page > maximumPage) {
          setPage(maximumPage);
          return;
        }

        setReport(result);
      } catch (requestError) {
        if (!controller.signal.aborted) {
          setError(
            getErrorMessage(requestError)
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadReport();

    return () => controller.abort();
  }, [
    role,
    selection,
    page,
    pageSize,
    reloadKey,
  ]);

  function applyFilters(nextSelection) {
    setError('');
    setReport(null);
    setLoading(true);
    setPage(0);

    setSelection({
      reportType: nextSelection.reportType,
      filters: {
        ...nextSelection.filters,
      },
    });
  }

  function refresh() {
    if (!selection) return;

    setLoading(true);
    setReport(null);

    setReloadKey(
      (previous) => previous + 1
    );
  }

  function changePage(nextPage) {
    if (loading || nextPage === page) return;

    setLoading(true);
    setReport(null);
    setPage(nextPage);
  }

  function changePageSize(nextSize) {
    if (
      loading ||
      nextSize === pageSize ||
      ![10, 20, 50, 100].includes(nextSize)
    ) {
      return;
    }

    setLoading(true);
    setReport(null);
    setPage(0);
    setPageSize(nextSize);
  }

  const reportType = selection?.reportType;

  const coverage = reportType === 'MONTHLY' && report?.assignmentPeriods?.length
    ? report.assignmentPeriods.map(({ from, to }) => {
        const first = dayjs(from).format('D MMM YYYY');
        return from === to ? first : first + ' – ' + dayjs(to).format('D MMM YYYY');
      }).join(', ')
    : '';

  const exportSelection =
    selection && report
      ? {
          reportType,
          filters: {
            ...selection.filters,

            ...(
              reportType === 'INDIVIDUAL'
                ? {
                    learnerId:
                      report.learner?.id ??
                      selection.filters.learnerId,
                  }
                : {}
            ),
          },
        }
      : null;

  const paginationProps = {
    page,
    pageSize,
    loading,
    onPageChange: changePage,
    onPageSizeChange: changePageSize,
  };

  if (
    !['ADMIN', 'TRAINER', 'LEARNER']
      .includes(role)
  ) {
    return (
      <Alert severity="error">
        You are not authorized to access reports.
      </Alert>
    );
  }

  return (
    <Stack spacing={{ xs: 2, sm: 2.5, lg: 3 }} sx={{ minWidth: 0, width: '100%' }}>
      <PageHeader
        title={
          role === 'LEARNER'
            ? 'My Reports'
            : 'Reports and Analytics'
        }
        description={ROLE_DESCRIPTIONS[role]}
        actions={
          <Button
            variant="outlined"
            startIcon={<RefreshOutlined />}
            disabled={!selection || loading}
            onClick={refresh}
          >
            Refresh Report
          </Button>
        }
      />

      <ReportFilters
        key={`${role}-${user?.id}`}
        role={role}
        learnerId={user?.learnerId}
        onApply={applyFilters}
        loading={loading}
      />

      {loading && (
        <Stack spacing={1}>
          <LinearProgress />

          <Typography
            variant="body2"
            color="text.secondary"
          >
            Generating report. Please wait...
          </Typography>
        </Stack>
      )}

      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              disabled={loading}
              onClick={refresh}
            >
              Retry
            </Button>
          }
        >
          {error}
        </Alert>
      )}

      {!selection && (
        <Card>
          <CardContent>
            <Stack
              spacing={2}
              alignItems="center"
              sx={{ py: 5 }}
            >
              <AssessmentOutlined
                color="primary"
                sx={{ fontSize: 64 }}
              />

              <Typography
                variant="h6"
                fontWeight={600}
              >
                Generate Your Report
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
                textAlign="center"
              >
                Select a report type and the required
                filters to view attendance statistics,
                charts and downloadable reports.
              </Typography>
            </Stack>
          </CardContent>
        </Card>
      )}

      {report && selection && (
        <>
          <ReportInformation
            coverage={coverage}
            selection={selection}
            report={report}
          />

          <ReportSummaryCards
            reportType={reportType}
            report={report}
            loading={loading}
          />

          {reportType === 'DAILY' && (
            <DailyReportTable
              data={report.records}
              {...paginationProps}
            />
          )}

          {reportType === 'MONTHLY' && (
            <Stack spacing={2}>
              <Card>
                <CardContent>
                  <Stack
                    direction={{
                      xs: 'column',
                      sm: 'row',
                    }}
                    spacing={4}
                  >
                    <Box>
                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        Total Learners
                      </Typography>

                      <Typography
                        variant="h5"
                        fontWeight={700}
                      >
                        {report.totalLearners ?? '—'}
                      </Typography>
                    </Box>

                    <Box>
                      <Typography
                        variant="caption"
                        color="text.secondary"
                      >
                        Total Batches
                      </Typography>

                      <Typography
                        variant="h5"
                        fontWeight={700}
                      >
                        {report.totalBatches ?? '—'}
                      </Typography>
                    </Box>
                  </Stack>
                </CardContent>
              </Card>

              <LearnerReportTable
                title="Monthly Learner Statistics"
                trainerMonth={role === 'TRAINER' ? selection.filters.fromDate.slice(0, 7) : null}
                data={report.learners}
                {...paginationProps}
              />
            </Stack>
          )}

          {reportType === 'BATCH' && (
            <>
              <BatchReportInformation
                report={report}
              />

              <LearnerReportTable
                title="Batch Learner Statistics"
                data={report.learners}
                {...paginationProps}
              />
            </>
          )}

          {reportType === 'INDIVIDUAL' && (
            <IndividualReportDetails
              report={report}
              {...paginationProps}
            />
          )}

          <ReportExport
            coverage={coverage}
            selection={exportSelection}
            disabled={loading}
          />
        </>
      )}
    </Stack>
  );
}
