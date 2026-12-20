"""Use fresh Compose services and a separate browser/API pair. Run from the ResolveX root."""
import os,sys,subprocess as sp,time,socket,secrets,urllib.request,json,psutil,tempfile
from pathlib import Path

def free():
 with socket.socket() as s:
  s.bind(('127.0.0.1',0))
  return str(s.getsockname()[1])

if psutil.virtual_memory().available<2100*1048576:raise SystemExit('Need 2.1 GB free for local tests')
for port in (18083,18084,5184):
 with socket.socket() as s:s.bind(('127.0.0.1',port))
project='rxtests'+secrets.token_hex(6)
args=['docker','compose','--project-name',project,'--file','tests/fixtures/recovery.yaml']
env={**os.environ,'RX_TEST_PROJECT':project,'RX_TEST_DB':secrets.token_hex(24),'RX_TEST_BROKER':secrets.token_hex(24),'RX_BROKER_PORT':free(),'UI_PORT':'5184'}
def docker(*words,stdin=None):
 return sp.check_output(args+list(words),env=env,input=stdin,text=True,timeout=140).strip()
def exposed(service,port):return docker('port',service,str(port)).rsplit(':',1)[-1]
def sql(statement,db='rx',*opts):
 return docker('exec','-T','db','psql','-qAt','-U','postgres','-d',db,'-v','ON_ERROR_STOP=1',*opts,stdin=statement)
def ready(url):
 for attempt in range(60):
  if api.poll()!=None:raise RuntimeError('Test API stopped')
  try:
   with urllib.request.urlopen(url,timeout=3) as res:
    if res.status==200:return
  except OSError:time.sleep(1)
 raise TimeoutError('Not ready '+url)
raw=Path('benchmarks/raw-results')
java_home=next(l.split('=',1)[1].strip() for l in sp.check_output(['java','-XshowSettings:properties','-version'],stderr=sp.STDOUT,text=True).splitlines() if 'java.home =' in l)
java=Path(java_home)/'bin'/('java.exe' if os.name=='nt' else 'java')
agent=Path.home()/'.m2/repository/org/jacoco/org.jacoco.agent/0.8.13/org.jacoco.agent-0.8.13-runtime.jar'
api=ui=None
try:
 docker('up','-d','--wait','--wait-timeout','110')
 if os.getenv('RX_LADDER')=='1':
  sql('create database prior','verify')
  migrations=sorted(Path('backend/src/main/resources/db/migration').glob('V*.sql'))
  assert migrations[3].name.startswith('V4__')
  for m in migrations[:3]:sql(m.read_text(encoding='utf8'),'prior')
  sql("insert into notifications(recipient,body) values('fixture@rx.test','test');update outbox_events set attempts=5",'prior')
  sql('create database upgraded template prior','verify')
  sql(migrations[3].read_text(),'upgraded')
  sql(migrations[4].read_text(),'upgraded')
  assert sql("select count(*) from outbox_events where sending_at is null and delivery_attempts=0",'upgraded')=='1'
  upgraded=sql("select count(*) from outbox_events where failure_stage='PUBLISH' and failed_at is not null and replay_count=0",'upgraded')
  assert upgraded=='1' and sql("select count(*) from notifications",'prior')=='1'
  (raw/'upgrade.json').write_text(json.dumps(dict(fromVersion=3,toVersion=5,method='PostgreSQL template copy and SQL files',failedEventsPreserved=int(upgraded))))
 sql('create database rx','verify')
 env.update(DB_URL='jdbc:postgresql://127.0.0.1:'+exposed('db',5432)+'/rx',DB_PASSWORD=env['RX_TEST_DB'],DB_USER='postgres',JWT_SECRET=secrets.token_hex(32),SERVER_PORT='18083',MANAGEMENT_SERVER_PORT='18084',POOL='5',SPRING_PROFILES_ACTIVE='dev',RX_EXTRAS='true',SPRING_DATA_REDIS_PORT=exposed('cache',6379),SPRING_RABBITMQ_PORT=env['RX_BROKER_PORT'],SPRING_RABBITMQ_USERNAME='verify',SPRING_RABBITMQ_PASSWORD=env['RX_TEST_BROKER'],MAIL_PORT=exposed('inbox',1025),RX_INBOX_PORT=exposed('inbox',8025),RX_INTERVAL='2000')
 if os.getenv('RX_LADDER')=='1':env.update(POOL='8',SPRING_PROFILES_ACTIVE='dev,benchmark',SPRING_MAIL_PORT=env['MAIL_PORT'])
 with tempfile.TemporaryFile() as output:
  api=sp.Popen([str(java),'-Xmx256m','-XX:ActiveProcessorCount=3','-javaagent:'+str(agent)+'=includes=rx.*,jmx=true,destfile=target/jacoco.exec','-jar','target/resolvex-1.0.0.jar'],env=env,cwd='backend',stdout=output,stderr=sp.STDOUT)
  ready('http://127.0.0.1:18084/actuator/health')
  if os.environ.get('RX_LADDER')=='1':
   sys.path.insert(0,str(Path('tests/performance').resolve()))
   from ladder import run
   time.sleep(2);run(env,api,sql,docker);sys.exit(0)
  ui=sp.Popen(['node','node_modules/vite/bin/vite.js','--port','5184','--strictPort'],cwd='frontend',stdout=output,stderr=sp.STDOUT)
  ready('http://127.0.0.1:5184/')
  time.sleep(2)
  assert sql("select count(*) from users where role='ADMIN'")=='1'
  sql(Path('scripts/seed/demo.sql').read_text(),'rx','-v','employees=100','-v','engineers=10','-v','tickets=1000')
  sql(Path('tests/fixtures/sla.sql').read_text())
  for name,data in [('verify','live'),('browser','browser'),('security','security'),('admin','admin'),('recovery','recovery'),('revision','revision'),('extras','extras'),('accessibility','a11y'),('contention','r4')]:
   if os.getenv('RX_FOCUS') and name!='contention':continue
   if name=='contention':time.sleep(5)
   if psutil.virtual_memory().available<800*1048576:raise RuntimeError('Low memory. Stopping tests.')
   if name=='security':
    levels=sql("select threshold,count(*) from sla_events join tickets on ticket=id where title='Office Wi-Fi unavailable' group by threshold order by threshold")
    (raw/'sla.txt').write_text(levels+'\n')
   if name=='extras':time.sleep(4)
   sp.run([sys.executable,'tests/e2e/'+name+'.py'],env=env,check=True,timeout=125)
   checks=json.loads((raw/(data+'.json')).read_text())
   if not checks or not all(r['passed'] for r in checks):raise AssertionError(name+' failed')
   print(name,len(checks),'passed',flush=True)
  sp.run([str(java),'-Xmx96m','scripts/testing/Dump.java',str(api.pid)],check=True,timeout=25)
finally:
 for proc in (ui,api):
  if proc and proc.poll()==None:proc.terminate();proc.wait(timeout=20)
 docker('down','--volumes','--timeout','8')
