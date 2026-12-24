import {
  Box,
  Card,
  CardContent,
  Divider,
  Stack,
  Typography,
} from '@mui/material';

import {
  PieChart,
  Pie,
  Cell,
  ResponsiveContainer,
  Tooltip,
} from 'recharts';

import AttendanceChartTooltip
  from './AttendanceChartTooltip';

import {
  ATTENDANCE_CHART_COLORS as COLORS,
  formatDistributionPercentage,
} from './attendanceChartConfig';

function getCount(value) {
  return Number.isFinite(value) && value >= 0
    ? value
    : 0;
}

export default function DailyAttendanceDonut({
  present = 0,
  absent = 0,
  late = 0,
  onLeave = 0,
  pending = 0,
  attendancePercentage,
  loading = false,
  unavailable = false,
  title = "Today's Attendance Distribution",
}) {
  const distribution = [
    {
      name: 'Present',
      value: getCount(present),
      color: COLORS.present,
    },
    {
      name: 'Absent',
      value: getCount(absent),
      color: COLORS.absent,
    },
    {
      name: 'Late',
      value: getCount(late),
      color: COLORS.late,
    },
    {
      name: 'On Leave',
      value: getCount(onLeave),
      color: COLORS.leave,
    },
    {
      name: 'Pending',
      value: getCount(pending),
      color: COLORS.pending,
    },
  ];

  const total = distribution.reduce(
    (sum, item) => sum + item.value,
    0
  );

  const chartData = distribution.filter(
    (item) => item.value > 0
  );

  const validPercentage =
    Number.isFinite(attendancePercentage) &&
    attendancePercentage >= 0 &&
    attendancePercentage <= 100;

  return (
    <Card sx={{ minWidth: 0, height: '100%' }}>
      <CardContent>
        <Stack spacing={2}>
          <Typography variant="h6" fontWeight={600}>
            {title}
          </Typography>

          <Typography
            variant="body2"
            color="text.secondary"
          >
            Attendance status and recorded learner counts.
          </Typography>

          {unavailable || total === 0 ? (
            <Box
              sx={{
                minHeight: 150,
                display: 'grid',
                placeItems: 'center',
              }}
            >
              <Typography
                color="text.secondary"
                textAlign="center"
              >
                {loading
                  ? 'Loading attendance...'
                  : unavailable
                    ? 'Attendance data unavailable.'
                    : 'No attendance records available today.'}
              </Typography>
            </Box>
          ) : (
            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: {
                  xs: '1fr',
                  sm: 'minmax(130px, 1fr) minmax(150px, 1fr)',
                },
                alignItems: 'center',
                gap: 2,
                minWidth: 0,
              }}
            >
              <Box
                sx={{
                  height: 190,
                  minWidth: 0,
                  position: 'relative',
                }}
              >
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <PieChart>
                    <Pie
                      data={chartData}
                      dataKey="value"
                      nameKey="name"
                      cx="50%"
                      cy="50%"
                      innerRadius="60%"
                      outerRadius="85%"
                      paddingAngle={2}
                      stroke="none"
                      isAnimationActive={false}
                    >
                      {chartData.map((item) => (
                        <Cell
                          key={item.name}
                          fill={item.color}
                        />
                      ))}
                    </Pie>

                    <Tooltip
                      content={
                        <AttendanceChartTooltip total={total} />
                      }
                    />
                  </PieChart>
                </ResponsiveContainer>

                <Box
                  sx={{
                    position: 'absolute',
                    top: '50%',
                    left: '50%',
                    transform: 'translate(-50%, -50%)',
                    textAlign: 'center',
                    pointerEvents: 'none',
                  }}
                >
                  <Typography
                    variant="h4"
                    fontWeight={700}
                  >
                    {total}
                  </Typography>

                  <Typography
                    variant="caption"
                    color="text.secondary"
                  >
                    Records
                  </Typography>
                </Box>
              </Box>

              <Stack spacing={1.5}>
                {distribution.map((item) => (
                  <Box
                    key={item.name}
                    sx={{
                      display: 'grid',
                      gridTemplateColumns:
                        '10px minmax(0, 1fr) auto auto',
                      alignItems: 'center',
                      gap: 1,
                    }}
                  >
                    <Box
                      sx={{
                        width: 10,
                        height: 10,
                        borderRadius: '50%',
                        bgcolor: item.color,
                      }}
                    />

                    <Typography variant="body2">
                      {item.name}
                    </Typography>

                    <Typography
                      variant="body2"
                      fontWeight={700}
                    >
                      {item.value}
                    </Typography>

                    <Typography
                      variant="caption"
                      color="text.secondary"
                      sx={{
                        minWidth: 42,
                        textAlign: 'right',
                      }}
                    >
                      {formatDistributionPercentage(
                        item.value,
                        total
                      )}
                    </Typography>
                  </Box>
                ))}
              </Stack>
            </Box>
          )}

          <Divider />

          <Box
            sx={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: 2,
            }}
          >
            <Box>
              <Typography
                variant="body2"
                fontWeight={600}
              >
                Today's attendance rate
              </Typography>

              <Typography
                variant="caption"
                color="text.secondary"
              >
                Official calculated percentage
              </Typography>
            </Box>

            <Typography
              variant="h5"
              fontWeight={700}
            >
              {!unavailable && validPercentage
                ? `${attendancePercentage.toFixed(2)}%`
                : 'N/A'}
            </Typography>
          </Box>

          {!unavailable && pending > 0 && (
            <Typography
              variant="caption"
              color="warning.main"
            >
              Provisional — attendance marking is incomplete.
            </Typography>
          )}
        </Stack>
      </CardContent>
    </Card>
  );
}