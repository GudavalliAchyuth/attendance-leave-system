// Synthetic settings UI check. No production account, network requests or database writes.
import assert from 'node:assert/strict';
import { build, preview } from 'vite';
import { mkdtemp, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { chromium } from 'playwright';

const fixture = `
import { createRoot } from 'react-dom/client';
import { createElement as h } from 'react';
import { ThemeProvider, CssBaseline } from '@mui/material';
import Form from '@/features/settings/ApplicationSettingsForm';
import theme from '@/theme/appTheme';
import '@/styles/global.css';
const settings = { timezone: 'Asia/Kolkata', attendanceWarningTarget: 75,
  attendanceCorrectionWindowDays: 3, allowMultipleTrainers: true,
  defaultWorkingDays: [1,2,3,4,5], allowPastDateLeaveApplication: false,
  trainerApprovalEnabled: false, notificationsEnabled: true,
  attendanceCalculationPolicy: {lateCreditPercent:100,countAbsence:true,approvedLeaveTreatment:'EXCLUDED'} };
createRoot(document.getElementById('root')).render(h(ThemeProvider, {theme},
  h(CssBaseline), h('main', {style: {padding:16}}, h(Form, {settings}))));
`;

const outDir = await mkdtemp(join(tmpdir(), 'attendance-policy-'));
let server;
let browser;
try {
  await build({
    build: { outDir, emptyOutDir: false },
    plugins: [{
      name: 'settings-fixture',
      enforce: 'pre',
      load(id) {
        if (id.endsWith('/src/main.jsx')) return fixture;
        if (id.endsWith('/src/services/settingsService.js')) return `
          export default {updateApplicationSettings: async payload => {
            window.savedPolicy = payload.attendanceCalculationPolicy;
            return payload;
          }};`;
      },
    }],
  });
  server = await preview({ build: { outDir }, preview: { host: '127.0.0.1', port: 5199 } });
  browser = await chromium.launch(process.env.CALIBO_CHROMIUM_PATH
    ? { executablePath: process.env.CALIBO_CHROMIUM_PATH, args: ['--no-sandbox'] } : {});
  const page = await browser.newPage({ viewport: {width: 390, height: 900} });
  await page.goto(server.resolvedUrls.local[0]);
  const credit = page.getByRole('spinbutton', {name: 'Late attendance credit (%)'});
  await credit.waitFor();
  await page.getByText(/90\.00%/).waitFor();
  await credit.fill('101');
  await page.getByRole('button', {name:'Save Settings'}).click();
  await page.getByText('Enter a whole percentage from 0 to 100.').waitFor();
  assert.equal(await page.getByRole('dialog').count(), 0);
  await credit.fill('50');
  await page.getByText(/85\.00%/).waitFor();
  await page.getByRole('combobox', {name:'Approved leave'}).click();
  await page.getByRole('option', {name:'Count as unattended'}).click();
  await page.getByText(/77\.27%/).waitFor();
  await page.getByRole('combobox', {name:'Approved leave'}).click();
  await page.getByRole('option', {name:'Exclude (BRD default)'}).click();
  await page.getByRole('combobox', {name:'Absent days'}).click();
  await page.getByRole('option', {name:'Exclude from countable days'}).click();
  await page.getByText(/94\.44%/).waitFor();
  await page.getByRole('button', {name:'Save Settings'}).click();
  await page.getByRole('button', {name:'Apply Settings'}).click();
  await page.waitForFunction(() => window.savedPolicy?.lateCreditPercent === 50);
  assert.deepEqual(await page.evaluate(() => window.savedPolicy),
    {lateCreditPercent:50,countAbsence:false,approvedLeaveTreatment:'EXCLUDED'});
  await page.getByRole('button', {name:'Restore BRD defaults'}).click();
  await page.getByText(/90\.00%/).waitFor();
  await page.getByRole('button', {name:'Save Settings'}).click();
  await page.getByRole('button', {name:'Apply Settings'}).click();
  await page.waitForFunction(() => window.savedPolicy?.lateCreditPercent === 100);
  assert.deepEqual(await page.evaluate(() => window.savedPolicy),
    {lateCreditPercent:100,countAbsence:true,approvedLeaveTreatment:'EXCLUDED'});
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));
  console.log('Attendance policy UI: preview, validation, save, restore and mobile width passed.');
} finally {
  if (browser) await browser.close();
  if (server) await server.close();
  await rm(outDir, { recursive: true, force: true });
}
