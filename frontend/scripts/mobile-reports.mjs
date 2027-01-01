// Run from frontend with Playwright and its browsers installed. No API or login needed.
import assert from 'node:assert/strict';
import { build, preview } from 'vite';
import { mkdtemp, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { chromium, webkit } from 'playwright';

const fixture = `
import { createRoot } from 'react-dom/client';
import { createElement as h } from 'react';
import { ThemeProvider, CssBaseline } from '@mui/material';
import Cards from '@/features/reports/ReportSummaryCards';
import theme from '@/theme/appTheme';
import '@/styles/global.css';
import '@/styles/roleLayouts.css';

window.showReport = type => {
  const summary = { workingDays: 20, pendingDays: 2, pendingEquivalentDays: 2, eligibleAttendanceDays: 15.5, attendedDays: 12,
    absentEquivalentDays: 3.5, approvedLeaveDays: 2.5, attendancePercentage: 77.42, calculationComplete: false };
  const report = { presentCount: 6, absentCount: 1, lateCount: 1, onLeaveCount: 1, pendingCount: 1,
    attendancePercentage: 87.5, summary, attendanceSummary: summary,
    learners: { totalElements: type === 'BATCH' ? 25 : 1, content: [
      { learner: { id: 1, fullName: 'LongLearnerNameWithoutAnySpacesForTesting' }, attendancePercentage: 75 },
    ] } };
  const root = window.reportRoot ??= createRoot(document.getElementById('root'));
  root.render(h(ThemeProvider, { theme }, h(CssBaseline), h('main', { key: type, id: type, style: { padding: 16 } },
    h(Cards, { reportType: type, report }))));
};
`;

const outDir = await mkdtemp(join(tmpdir(), 'mobile-reports-'));
await build({
  build: { outDir, emptyOutDir: false },
  plugins: [{
    name: 'report-fixture',
    enforce: 'pre',
    load(id) {
      if (id.endsWith('/src/main.jsx')) return fixture;
    },
  }],
});
const server = await preview({ build: { outDir }, preview: { host: '127.0.0.1', port: 5198 } });
try {
  for (const engine of [chromium, webkit]) {
    const browser = await engine.launch();
    try {
      const page = await browser.newPage({ isMobile: true, hasTouch: true, viewport: { width: 320, height: 800 } });
      page.setDefaultTimeout(20000);
      page.on('pageerror', error => console.error(error));
      await page.route(server.resolvedUrls.local[0] + 'api/**', route => route.fulfill({ json: { data: { warningTarget: 75 } } }));
      await page.goto(server.resolvedUrls.local[0]);
      for (const type of ['DAILY', 'MONTHLY', 'BATCH', 'INDIVIDUAL']) {
        await page.waitForFunction(() => typeof window.showReport === 'function');
        await page.evaluate(type => window.showReport(type), type);
        const view = page.locator('#' + type);
        for (const width of [320, 360, 390, 430, 844]) {
          await page.setViewportSize({ width, height: 800 });
          await view.locator('svg[aria-label^="Attendance "]').waitFor();
          await view.getByRole('progressbar').waitFor();
          if (width < 600) {
            const list = view.getByRole('list', { name: 'Attendance breakdown' });
            await list.waitFor();
            assert.equal(await list.locator('li').count(), type === 'DAILY' ? 5 : 4);
            assert.ok((await list.innerText()).includes(type === 'DAILY' ? '6 (60.0%)' : '2.5 (12.5%)'));
            assert.ok(await list.locator('li > [aria-hidden] > div').evaluateAll(bars =>
              bars.length > 0 && bars.every(b => b.offsetWidth > 0 && b.offsetHeight > 0)));
          } else {
            await view.locator('.recharts-bar-rectangle').first().waitFor();
          }
          if (type === 'BATCH' || type === 'MONTHLY') {
            await view.getByRole('img', { name: /LongLearner/ }).waitFor();
            assert.equal((await view.innerText()).includes('current page'), type === 'BATCH');
          }
          assert.ok(await view.evaluate(main => main.scrollWidth <= main.clientWidth + 1 &&
            [...main.querySelectorAll('.MuiCard-root, li')].every(el => el.scrollWidth <= el.clientWidth + 1)),
          type + ' overflow at ' + width);
          console.log(engine.name(), type, width, 'passed');
        }
      }
    } finally {
      await browser.close();
    }
  }
} finally {
  await server.close();
  await rm(outDir, { recursive: true });
}

// Run the isolated settings workflow as part of the existing frontend CI check.
await import('./attendance-policy.mjs');
await import('./learner-calendar.mjs');
