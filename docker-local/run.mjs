import {spawnSync} from 'node:child_process';
import {existsSync,readFileSync,writeFileSync,mkdirSync} from 'node:fs';
import {randomBytes} from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {join} from 'node:path';
import {setTimeout as pause} from 'node:timers/promises';

const root=fileURLToPath(new URL('../',import.meta.url));
const action=process.argv[2]||'up';
const context=['--context','desktop-linux'];
const env={...process.env};
for(const key of Object.keys(env)) if(key.startsWith('COMPOSE_') || ['DOCKER_HOST','DOCKER_CONTEXT','DOCKER_TLS_VERIFY','DOCKER_CERT_PATH'].includes(key)) delete env[key];
env.COMPOSE_DISABLE_ENV_FILE='1';
function call(args,timeout=30000,quiet=false){
 const result=spawnSync('docker',args,{cwd:root,env,timeout,encoding:'utf8',stdio:quiet?'pipe':'inherit'});
 if(result.error) console.log('Docker command:',result.error.code);
 return result;
}
function fail(msg){console.error(msg);process.exit(1);}
if(!['up','check','stop','status','logs'].includes(action))fail('Choose up, check, stop, status or logs.');
if(action==='up'||action==='check'){
 const status=call(['desktop','status'],20000,true);
 console.log(status.stdout?.trim()||'Docker Desktop status unavailable.');
 if(/stopped/i.test(status.stdout||''))call(['desktop','start','--timeout','120'],130000);
}
let ready=false;
for(let n=0;n<4;n++){
 const result=call([...context,'info','--format','{{.OSType}} {{.ServerVersion}}'],25000,true);
 if(result.status===0 && result.stdout.trim().startsWith('linux ')){
   console.log('Linux engine ready:',result.stdout.trim());ready=true;break;
 }
 if(n===3){console.error(result.stderr?.slice(-500));break;}
 console.log('Waiting for Docker Desktop...');await pause(5000);
}
if(!ready){
 call(['context','ls'],10000);
 fail('Engine unavailable. Open Docker Desktop, check Linux containers and restart Desktop if needed. No stack was started.');
}
if(call(['compose','version']).status!==0)fail('Compose is unavailable.');
if(action==='check')process.exit(0);
const storage=join(process.env.LOCALAPPDATA||process.env.HOME,'CaliboAttendance','local-docker');
const file=join(storage,'secrets.json');
const names=['CALIBO_DB_PASSWORD','CALIBO_ROOT_PASSWORD','CALIBO_JWT_SECRET'];
if(!existsSync(file)){
 if(action!=='up')fail('Local credentials not found.');
 const volumes=call([...context,'volume','ls','--filter','label=com.docker.compose.project=calibo-attendance-local','-q'],20000,true);
 if(volumes.status!==0 || volumes.stdout.trim())fail('Could not confirm a fresh database. Restore the original local credentials before continuing.');
 mkdirSync(storage,{recursive:true});
 writeFileSync(file,JSON.stringify(Object.fromEntries(names.map(k=>[k,randomBytes(32).toString('base64')]))),{flag:'wx',mode:0o600});
}
const secrets=JSON.parse(readFileSync(file,'utf8'));
for(const name of names){
 if(!secrets[name])fail('Missing local secret: '+name);
 env[name]=secrets[name];
}
const compose=[...context,'compose','-p','calibo-attendance-local','-f','compose.local.yaml'];
if(action!=='up'){
 const args={status:['ps','-a'],stop:['stop'],logs:['logs','--tail','55','api','db','web']}[action];
 process.exit(call([...compose,...args],90000).status??1);
}
if(call([...compose,'config','--quiet']).status!==0)fail('Compose validation failed.');
if(call([...compose,'up','--build','-d','--wait','--wait-timeout','180'],1800000).status!==0){
 call([...compose,'ps','-a']);fail('Deployment did not finish. Review the first build error or use the logs command.');
}
console.log('Waiting for the UI and API through the local proxy...');
for(let n=0;n<45;n++){
 try{
  const get=path=>fetch('http://127.0.0.1:8088'+path,{signal:AbortSignal.timeout(3500),redirect:'manual'});
  const [web,csrf]=await Promise.all([get('/'),get('/api/auth/csrf')]);
  const ok=web.status===200 && web.headers.get('content-type')?.includes('text/html') &&
    csrf.status===200 && !csrf.headers.get('content-type')?.includes('text/html');
  await Promise.all([web.body?.cancel(),csrf.body?.cancel()]);
  if(ok){call([...compose,'ps']);console.log('PASS: UI and CSRF endpoint reached. Open http://localhost:8088 in a private window.');process.exit(0);}
 }catch{ /* startup in progress */ }
 await pause(3000);
}
call([...compose,'ps','-a']);fail('UI or API not ready. Run the logs command.');
