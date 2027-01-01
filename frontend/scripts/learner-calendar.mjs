// Exercise the real calendar page without a live account or production data.
import assert from 'node:assert/strict';
import { mkdtemp, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { build, preview } from 'vite';
import { chromium } from 'playwright';

const outDir = await mkdtemp(join(tmpdir(), 'learner-calendar-'));
let server;
let browser;
try {
  await build({
    build: { outDir, emptyOutDir: false },
    plugins: [{
      name: 'calendar-fixture',
      enforce: 'pre',
      load(id) {
        if (id.endsWith('/src/main.jsx')) return `
          import { createRoot } from 'react-dom/client';
          import { createElement as h } from 'react';
          import { ThemeProvider } from '@mui/material';
          import Calendar from '@/pages/learner/LearnerCalendarPage';
          import theme from '@/theme/appTheme';
          createRoot(document.getElementById('root')).render(
            h(ThemeProvider, {theme}, h(Calendar))
          );`;
        if (id.endsWith('/src/services/dashboardService.js')) return `
          window.months = [];
          export default { getLearnerCalendar: async month => {
            window.months.push(month);
            return {summary: {attendancePercentage: 88}, days: []};
          }};`;
      },
    }],
  });
  server = await preview({ build: { outDir }, preview: { host: '127.0.0.1', port: 5201 } });
  browser = await chromium.launch(process.env.CALIBO_CHROMIUM_PATH
    ? { executablePath: process.env.CALIBO_CHROMIUM_PATH, args: ['--no-sandbox'] } : {});
  const page = await browser.newPage();
  page.setDefaultTimeout(5000);
  await page.goto(server.resolvedUrls.local[0]);
  const button = name => page.getByRole('button', { name, exact: true });
  const ready = async () => {
    await page.getByText('88.00%', {exact: true}).waitFor();
    assert.ok(await button('Refresh').isEnabled());
  };
  await ready();
  const current = await page.evaluate(() => window.months[0]);
  await button('Current Month').click();
  await ready();
  await button('Previous month').click();
  await ready();
  await button('Current Month').click();
  await ready();
  await button('Refresh').click();
  await ready();
  const months = await page.evaluate(() => window.months);
  assert.notEqual(months[1], current);
  assert.deepEqual(months, [current, months[1], current, current]);
  console.log('Calendar: same month, previous month, return and refresh passed.');
} finally {
  await browser?.close();
  await server?.close();
  await rm(outDir, { recursive: true, force: true });
}
