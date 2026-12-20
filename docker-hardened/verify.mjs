import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { randomBytes } from 'node:crypto';
import { execFileSync } from 'node:child_process';
import { evaluate } from './policy.mjs';

const git = (...args) => execFileSync('git',args,{encoding:'utf8'}).trim();
if (git('rev-parse','--show-prefix') || !fs.existsSync('docker-hardened/api.Dockerfile')) throw Error('Run from repository root');
if (git('status','--porcelain','--','frontend','backend','docker-local')) throw Error('Commit or set aside application changes first. Verification uses HEAD.');
execFileSync(process.execPath,['--test','docker-hardened/policy.test.mjs'],{stdio:'inherit'});
const revision = git('rev-parse','HEAD');
const stamp = Date.now()+'-'+randomBytes(4).toString('hex');
const network = 'calibo-verify-'+stamp;
const reportDir = path.join(os.homedir(),'CaliboSecurityReports','hardened-'+stamp);
fs.mkdirSync(reportDir,{recursive:true});
const temp = fs.mkdtempSync(path.join(os.tmpdir(),'calibo-images-'));
const ctx = path.join(temp,'source');
const archiveDir = path.join(temp,'image');
const containers = [];
let createdNetwork = false;
const docker = (args,opts={}) => execFileSync('docker',['--context','desktop-linux',...args],{encoding:'utf8',...opts})?.trim();
const run = (...args) => docker(args,{stdio:'inherit'});
const quiet = {stdio:['ignore','pipe','ignore'],timeout:8000};
const log = text => {
  console.log(text);
  fs.appendFileSync(path.join(reportDir,'summary.txt'),text+'\n');
};
const secret = () => randomBytes(32).toString('base64');

function prepare() {
  fs.mkdirSync(ctx);
  fs.mkdirSync(archiveDir);
  const tar = path.join(temp,'source.tar');
  git('archive','--format=tar','-o',tar,revision,'frontend','backend','docker-local/init.sh');
  execFileSync('tar',['-xf',tar,'-C',ctx]);
  fs.unlinkSync(tar);
  const config = path.join(ctx,'docker-hardened');
  fs.mkdirSync(config);
  const init = path.join(ctx,'docker-local/init.sh');
  fs.writeFileSync(init,fs.readFileSync(init,'utf8').replaceAll('\r\n','\n'));
  for (const file of ['nginx.conf','default.conf',...['db','web','api'].flatMap(n=>[n+'.Dockerfile',n+'.Dockerfile.dockerignore'])]) {
    const data = fs.readFileSync(path.join('docker-hardened',file),'utf8').replaceAll('\r\n','\n');
    if (file.endsWith('.Dockerfile')) {
      const bases = data.split('\n').filter(line => /^FROM\s/i.test(line));
      if (!bases.length || bases.some(line=>!/^FROM \S+@sha256:[a-f0-9]{64}(?: AS \w+)?$/i.test(line)))
        throw Error(file+' needs pinned base images');
    }
    fs.writeFileSync(path.join(config,file),data);
  }
}

function buildAndScan(name) {
  const tag = 'calibo-hardened-'+name+':'+stamp;
  const recipe = path.join(ctx,'docker-hardened',name+'.Dockerfile');
  run('build','--progress=plain','--label','calibo.application.revision='+revision,'-f',recipe,'-t',tag,ctx);
  const id = docker(['image','inspect','--format','{{.Id}}',tag]);
  if (!/^sha256:[a-f0-9]{64}$/.test(id)) throw Error('Image ID missing for '+tag);
  log(tag+' '+id);
  const tar = path.join(archiveDir,'image.tar');
  run('image','save','-o',tar,tag);
  try {
    run('run','--rm','--pull=never','-v',archiveDir+':/input:ro','-v',reportDir+':/reports',
      '-v','calibo-trivy-cache:/root/.cache/trivy','aquasec/trivy:0.77.0','image',
      '--input','/input/image.tar','--scanners','vuln','--list-all-pkgs','--no-progress',
      '--timeout','20m','--db-repository','mirror.gcr.io/aquasec/trivy-db:2',
      '--java-db-repository','mirror.gcr.io/aquasec/trivy-java-db:1',
      '--format','json','--output','/reports/'+name+'.json');
  } finally { fs.rmSync(tar,{force:true}); }
  const result = evaluate(name,JSON.parse(fs.readFileSync(path.join(reportDir,name+'.json'),'utf8')));
  log(JSON.stringify(result));
  return {tag,passed:result.problems.length===0};
}

function start(alias,image,env={},opts=[]) {
  const id = docker(['run','-d','--pull=never','--network',network,'--network-alias',alias,
    ...opts,...Object.keys(env).flatMap(k=>['-e',k]),image],{env:{...process.env,...env}});
  if (!/^[0-9a-f]{64}$/.test(id)) throw Error('Missing test container ID');
  containers.unshift({id,alias});
  return id;
}
function wait(label,fn) {
  const deadline = Date.now()+150000;
  while (Date.now()<deadline) {
    for (const {id,alias} of containers) {
      if (docker(['inspect','--format','{{.State.Running}}',id])!=='true') throw Error(alias+' exited during '+label);
    }
    try {
      if (fn()) { log(label+' PASS'); return; }
    } catch { /* Transient connection failures while the service starts. */ }
    Atomics.wait(new Int32Array(new SharedArrayBuffer(4)),0,0,1500);
  }
  throw Error(label+' timed out');
}
function smoke(images) {
  run('network','create','--internal',network);
  createdNetwork = true;
  const password = secret(), jwt = secret();
  const pg = start('db',images.db.tag,{POSTGRES_PASSWORD:secret(),POSTGRES_DB:'attendance_db',APP_PASSWORD:password},
    ['--tmpfs','/var/lib/postgresql/data:rw,size=512m','-v',path.join(ctx,'docker-local/init.sh')+':/docker-entrypoint-initdb.d/01-role.sh:ro']);
  wait('PostgreSQL',()=>docker(['exec',pg,'pg_isready','-h','127.0.0.1','-U','postgres','-d','attendance_db'],quiet).includes('accepting connections'));
  start('api',images.api.tag,{
    SPRING_PROFILES_ACTIVE:'prod',SERVER_PORT:'8080',DB_URL:'jdbc:postgresql://db:5432/attendance_db',
    DB_USERNAME:'attendance_app',DB_PASSWORD:password,JWT_SECRET:jwt,APP_SECURITY_JWT_SECRET:jwt,
    JWT_ISSUER:'calibo-attendance',JWT_AUDIENCE:'calibo-attendance-api',JWT_ACCESS_TOKEN_EXPIRATION:'15m',
    AUTH_ALLOWED_ORIGINS:'https://portal.invalid',AUTH_COOKIE_SECURE:'true',AUTH_COOKIE_SAME_SITE:'Lax',
    SPRINGDOC_API_DOCS_ENABLED:'false',SPRINGDOC_SWAGGER_UI_ENABLED:'false'
  });
  const web = start('web',images.web.tag);
  const get = url => docker(['exec',web,'wget','-T','4','-qO-','http://127.0.0.1:8080'+url],quiet);
  wait('UI and SPA fallback',()=>get('/').includes('/assets/')&&get('/learner/dashboard')===get('/'));
  const sql = "SELECT count(*) FROM flyway_schema_history HAVING bool_and(success) AND bool_or(version='14')";
  wait('Flyway through V14',()=>Number(docker(['exec',pg,'psql','-XAt','-U','attendance_app','-d','attendance_db','-c',sql],quiet))>=14);
  wait('Proxied CSRF JSON',()=>JSON.stringify(JSON.parse(get('/api/auth/csrf'))).toLowerCase().includes('token'));
}
try {
  console.log('Reports:',reportDir);
  log('Application commit '+revision+' with current docker-hardened recipes');
  prepare();
  const images={};
  for (const name of ['web','db','api']) images[name]=buildAndScan(name);
  if (Object.values(images).some(image=>!image.passed)) throw Error('Review the scan results before smoke testing');
  smoke(images);
  log('Isolated verification passed. No deployment.');
} catch (e) {
  log('REVIEW '+e.message.split('\n')[0]);
  process.exitCode=2;
} finally {
  for (const {id} of containers) {
    try { run('rm','-f','-v',id); } catch { log('Check container cleanup '+id); process.exitCode=2; }
  }
  if (createdNetwork) {
    try { run('network','rm',network); } catch { log('Check network cleanup '+network); process.exitCode=2; }
  }
  fs.rmSync(temp,{recursive:true,force:true});
  console.log('Summary:',path.join(reportDir,'summary.txt'));
}
