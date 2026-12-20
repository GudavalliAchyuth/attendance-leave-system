import {execFileSync} from 'node:child_process';
import {randomBytes} from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import assert from 'node:assert/strict';
const run=(cmd,args,opts={})=>execFileSync(cmd,args,{encoding:'utf8',...opts})?.trim();
const git=(...a)=>run('git',a);
if(git('rev-parse','--show-prefix') || git('status','--porcelain','--','backend','frontend','docker-local'))
  throw Error('Run at the project root with committed application sources.');
const secret=()=>randomBytes(32).toString('base64');
const docker=(...a)=>run('docker',['--context','desktop-linux',...a],{stdio:'inherit'});
const capture=(...a)=>run('docker',['--context','desktop-linux',...a],{timeout:15000});
const root=fs.mkdtempSync(path.join(os.tmpdir(),'calibo-demo-'));
const id='demo-'+randomBytes(6).toString('hex');
const tag='calibo-render:'+id;
const pg='postgres:17-alpine@sha256:84962f84a57fd2e6333de040999ad81cb6497e10bbf428579955fec06c5db325';
const node='node:22-alpine@sha256:83d923b3c7447fd998cbada9d918d67f64efc7375a104f4ce681f0e8cd496400';
const containers=[];
let network=false;
function start(alias,image,env,options) {
  const cid=run('docker',['--context','desktop-linux','run','-d','--network',id,'--network-alias',alias,
    ...options,...Object.keys(env).flatMap(k=>['-e',k]),image],{env:{...process.env,...env}});
  assert.match(cid,/^[a-f0-9]{64}$/);
  containers.unshift(cid);
  return cid;
}
function wait(cid,label,fn) {
  for(let i=0;i<100;i++){
    if(capture('inspect','-f','{{.State.Running}}',cid)!=='true')
      throw Error(label+' stopped. OOMKilled='+capture('inspect','-f','{{.State.OOMKilled}}',cid));
    try { if(fn()) { console.log(label+' PASS'); return; } } catch {}
    Atomics.wait(new Int32Array(new SharedArrayBuffer(4)),0,0,1800);
  }
  throw Error(label+' timed out');
}
async function probe(){
  const get=p=>fetch('http://app:10081'+p,{redirect:'manual',signal:AbortSignal.timeout(6000)});
  const check=(v,label)=>{if(!v)throw Error(label);};
  const home=await get('/');
  const page=await home.text();
  check(home.ok && page.includes('id="root"'),'React root');
  for(const route of ['/login','/admin/dashboard','/trainer/dashboard','/learner/attendance','/profile']){
    const r=await get(route);
    check(r.ok && await r.text()===page,'Deep link '+route);
  }
  const script=page.match(/src="(\/assets\/[^"]+\.js)"/)?.[1];
  check(script,'Missing JS bundle');
  const js=await get(script);
  check(js.ok && /javascript/.test(js.headers.get('content-type')),'JS content type');
  const csrf=await get('/api/auth/csrf');
  check(csrf.ok && JSON.stringify(await csrf.json()).toLowerCase().includes('token'),'CSRF');
  const denied=await get('/api/attendance');
  check([401,403].includes(denied.status),'Unauthenticated API returned '+denied.status);
  console.log('React, role deep links, JS bundle, CSRF and private API guard PASS');
}
try {
  const tar=path.join(root,'src.tar');
  git('archive','--format=tar','-o',tar,'HEAD','frontend','backend','docker-local/init.sh');
  run('tar',['-xf',tar,'-C',root]);
  fs.unlinkSync(tar);
  fs.mkdirSync(path.join(root,'render'));
  for(const file of ['render/Dockerfile','render/Dockerfile.dockerignore','render/RenderUi.java','docker-local/init.sh'])
    fs.writeFileSync(path.join(root,file),fs.readFileSync(file,'utf8').replaceAll('\r\n','\n'));
  docker('build','--progress=plain','-f',path.join(root,'render/Dockerfile'),'-t',tag,root);
  docker('pull',pg);
  docker('pull',node);
  docker('network','create','--internal',id);
  network=true;
  const pw=secret(),jwt=secret();
  const db=start('db',pg,{POSTGRES_PASSWORD:secret(),POSTGRES_DB:'attendance_db',APP_PASSWORD:pw},
    ['--tmpfs','/var/lib/postgresql/data:rw,size=512m','-v',path.join(root,'docker-local/init.sh')+':/docker-entrypoint-initdb.d/01-role.sh:ro']);
  wait(db,'Temporary PostgreSQL',()=>capture('exec',db,'pg_isready','-h','127.0.0.1','-U','postgres').includes('accepting connections'));
  const app=start('app',tag,{PORT:'10081',DB_URL:'jdbc:postgresql://db:5432/attendance_db',DB_USERNAME:'attendance_app',
    DB_PASSWORD:pw,JWT_SECRET:jwt,APP_SECURITY_JWT_SECRET:jwt,AUTH_ALLOWED_ORIGINS:'https://demo.invalid'},
    ['--memory=512m','--memory-swap=512m']);
  const sql="SELECT count(*) FROM flyway_schema_history HAVING bool_and(success) AND bool_or(version='14')";
  wait(app,'Flyway V14',()=>Number(capture('exec',db,'psql','-XAt','-U','attendance_app','-d','attendance_db','-c',sql))>=14);
  wait(app,'App on custom PORT',()=>capture('run','--rm','--network',id,node,'node','-e',
    "fetch('http://app:10081/',{signal:AbortSignal.timeout(4000)}).then(r=>console.log(r.status)).catch(()=>{})")==='200');
  docker('run','--rm','--network',id,node,'node','-e','('+probe.toString()+')()');
  console.log('Local 512 MiB smoke test passed. Image retained:',tag);
} finally {
  for(const cid of containers)try{docker('rm','-f','-v',cid)}catch{process.exitCode=1}
  if(network)try{docker('network','rm',id)}catch{process.exitCode=1}
  fs.rmSync(root,{recursive:true,force:true});
}
