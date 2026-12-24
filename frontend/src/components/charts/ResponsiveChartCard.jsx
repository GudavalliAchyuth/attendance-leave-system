import { Box, Card, CardContent, Typography } from '@mui/material';
import { ResponsiveContainer } from 'recharts';

export default function ResponsiveChartCard({
  title, description, children, hasData = true, height = 280,
}) {
  return (
    <Card sx={{ minWidth: 0 }}>
      <CardContent>
        <Typography variant="h6" component="h2">{title}</Typography>
        {description && <Typography variant="body2" color="text.secondary">{description}</Typography>}
        <Box sx={{ width: '100%', minWidth: 0, height, mt: 2 }}>
          {hasData ? (
            <ResponsiveContainer width="100%" height="100%">
              {children}
            </ResponsiveContainer>
          ) : (
            <Box sx={{ height: '100%', display: 'grid', placeItems: 'center' }}>
              <Typography color="text.secondary">No data available</Typography>
            </Box>
          )}
        </Box>
      </CardContent>
    </Card>
  );
}
