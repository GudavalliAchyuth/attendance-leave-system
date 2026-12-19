import { Box } from '@mui/material';

export default function AcademyLogo({
  size = 100,
  sx = {},
}) {
  return (
    <Box
      component="img"
      src="/images/calibo-logo.webp"
      alt="Calibo AI Academy"
      draggable={false}
      sx={{
        width: size,
        height: size,
        objectFit: 'contain',
        borderRadius: 2,
        flexShrink: 0,
        display: 'block',
        ...sx,
      }}
    />
  );
}