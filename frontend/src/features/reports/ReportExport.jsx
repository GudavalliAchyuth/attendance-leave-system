import { useEffect, useRef, useState } from 'react';

import {
  Alert,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Divider,
  Stack,
  Typography,
} from '@mui/material';

import {
  DownloadOutlined,
  DescriptionOutlined,
  TableChartOutlined,
} from '@mui/icons-material';

import reportService from '@/services/reportService';

import { getErrorMessage } from '@/api/apiClient';

const REPORT_LABELS = {
  DAILY: 'Daily Attendance Report',
  MONTHLY: 'Monthly Attendance Report',
  BATCH: 'Batch-wise Attendance Report',
  INDIVIDUAL: 'Individual Attendance Report',
};

export default function ReportExport({
  coverage,
  selection,
  disabled = false,
}) {
  const [exporting, setExporting] = useState(null);

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const controllerRef = useRef(null);
  const mountedRef = useRef(false);
  const exportingRef = useRef(false);

  const reportType = selection?.reportType;
  const filters = selection?.filters;

  const selectionKey = JSON.stringify(selection);

  useEffect(() => {
    mountedRef.current = true;

    return () => {
      mountedRef.current = false;
      controllerRef.current?.abort();
    };
  }, []);

  useEffect(() => {
    controllerRef.current?.abort();

    const timer = setTimeout(() => {
      setError('');
      setSuccess('');
    }, 0);

    return () => clearTimeout(timer);
  }, [selectionKey]);

  const validSelection =
    Boolean(
      reportType &&
      filters?.fromDate &&
      filters?.toDate
    ) &&
    (
      reportType !== 'INDIVIDUAL' ||
      Boolean(filters.learnerId)
    ) &&
    (
      reportType !== 'BATCH' ||
      Boolean(filters.batchId)
    );

  async function handleExport(format) {
    if (
      !validSelection ||
      disabled ||
      exportingRef.current
    ) {
      return;
    }

    const controller = new AbortController();

    controllerRef.current = controller;
    exportingRef.current = true;

    setExporting(format);
    setError('');
    setSuccess('');

    try {
      const result =
        await reportService.exportReport(
          {
            reportType,
            format,
            filters: {
              ...filters,
            },
          },
          {
            signal: controller.signal,
          }
        );

      if (
        mountedRef.current &&
        !controller.signal.aborted
      ) {
        setSuccess(
          `Download initiated: ${result.filename}`
        );
      }
    } catch (requestError) {
      if (
        mountedRef.current &&
        !controller.signal.aborted
      ) {
        setError(
          getErrorMessage(requestError)
        );
      }
    } finally {
      exportingRef.current = false;

      if (mountedRef.current) {
        setExporting(null);
      }

      if (
        controllerRef.current === controller
      ) {
        controllerRef.current = null;
      }
    }
  }

  function cancelExport() {
    controllerRef.current?.abort();

    setSuccess('');
    setError('');
  }

  return (
    <Card>
      <CardContent>
        <Stack spacing={2}>
          <Stack
            direction="row"
            alignItems="center"
            spacing={1.5}
          >
            <DownloadOutlined color="primary" />

            <Typography
              variant="h6"
              fontWeight={600}
            >
              Export Report
            </Typography>
          </Stack>

          <Typography
            variant="body2"
            color="text.secondary"
          >
            Download the generated report for
            offline analysis, documentation or
            record keeping.
          </Typography>

          <Divider />

          {selection && (
            <Stack spacing={0.5}>
              <Typography fontWeight={600}>
                {REPORT_LABELS[reportType] ??
                  reportType}
              </Typography>

              <Typography
                variant="body2"
                color="text.secondary"
              >
                {coverage
                  ? 'Assigned dates · ' + coverage
                  : 'Period · ' + filters?.fromDate + ' to ' + filters?.toDate}
              </Typography>
            </Stack>
          )}

          {!validSelection && (
            <Alert severity="info">
              Generate a report with valid filters
              before exporting.
            </Alert>
          )}

          {error && (
            <Alert
              severity="error"
              onClose={() => setError('')}
            >
              {error}
            </Alert>
          )}

          {success && (
            <Alert
              severity="success"
              onClose={() => setSuccess('')}
            >
              {success}
            </Alert>
          )}

          <Stack
            direction={{
              xs: 'column',
              sm: 'row',
            }}
            spacing={2}
          >
            <Button
              variant="outlined"
              startIcon={
                exporting === 'CSV'
                  ? <CircularProgress size={18} />
                  : <DescriptionOutlined />
              }
              disabled={
                disabled ||
                !validSelection ||
                Boolean(exporting)
              }
              onClick={() => handleExport('CSV')}
            >
              {exporting === 'CSV'
                ? 'Preparing CSV...'
                : 'Download CSV'}
            </Button>

            <Button
              variant="contained"
              color="success"
              startIcon={
                exporting === 'EXCEL'
                  ? <CircularProgress size={18} />
                  : <TableChartOutlined />
              }
              disabled={
                disabled ||
                !validSelection ||
                Boolean(exporting)
              }
              onClick={() => handleExport('EXCEL')}
            >
              {exporting === 'EXCEL'
                ? 'Preparing Excel...'
                : 'Download Excel'}
            </Button>

            {exporting && (
              <Button
                color="inherit"
                onClick={cancelExport}
              >
                Cancel
              </Button>
            )}
          </Stack>

          <Typography
            variant="caption"
            color="text.secondary"
          >
            CSV files can be opened in spreadsheet
            applications. Excel files are generated
            in XLSX format. Large reports may take
            longer to prepare.
          </Typography>

          {reportType === 'INDIVIDUAL' && (
            <Alert severity="info">
              The first row contains attendance totals. Each matching leave
              application has its own row with dates, type and status.
              Reasons, remarks and attachments stay out of the file.
            </Alert>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
}
