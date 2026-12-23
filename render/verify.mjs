import { execFileSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import assert from 'node:assert/strict';

const run = (cmd, args, opts = {}) =>
  execFileSync(cmd, args, {
    encoding: 'utf8',
    ...opts
  })?.trim();

const git = (...a) => run('git', a);

if (
  git('rev-parse', '--show-prefix') ||
  git('status', '--porcelain', '--',
    'backend', 'frontend', 'docker-local', 'render')
) {
  throw Error(
    'Run at the project root with committed application sources.'
  );
}

const secret = () => randomBytes(32).toString('base64');

const docker = (...a) =>
  run('docker', ['--context', 'desktop-linux', ...a], {
    stdio: 'inherit'
  });

const capture = (...a) =>
  run('docker', ['--context', 'desktop-linux', ...a], {
    timeout: 15000
  });

const root = fs.mkdtempSync(
  path.join(os.tmpdir(), 'calibo-demo-')
);

const id = 'demo-' + randomBytes(6).toString('hex');
const tag = 'calibo-render:' + id;

const pg =
  'postgres:17-alpine@sha256:84962f84a57fd2e6333de040999ad81cb6497e10bbf428579955fec06c5db325';

const node =
  'node:22-alpine@sha256:83d923b3c7447fd998cbada9d918d67f64efc7375a104f4ce681f0e8cd496400';

const containers = [];

let network = false;

// =========================================
// Start temporary Docker container
// =========================================

function start(alias, image, env, options) {
  const cid = run(
    'docker',
    [
      '--context',
      'desktop-linux',
      'run',
      '-d',
      '--network',
      id,
      '--network-alias',
      alias,
      ...options,
      ...Object.keys(env).flatMap(k => ['-e', k]),
      image
    ],
    {
      env: {
        ...process.env,
        ...env
      }
    }
  );

  assert.match(cid, /^[a-f0-9]{64}$/);

  containers.unshift(cid);

  return cid;
}

// =========================================
// Wait for container readiness
// =========================================

function wait(cid, label, fn) {
  for (let i = 0; i < 100; i++) {
    if (
      capture('inspect', '-f', '{{.State.Running}}', cid)
      !== 'true'
    ) {
      throw Error(
        label + ' stopped. OOMKilled=' +
        capture('inspect', '-f', '{{.State.OOMKilled}}', cid)
      );
    }

    try {
      if (fn()) {
        console.log(label + ' PASS');
        return;
      }
    } catch {}

    Atomics.wait(
      new Int32Array(new SharedArrayBuffer(4)),
      0,
      0,
      1800
    );
  }

  throw Error(label + ' timed out');
}

// =========================================
// Application and security verification
// =========================================

async function probe() {
  const baseUrl = 'http://app:10081';

  const get = p =>
    fetch(baseUrl + p, {
      redirect: 'manual',
      signal: AbortSignal.timeout(6000)
    });

  const check = (value, label) => {
    if (!value) {
      throw Error(label);
    }
  };

  // Verify React application

  const home = await get('/');
  const page = await home.text();

  check(
    home.ok && page.includes('id="root"'),
    'React root'
  );

  // =========================================
  // Production browser security headers
  // =========================================

  check(
    home.headers.get('x-frame-options') === 'DENY',
    'Clickjacking protection'
  );

  check(
    home.headers.get('x-content-type-options') === 'nosniff',
    'MIME sniffing protection'
  );

  check(
    home.headers.get('referrer-policy') ===
      'strict-origin-when-cross-origin',
    'Referrer policy'
  );

  check(
    home.headers.get('permissions-policy')?.includes('camera=()'),
    'Permissions policy'
  );

  const csp = home.headers.get(
    'content-security-policy-report-only'
  );

  check(
    csp?.includes("script-src 'self'") &&
    csp?.includes("object-src 'none'") &&
    csp?.includes("frame-ancestors 'none'"),
    'Content Security Policy'
  );

  console.log('Production browser security headers PASS');

  // =========================================
  // Verify role-based frontend routes
  // =========================================

  const routes = [
    '/login',
    '/admin/dashboard',
    '/trainer/dashboard',
    '/learner/attendance',
    '/profile'
  ];

  for (const route of routes) {
    const response = await get(route);

    check(
      response.ok && await response.text() === page,
      'Deep link ' + route
    );
  }

  // Verify JavaScript bundle

  const script = page.match(
    /src="(\/assets\/[^"]+\.js)"/
  )?.[1];

  check(script, 'Missing JS bundle');

  const js = await get(script);

  check(
    js.ok &&
    /javascript/.test(js.headers.get('content-type')),
    'JS content type'
  );

  // =========================================
  // CSRF and private API protection
  // =========================================

  const csrf = await get('/api/auth/csrf');

  check(
    csrf.ok &&
    JSON.stringify(await csrf.json())
      .toLowerCase()
      .includes('token'),
    'CSRF'
  );

  const denied = await get('/api/attendance');

  check(
    [401, 403].includes(denied.status),
    'Unauthenticated API returned ' + denied.status
  );

  console.log(
    'React, role deep links, JS bundle, CSRF and private API guard PASS'
  );

  // =========================================
  // Authentication HTTP rate limiting
  // =========================================

  const suffix = Date.now().toString(36);

  const postAuth = async (route, body) => {
    const response = await get('/api/auth/csrf');
    const csrfData = await response.json();

    const csrfToken = csrfData.data?.token;
    const headerName = csrfData.data?.headerName;

    const cookie = response.headers
      .getSetCookie()
      .map(value => value.split(';')[0])
      .find(value => value.startsWith('attendance_csrf='));

    check(response.ok, 'CSRF endpoint status');
    check(csrfToken, 'CSRF token missing');
    check(headerName === 'X-XSRF-TOKEN', 'CSRF header name');
    check(cookie, 'CSRF cookie missing');

    return fetch(baseUrl + '/api/auth/' + route, {
      method: 'POST',
      redirect: 'manual',
      headers: {
        'Content-Type': 'application/json',
        [headerName]: csrfToken,
        'Cookie': cookie
      },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(10000)
    });
  };

  // Verify password attempt limits

  const identifier =
    `security-test-${suffix}@example.com`;

  for (let i = 0; i < 5; i++) {
    const response = await postAuth('login', {
      identifier,
      password: 'InvalidPassword123!'
    });

    check(
      response.status === 401,
      'Invalid login attempt ' +
      (i + 1) + ': ' + response.status
    );
  }

  // Sixth attempt must be blocked

  const blocked = await postAuth('login', {
    identifier,
    password: 'InvalidPassword123!'
  });

  check(
    blocked.status === 429,
    'Login rate limiting returned ' + blocked.status
  );

  check(
    Number(blocked.headers.get('retry-after')) > 0,
    'Login Retry-After header'
  );

  console.log('Password attempt rate limiting PASS');

  // Different identifier must remain independent

  const independent = await postAuth('login', {
    identifier: `other-${suffix}@example.com`,
    password: 'InvalidPassword123!'
  });

  check(
    independent.status === 401,
    'Independent identifier returned ' + independent.status
  );

  console.log('Independent login identifier PASS');

  // =========================================
  // Password recovery rate limiting
  // =========================================

  const email = `recovery-${suffix}@example.com`;

  for (let i = 0; i < 3; i++) {
    const response = await postAuth('forgot-password', {
      email
    });

    check(
      response.ok,
      'Recovery request ' +
      (i + 1) + ': ' + response.status
    );
  }

  // Fourth recovery request must be blocked

  const recoveryBlocked = await postAuth(
    'forgot-password',
    { email }
  );

  check(
    recoveryBlocked.status === 429,
    'Recovery rate limiting returned ' +
    recoveryBlocked.status
  );

  check(
    Number(recoveryBlocked.headers.get('retry-after')) > 0,
    'Recovery Retry-After header'
  );

  console.log('Password recovery rate limiting PASS');

  console.log('Authentication HTTP rate limiting PASS');
}

// =========================================
// Build and verify Render production image
// =========================================

try {
  const tar = path.join(root, 'src.tar');

  git(
    'archive',
    '--format=tar',
    '-o',
    tar,
    'HEAD',
    'frontend',
    'backend',
    'docker-local/init.sh',
    'render'
  );

  run('tar', ['-xf', tar, '-C', root]);

  fs.unlinkSync(tar);

  // Normalize line endings for Linux containers

  const renderFiles = [
    'render/Dockerfile',
    'render/Dockerfile.dockerignore',
    'render/RenderUi.java',
    'docker-local/init.sh'
  ];

  for (const file of renderFiles) {
    const target = path.join(root, file);

    fs.writeFileSync(
      target,
      fs.readFileSync(target, 'utf8')
        .replaceAll('\r\n', '\n')
    );
  }

  // Build production image

  docker(
    'build',
    '--progress=plain',
    '-f',
    path.join(root, 'render/Dockerfile'),
    '-t',
    tag,
    root
  );

  docker('pull', pg);
  docker('pull', node);

  // Create isolated Docker network

  docker('network', 'create', '--internal', id);

  network = true;

  const pw = secret();
  const jwt = secret();

  // =========================================
  // Start temporary PostgreSQL database
  // =========================================

  const db = start(
    'db',
    pg,
    {
      POSTGRES_PASSWORD: secret(),
      POSTGRES_DB: 'attendance_db',
      APP_PASSWORD: pw
    },
    [
      '--tmpfs',
      '/var/lib/postgresql/data:rw,size=512m',
      '-v',
      path.join(root, 'docker-local/init.sh') +
        ':/docker-entrypoint-initdb.d/01-role.sh:ro'
    ]
  );

  wait(
    db,
    'Temporary PostgreSQL',
    () =>
      capture(
        'exec',
        db,
        'pg_isready',
        '-h',
        '127.0.0.1',
        '-U',
        'postgres'
      ).includes('accepting connections')
  );

  // =========================================
  // Start application with Render memory limit
  // =========================================

  const app = start(
    'app',
    tag,
    {
      PORT: '10081',
      DB_URL: 'jdbc:postgresql://db:5432/attendance_db',
      DB_USERNAME: 'attendance_app',
      DB_PASSWORD: pw,
      JWT_SECRET: jwt,
      APP_SECURITY_JWT_SECRET: jwt,
      AUTH_ALLOWED_ORIGINS: 'https://demo.invalid'
    },
    [
      '--memory=512m',
      '--memory-swap=512m'
    ]
  );

  // =========================================
  // Verify Flyway migration V19
  // =========================================

  const sql =
    "SELECT count(*) FROM flyway_schema_history " +
    "HAVING bool_and(success) AND bool_or(version='19')";

  wait(
    app,
    'Flyway V19',
    () =>
      Number(
        capture(
          'exec',
          db,
          'psql',
          '-XAt',
          '-U',
          'attendance_app',
          '-d',
          'attendance_db',
          '-c',
          sql
        )
      ) >= 19
  );

  // Verify application startup

  wait(
    app,
    'App on custom PORT',
    () =>
      capture(
        'run',
        '--rm',
        '--network',
        id,
        node,
        'node',
        '-e',
        "fetch('http://app:10081/'," +
        "{signal:AbortSignal.timeout(4000)})" +
        ".then(r=>console.log(r.status)).catch(()=>{})"
      ) === '200'
  );

  // Execute application and security probes

  docker(
    'run',
    '--rm',
    '--network',
    id,
    node,
    'node',
    '-e',
    '(' + probe.toString() + ')()'
  );

  console.log(
    'Local 512 MiB smoke test passed. Image retained:',
    tag
  );

} finally {

  // =========================================
  // Remove temporary test resources
  // =========================================

  for (const cid of containers) {
    try {
      docker('rm', '-f', '-v', cid);
    } catch {
      process.exitCode = 1;
    }
  }

  if (network) {
    try {
      docker('network', 'rm', id);
    } catch {
      process.exitCode = 1;
    }
  }

  fs.rmSync(root, {
    recursive: true,
    force: true
  });
}