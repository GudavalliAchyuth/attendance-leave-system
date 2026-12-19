import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { gzipSync } from 'node:zlib';
import { argv } from 'node:process';
import { log, table } from 'node:console';

const dir = argv[2] || 'dist';
const manifest = JSON.parse(readFileSync(join(dir, '.vite', 'manifest.json'), 'utf8'));
const entry = Object.keys(manifest).find(key => manifest[key].isEntry && key.endsWith('.html'));
if (!entry) throw new Error('No HTML entry in the Vite manifest.');

const sizes = new Map();
function measure(key, files = new Set()) {
  const chunk = manifest[key];
  if (!chunk) throw new Error('Missing manifest entry ' + key);
  if (files.has(chunk.file)) return files;
  files.add(chunk.file);
  if (!sizes.has(chunk.file)) {
    const data = readFileSync(join(dir, chunk.file));
    sizes.set(chunk.file, [data.length, gzipSync(data).length]);
  }
  for (const dep of chunk.imports || []) measure(dep, files);
  return files;
}

function summary(page, keys) {
  const files = new Set();
  for (const key of keys) measure(key, files);
  let raw = 0;
  let gzip = 0;
  for (const file of files) {
    if (!file.endsWith('.js')) continue;
    const [bytes, compressed] = sizes.get(file);
    raw += bytes;
    gzip += compressed;
  }
  return { page, 'JS kB': (raw / 1000).toFixed(2), 'gzip kB': (gzip / 1000).toFixed(2) };
}

const rows = [summary('Entry', [entry])];
const find = name => Object.keys(manifest).find(key => key.endsWith('/' + name + '.jsx'));
const layout = find('DashboardLayout');
for (const page of ['AdminDashboard', 'TrainerDashboard', 'LearnerDashboard', 'ReportsPage']) {
  const key = find(page);
  if (layout && key) rows.push(summary(page, [entry, layout, key]));
}
log('Estimated JS per page including shared static imports, counted once per page');
table(rows);
