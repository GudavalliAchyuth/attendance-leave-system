import {spawn,spawnSync} from 'node:child_process';
import {readFileSync,existsSync} from 'node:fs';
import {join} from 'node:path';
import {randomUUID} from 'node:crypto';
import {setTimeout as delay} from 'node:timers/promises';

const docker = ['--context','desktop-linux'];
const project = 'calibo-attendance-local';
const db = project+'-db-1';
const name = project+'-setup-'+randomUUID().slice(0,10);
const env = {...process.env,COMPOSE_DISABLE_ENV_FILE:'1'};
for(const key of Object.keys(env)) if(key.startsWith('ADMIN_BOOTSTRAP_') || ['DOCKER_HOST','DOCKER_CONTEXT','COMPOSE_FILE','COMPOSE_PROFILES'].includes(key)) delete env[key];

function sql(query) {
  const result=spawnSync('docker',[...docker,'exec',db,'psql','-X','-qAt','-v','ON_ERROR_STOP=1','-U','attendance_app','-d','attendance_db','-c',query],{encoding:'utf8',timeout:12000,env});
  if(result.status!==0)throw Error('Could not query the Docker database. Check container status.');
  return result.stdout.trim();
}
const count=()=>sql('SELECT count(*) FROM public.users');
const admins=()=>sql("SELECT count(*) FROM public.users WHERE role='ADMIN' AND is_active AND username='dockeradmin'");

async function main(){
  if(process.argv[2]==='status'){
    console.log('Docker users:',count(),'Active dockeradmin:',admins());
    return;
  }
  if(!existsSync('compose.local.yaml')||!existsSync('docker-local/run.mjs')) throw Error('Run from the attendance-leave-system root.');
  if(count()!=='0')throw Error('Docker already has users. No accounts changed. Run status.');
  const secrets=JSON.parse(readFileSync(join(process.env.LOCALAPPDATA,'CaliboAttendance','local-docker','secrets.json'),'utf8'));
  for (const key of ['CALIBO_DB_PASSWORD','CALIBO_ROOT_PASSWORD','CALIBO_JWT_SECRET']){
    if(!secrets[key])throw Error('Missing local launcher credentials.');
    env[key]=secrets[key];
  }
  if(process.stdin.isTTY) throw Error('Run the PowerShell prompt from the instructions.');
  let encoded='';
  for await(const chunk of process.stdin)encoded+=chunk;
  const password=Buffer.from(encoded.trim(),'base64');
  if(password.toString().length<12||password.length>72||/[\r\n\0]/.test(password.toString()))throw Error('Use at least 12 characters and at most 72 UTF-8 bytes.');
  const command=[
    'set -eu',
    'IFS= read -r ADMIN_BOOTSTRAP_PASSWORD',
    'export ADMIN_BOOTSTRAP_PASSWORD',
    'export ADMIN_BOOTSTRAP_ENABLED=true ADMIN_BOOTSTRAP_USERNAME=dockeradmin',
    'export ADMIN_BOOTSTRAP_EMAIL=dockeradmin@example.test ADMIN_BOOTSTRAP_FULL_NAME="Docker Administrator"',
    'exec java -jar /app/application.jar --server.port=0 --server.address=127.0.0.1'
  ].join('\n');
  const child=spawn('docker',[...docker,'compose','-p',project,'-f','compose.local.yaml','run','--rm','--no-deps','-T','--name',name,'--entrypoint','/bin/sh','api','-c',command],{env,stdio:['pipe','pipe','pipe']});
  let ended=false, hint='';
  function log(data){
    const line=data.toString();
    if(/password.{0,50}(invalid|must|required|minimum|weak)/i.test(line))hint='Check password policy.';
    if(/outofmemory|cannot allocate memory/i.test(line))hint='Check available Docker memory.';
    if(/initial administrator account created successfully/i.test(line))console.log('Bootstrap reported success.');
  }
  child.stdout.on('data',log);child.stderr.on('data',log);
  child.once('error',()=>{ ended=true;hint='Docker command failed.'; });
  child.once('close',()=>{ended=true;});
  child.stdin.on('error',()=>{});
  child.stdin.write(password);
  child.stdin.end('\n');
  console.log('Waiting for first admin creation. Temporary container:',name);
  let interrupted=false;
  process.once('SIGINT',()=>{interrupted=true;});
  try {
    const limit=Date.now()+150000;
    while(!interrupted && Date.now()<limit){
      await delay(2500);
      if(admins()==='1'){
        console.log('PASS - dockeradmin is active in the Docker database.');
        return;
      }
      if(ended||count()!=='0')break;
    }
    throw Error('Creation not confirmed. Run status before retrying. '+hint);
  } finally {
    password.fill(0);
    if(!ended){
      const removed=spawnSync('docker',[...docker,'rm','-f',name],{env,timeout:20000,stdio:'ignore'});
      if(removed.status!==0)console.error('Check temporary container with docker ps -a --filter name='+name);
      child.kill();
    }
  }
}
main().catch(e=>{console.error(e instanceof SyntaxError?'Check the local secrets file.':e.message);process.exitCode=1;});
