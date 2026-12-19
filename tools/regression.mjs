import { spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { existsSync } from 'node:fs';

function run(cwd,command,env = process.env) {
  console.log('Running',command);
  const p = spawnSync('cmd.exe',['/d','/c',command],{cwd,stdio:'inherit',env});
  if (p.error) throw p.error;
  if (p.status !== 0) process.exit(p.status || 1);
}
if (!existsSync('backend/mvnw.cmd') || !existsSync('frontend/package.json')) {
  throw Error('Run from the attendance-leave-system project root.');
}
if (!process.env.TEST_DB_PASSWORD) throw Error('Set TEST_DB_PASSWORD for this session.');
const key = randomBytes(32).toString('base64');
const url = 'jdbc:postgresql://localhost:5432/attendance_test_db';
const env = {
  ...process.env,
  SPRING_PROFILES_ACTIVE:'test', TEST_DB_URL:url, DB_URL:url,
  SPRING_DATASOURCE_URL:url, SPRING_FLYWAY_URL:url,
  DB_USERNAME:'attendance_app', TEST_DB_USERNAME:'attendance_app',
  SPRING_DATASOURCE_USERNAME:'attendance_app', SPRING_FLYWAY_USER:'attendance_app',
  SPRING_FLYWAY_PASSWORD:process.env.TEST_DB_PASSWORD,
  SPRING_DATASOURCE_PASSWORD:process.env.TEST_DB_PASSWORD,
  DB_PASSWORD:process.env.TEST_DB_PASSWORD, JWT_SECRET:key, APP_SECURITY_JWT_SECRET:key,
  JWT_ISSUER:'calibo-attendance',JWT_AUDIENCE:'calibo-attendance-api',
  JWT_ACCESS_TOKEN_EXPIRATION:'15m'
};
const frontendEnv = {...process.env};
delete frontendEnv.TEST_DB_PASSWORD;
run('frontend','npm.cmd run lint',frontendEnv);
run('frontend','npm.cmd run build',frontendEnv);
run('backend','mvnw.cmd test',env);
console.log('Frontend lint, build and Maven tests passed.');
