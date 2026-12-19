import {
  Alert,
  Button,
  Stack,
} from '@mui/material';

import {
  CalendarMonthOutlined,
  EventAvailableOutlined,
} from '@mui/icons-material';

import { useNavigate } from 'react-router-dom';

import PageHeader from '@/components/common/PageHeader';

import AttendanceHistory
  from '@/features/attendance/AttendanceHistory';

export default function LearnerAttendancePage() {
  const navigate = useNavigate();

  return (
    <Stack spacing={3}>
      <PageHeader
        title="My Attendance"
        description="View your attendance records, attendance percentage and approved leave details."
        actions={
          <Stack
            direction="row"
            spacing={1}
            useFlexGap
            flexWrap="wrap"
          >
            <Button
              variant="outlined"
              startIcon={<CalendarMonthOutlined />}
              onClick={() =>
                navigate('/learner/calendar')
              }
            >
              Attendance Calendar
            </Button>

            <Button
              variant="contained"
              startIcon={<EventAvailableOutlined />}
              onClick={() =>
                navigate('/learner/leaves')
              }
            >
              Apply for Leave
            </Button>
          </Stack>
        }
      />

      <Alert severity="info">
        Your attendance records are maintained by
        authorized administrators and trainers.
        Contact your trainer if you notice an
        incorrect attendance record.
      </Alert>

      <AttendanceHistory mode="own" />
    </Stack>
  );
}