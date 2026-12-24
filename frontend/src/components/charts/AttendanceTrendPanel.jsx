import {
  Alert,
  Box,
  Card,
  CardContent,
  LinearProgress,
  Stack,
  Typography,
} from '@mui/material';

import AttendanceHistoricalTrend from './AttendanceHistoricalTrend';
import AttendanceProgressRing from './AttendanceProgressRing';
import AttendanceRecordingCompletion from './AttendanceRecordingCompletion';
import AttendanceComparisonChart from './AttendanceComparisonChart';
import AttendanceRecoveryCalculator from './AttendanceRecoveryCalculator';

import useAttendanceTrend from '@/services/useAttendanceTrend';


export default function AttendanceTrendPanel(props) {
  if (props.trendResult) {
    return (
      <AttendanceTrendContent
        {...props}
        trendResult={props.trendResult}
      />
    );
  }

  return <AttendanceTrendLoader {...props} />;
}

function AttendanceTrendLoader(props) {
  const trendResult = useAttendanceTrend(props.revision);

  return (
    <AttendanceTrendContent
      {...props}
      trendResult={trendResult}
    />
  );
}

function AttendanceTrendContent({
  comparisonRows,
  showRecovery = false,
  trendResult,
  revision,
}) {

  const { data, loading, error } = trendResult;

  if (loading) {
    return (
      <LinearProgress
        aria-label="Loading attendance analytics"
      />
    );
  }

  if (error) {
    return (
      <Alert severity="warning">
        Historical analytics unavailable: {error}
      </Alert>
    );
  }

  const points = data?.points ?? [];
  const target = data?.warningTarget;
  const latest = points.at(-1)?.summary;

  return (
    <Stack spacing={2} sx={{ minWidth: 0 }}>
      <Typography variant="h6" fontWeight={600}>
        Monthly attendance analytics
      </Typography>

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            md: 'repeat(2, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        <Card>
          <CardContent>
            <AttendanceProgressRing
              percentage={latest?.attendancePercentage}
              threshold={target}
              provisional={
                latest?.calculationComplete === false
              }
            />
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <AttendanceRecordingCompletion
              total={latest?.workingDays}
              pending={latest?.pendingDays}
            />
          </CardContent>
        </Card>
      </Box>

      <AttendanceHistoricalTrend monthlyData={data} revision={revision} />

      {showRecovery && (
        <AttendanceRecoveryCalculator
          summary={latest}
          threshold={target}
        />
      )}

      {comparisonRows && (
        <Card>
          <CardContent>
            <AttendanceComparisonChart
              rows={comparisonRows}
              threshold={target}
              title="Assigned batch attendance today"
            />

            <Typography
              variant="caption"
              color="text.secondary"
            >
              Attendance for the current dashboard date.
            </Typography>
          </CardContent>
        </Card>
      )}

      {points.some((point) => point.summary?.calculationComplete === false) && (
        <Alert severity="info">
          One or more months have unresolved attendance records.
          Attendance percentages may change after marking is completed.
        </Alert>
      )}
    </Stack>
  );
}