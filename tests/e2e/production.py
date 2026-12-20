"""Local production-profile checks using fresh services, synthetic credentials and a private TLS trust root."""
from pathlib import Path
import subprocess as sp
import tempfile,os,secrets,time,ssl,json,socket,http.client,psutil,sys
jar=Path('backend/target/resolvex-1.0.0.jar').resolve(strict=True)
raw=Path('benchmarks/raw-results')
def free():
 with socket.socket() as s:
  s.bind(('127.0.0.1',0))
  return str(s.getsockname()[1])
if psutil.virtual_memory().available<2100*1048576:raise SystemExit('Need 2.1 GB available to start isolated service checks')
project='rxcheck'+secrets.token_hex(6)
broker_port=free()
compose=['docker','compose','--project-name',project,'--file','tests/fixtures/recovery.yaml']
env={**os.environ,'RX_TEST_DB':secrets.token_hex(24),'RX_TEST_BROKER':secrets.token_hex(24),'RX_BROKER_PORT':broker_port}
def docker(*args,stdin=None,quiet=False):
 result=sp.run(compose+list(args),input=stdin,text=True,env=env,capture_output=True,timeout=150)
 if result.returncode:raise RuntimeError('Compose operation failed '+args[0]+': '+result.stderr[-400:].replace(env['RX_TEST_DB'],'***').replace(env['RX_TEST_BROKER'],'***'))
 return result.stdout.strip()
def port(service,number):return docker('port',service,str(number)).rsplit(':',1)[-1]
def sql(statement):
 return docker('exec','-T','db','psql','-XqAt','-U','postgres','-d','verify','-v','ON_ERROR_STOP=1',stdin=statement)
def waitfor(fn,seconds=50):
 deadline=time.monotonic()+seconds
 while time.monotonic()<deadline:
  if psutil.virtual_memory().available<800*1048576:raise RuntimeError('Low RAM, ending isolated test')
  try:
   if fn():return True
  except (OSError,ConnectionError,http.client.HTTPException):pass
  time.sleep(1)
 return False
results=[]
def check(label,success):
 global tick
 results.append(dict(name=label,passed=bool(success),ms=round((time.monotonic()-tick)*1000,1)))
 (raw/'production.json').write_text(json.dumps(results,indent=2))
 print(label,bool(success),flush=True)
 tick=time.monotonic()
 if not success:raise AssertionError(label)
def request(route,data=None,token=None):
 c=http.client.HTTPSConnection('127.0.0.1',int(web),timeout=4,context=context)
 headers={'Content-Type':'application/json','X-Resolve':'1'}
 if token:headers['Authorization']='Bearer '+token
 c.request('GET' if data==None else 'POST',route,None if data==None else json.dumps(data),headers)
 r=c.getresponse();body=r.read();c.close()
 return r.status,dict((k.lower(),v) for k,v in r.getheaders()),body
def inbox_count():
 c=http.client.HTTPConnection('127.0.0.1',int(mail),timeout=3)
 c.request('GET','/api/v1/messages');response=json.loads(c.getresponse().read());c.close()
 return response['total']
java_home=next(s.split('=',1)[1].strip() for s in sp.check_output(['java','-XshowSettings:properties','-version'],stderr=sp.STDOUT,text=True).splitlines() if 'java.home =' in s)
java=Path(java_home)/'bin'/('java.exe' if os.name=='nt' else 'java')
with tempfile.TemporaryDirectory(prefix='rx-tls-') as scratch:
 root=Path(scratch)
 key=secrets.token_hex(24)
 for args in [['-genkeypair','-keyalg','RSA','-keysize','2048','-dname','CN=localhost','-validity','1','-ext','SAN=IP:127.0.0.1,DNS:localhost'],['-exportcert','-rfc','-file','localhost.pem']]:
  sp.run(['keytool',*args,'-alias','localhost','-keystore','test.p12','-storetype','PKCS12','-storepass:env','RX_TLS_PASS'],cwd=root,env={**os.environ,'RX_TLS_PASS':key},check=True,capture_output=True)
 context=ssl.create_default_context(cafile=str(root/'localhost.pem'))
 child=None
 try:
  docker('up','-d','--wait','--wait-timeout','100','db','broker','inbox')
  secret=secrets.token_hex(24);password=secrets.token_hex(20)
  sql("create role rx_verify login password '"+secret+"';grant usage,create on schema public to rx_verify;")
  web=free();mail=port('inbox',8025)
  settings={k:v for k,v in os.environ.items() if k not in ('DEMO_PASSWORD','JAVA_TOOL_OPTIONS','SPRING_APPLICATION_JSON') and not k.startswith('SPRING_')}
  settings.update(SPRING_PROFILES_ACTIVE='prod',DB_USER='rx_verify',DB_PASSWORD=secret,DB_URL='jdbc:postgresql://127.0.0.1:'+port('db',5432)+'/verify',JWT_SECRET=secrets.token_hex(32),SERVER_PORT=web,SERVER_SSL_ENABLED='true',SERVER_SSL_KEY_STORE='file:./test.p12',SERVER_SSL_KEY_STORE_PASSWORD=key,SERVER_SSL_KEY_STORE_TYPE='PKCS12',SERVER_SSL_KEY_ALIAS='localhost',BIND='127.0.0.1',SPRING_RABBITMQ_HOST='127.0.0.1',SPRING_RABBITMQ_PORT=broker_port,SPRING_RABBITMQ_USERNAME='verify',SPRING_RABBITMQ_PASSWORD=env['RX_TEST_BROKER'],MAIL_HOST='127.0.0.1',MAIL_PORT=port('inbox',1025),RX_EXTRAS='true',POOL='4')
  scanner=os.environ.get('RX_DEFENDER')
  agent=Path.home()/'.m2/repository/org/jacoco/org.jacoco.agent/0.8.13/org.jacoco.agent-0.8.13-runtime.jar'
  options=['-javaagent:'+str(agent)+'=includes=rx.*,jmx=true,destfile='+str((Path('backend/target/jacoco.exec')).resolve())] if agent.exists() else []
  with (root/'api.log').open('w') as log:
   child=sp.Popen([str(java),*options,'-Xmx240m','-XX:ActiveProcessorCount=3','-jar',str(jar)],env=settings,cwd=root,stdout=log,stderr=sp.STDOUT)
  tick=time.monotonic()
  def ready():
   if child.poll()!=None:
    print([s[:160] for s in (root/'api.log').read_text(errors='replace').splitlines() if 'Caused by:' in s][-3:])
    raise RuntimeError('Local production profile failed to launch')
   return request('/actuator/health')[0]==200
  check('TLS with trusted local certificate',waitfor(ready,80))
  check('Production has no demo users',sql('select count(*) from users')=='0')
  check('Restricted database role',sql("select not rolsuper and not rolcreatedb from pg_roles where rolname='rx_verify'")=='t')
  check('Public schema documentation unavailable',request('/v3/api-docs')[0]==404)
  sql('create extension pgcrypto;')
  sql("insert into users(email,hash,role,department) values('fixture@rx.test',crypt('"+password+"',gen_salt('bf',10)),'EMPLOYEE','IT')")
  status,headers,body=request('/api/v1/auth/login',dict(email='fixture@rx.test',password=password))
  check('Production login and secure refresh attributes',status==200 and all(x in headers.get('set-cookie','') for x in ['Secure','HttpOnly','SameSite=Strict']))
  token=json.loads(body)['token']
  check('HSTS response over HTTPS','max-age=' in headers.get('strict-transport-security',''))
  check('JWT access over HTTPS',request('/api/v1/me',token=token)[0]==200)
  check('Anonymous requests denied',request('/api/v1/me')[0]==401)
  if scanner:
   headers={'Authorization':'Bearer '+token,'Content-Type':'application/json','Idempotency-Key':str(__import__('uuid').uuid4())}
   conn=http.client.HTTPSConnection('127.0.0.1',int(web),timeout=35,context=context)
   conn.request('POST','/api/v1/tickets',json.dumps(dict(title='Verify attachment',description='Private test',category='Hardware',impact=3,urgency=3)),headers)
   response=conn.getresponse()
   ticket=json.loads(response.read())['id']
   boundary=secrets.token_hex(16)
   headers['Content-Type']='multipart/form-data; boundary='+boundary
   body=('--'+boundary+'\r\nContent-Disposition: form-data; name="file"; filename="fixture.png"\r\nContent-Type: image/png\r\n\r\n').encode()+Path('docs/screenshots/mobile.png').read_bytes()+('\r\n--'+boundary+'--\r\n').encode()
   conn.request('POST','/api/v1/tickets/'+ticket+'/files',body,headers)
   response=conn.getresponse();response.read();conn.close()
   check('Clean PNG accepted with Windows Defender enabled',response.status==200 and sql("select count(*) from attachments")=='1')
  def account(name,role):
   addr=name+'@rx.test'
   sql("insert into users(email,hash,role,department) select '"+addr+"',hash,'"+role+"','IT' from users where email='fixture@rx.test'")
   return json.loads(request('/api/v1/auth/login',dict(email=addr,password=password))[2])['token']
  outsider=account('other','EMPLOYEE')
  if scanner:
   tid='/api/v1/tickets/'+ticket
   metadata=json.loads(request(tid,token=token)[2])
   file_uri=tid+'/files/'+metadata['files'][0]['id']
   check('Owner retrieves original PNG',request(file_uri,token=token)[2]==Path('docs/screenshots/mobile.png').read_bytes())
   check('Cross-account download denied',request(file_uri,token=outsider)[0]==404)
   check('Owner cannot change priority',request(tid,{'action':'priority','version':metadata['ticket']['version'],'text':'urgent','value':'1'},token)[0]==403)
   check('Rejected change rolled back',json.loads(request(tid,token=token)[2])['ticket']['version']==metadata['ticket']['version'])
  docker('kill','-s','SIGKILL','broker')
  notice=sql("insert into notifications(recipient,body) values('fixture@rx.test','Recovery test') returning id")
  assert notice.isdigit()
  check('Unsent notice retained during outage',waitfor(lambda:sql('select attempts>0 and sent is null and consumed is null from outbox_events where id='+notice)=='t',25))
  check('API remains available during broker outage',request('/api/v1/me',token=token)[0]==200)
  docker('start','broker')
  check('Recovered publisher and consumer after restart',waitfor(lambda:sql('select sent is not null and consumed is not null from outbox_events where id='+notice)=='t',90))
  check('Mailpit received one notice',inbox_count()==1)
  sql("update outbox_events set sent=null,next_attempt=now() where id="+notice)
  check('Replay published',waitfor(lambda:sql('select sent is not null from outbox_events where id='+notice)=='t',20))
  time.sleep(4)
  check('Committed replay does not duplicate mail',inbox_count()==1)
  sql('''create sequence injected_commit;
  grant usage on sequence injected_commit to rx_verify;
  create function interrupt_once() returns trigger language plpgsql as $$
  begin
   if new.consumed is not null and old.consumed is null and nextval('injected_commit')=1 then
    raise exception 'synthetic deferred failure';
   end if;
   return new;
  end $$;
  create constraint trigger fixture_commit after update on outbox_events deferrable initially deferred for each row execute function interrupt_once();''')
  crash=sql("insert into notifications(recipient,body) values('fixture@rx.test','Synthetic commit window') returning id")
  def outcome():
   return sql("select case when consumed is not null then 'done' when failed_at is not null then 'failed' else 'waiting' end from outbox_events where id="+crash)
  waitfor(lambda:outcome()!='waiting',25)
  state=outcome()
  print('Commit outcome', state, inbox_count(),flush=True)
  check('SMTP uncertainty held after rollback',state=='failed' and inbox_count()==2)
  operator=account('operator','ADMIN')
  url='/api/v1/delivery-failures/'+crash
  decision=dict(reason='Mailpit verified one copy',replays=0)
  check('Unreviewed mail replay denied',request(url,decision,operator)[0]==409)
  check('Acknowledge accepted message without replay',request(url+'/acknowledge',decision,operator)[0]==200)
  check('Stale acknowledgment denied',request(url+'/acknowledge',decision,operator)[0]==409)
  check('SMTP commit fault recovered',waitfor(lambda:sql('select consumed is not null from outbox_events where id='+crash)=='t',40))
  check('Deferred trigger reran on acknowledgment',int(sql('select last_value from injected_commit'))>=2)
  copies=inbox_count()-1
  (raw/'smtp-window.json').write_text(json.dumps(dict(initialState=state,mailCopies=copies,failuresInjected=1)))
  check('No duplicate after manual reconciliation',copies==1)
  sql('drop trigger fixture_commit on outbox_events;')

  if scanner:
   admin=account('manager','ADMIN')
   engineer=account('tech','ENGINEER')
   def read_ticket():
    return json.loads(request(tid,token=token)[2])['ticket']
   def update(who,action,text='',value=None):
    return request(tid,dict(version=read_ticket()['version'],action=action,text=text,value=value),who)[0]
   check('Override without reason rejected',update(admin,'priority','','1')==400)
   check('Priority override changes deadline',update(admin,'priority','Confirmed business impact','1')==200 and read_ticket()['deadline']!=metadata['ticket']['deadline'])
   check('Override audit records reason',b'Confirmed business impact' in request('/api/v1/resources/audit',token=admin)[2])
   check('Admin assigns unowned request',update(admin,'assign','','tech@rx.test')==200)
   check('Cannot resolve before acceptance',update(engineer,'RESOLVED','Invalid jump')==409)
   check('Assigned engineer starts work',update(engineer,'IN_PROGRESS')==200)
   check('Engineer resolves request',update(engineer,'RESOLVED','Verified')==200)
   check('Invalid satisfaction score rejected',update(token,'rate','','6')==400)
   check('Feedback recorded in analytics',update(token,'rate','','4')==200 and json.loads(request('/api/v1/metrics',token=token)[2])['summary']['satisfaction']==4)
   sql("update tickets set resolved=now()-interval '8 days' where id='"+ticket+"'")
   check('Reopening after seven days rejected',update(token,'REOPENED')==409)
   check('Owner closes request',update(token,'CLOSED')==200)
   check('Closed ticket is terminal',update(token,'REOPENED')==409)

 finally:
  if child and child.poll()==None:
   try:
    if options:sp.run([str(java),'-Xmx96m','scripts/testing/Dump.java',str(child.pid)],timeout=20,check=False)
   finally:child.terminate();child.wait(timeout=20)
  docker('down','--volumes','--timeout','8')
