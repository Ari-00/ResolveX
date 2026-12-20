"""Only for disposable rxtests projects, never an existing demo."""
import os,json,time,uuid,concurrent.futures,threading,subprocess,urllib.request,urllib.error
from pathlib import Path
project=os.environ['RX_TEST_PROJECT']
assert project.startswith('rxtests') and len(project)==19
raw=Path('benchmarks/raw-results')
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
def sql(q):
 return subprocess.check_output(['docker','compose','-p',project,'-f','tests/fixtures/recovery.yaml','exec','-T','db','psql','-qAt','-v','ON_ERROR_STOP=1','-U','postgres','rx'],input=q,text=True).strip()
results=[]
last=time.monotonic()
def test(name,ok):
 global last
 results.append(dict(name=name,passed=bool(ok),ms=round((time.monotonic()-last)*1000,2)))
 (raw/'r4.json').write_text(json.dumps(results,indent=2));last=time.monotonic()
 print(name,ok,flush=True)
 if not ok:raise AssertionError(name)
def api(token,path,data=None,key=None,status=False):
 h={'Content-Type':'application/json','X-Resolve':'1','Idempotency-Key':key or str(uuid.uuid4())}
 if token:h['Authorization']='Bearer '+token
 req=urllib.request.Request('http://127.0.0.1:18083/api/v1/'+path,None if data is None else json.dumps(data).encode(),h)
 try:
  with urllib.request.urlopen(req,timeout=12) as r:return r.status if status else json.loads(r.read() or 'null')
 except urllib.error.HTTPError as e:
  if status:return e.code
  print(path,e.code);raise
def race(tasks):
 barrier=threading.Barrier(len(tasks))
 def do(f):barrier.wait(10);return f()
 with concurrent.futures.ThreadPoolExecutor(len(tasks)) as p:return list(p.map(do,tasks))
def login(name):return api('',"auth/login",dict(email=name+"@rx.test",password=pw))['token']
sql("""
insert into departments values ('R4');
insert into users(email,hash,role,department,skill,available)
select 'r4'||i||'@rx.test',hash,case when i<=2 then 'ENGINEER' else 'EMPLOYEE' end,'R4','Network',false from users,generate_series(1,7)i where email='employee@rx.test';
""")
a,b,*reporters=[login('r4'+str(i)) for i in range(1,8)]
emp=reporters[0];outside=login('engineer');admin=login('admin')
draft=dict(title='Unavailable access point',description='Restricted details',impact=1,urgency=2,category='Network')
key=str(uuid.uuid4())
def submit(user=emp,body=draft,k=None):return api(user,'tickets',body,k)['id']
ids=race([lambda:submit(k=key),lambda:submit(k=key)])
tid=ids[0];path='tickets/'+tid
test('Parallel retries and lost response reuse one ID',ids[1]==tid==submit(k=key))
test('Conflicting retry rejected',api(emp,'tickets',dict(draft,title='Changed'),key,True)==409)
test('Unavailable engineer cannot see pool',api(a,'offers')==[])
sql("update users set available=true where department='R4' and role='ENGINEER'")
offer=api(a,'offers')[0];url='offers/'+tid
test('Minimal matching offers',offer==api(b,'offers')[0] and set(offer)=={'id','number','priority','version','category'})
def claim(token):return api(token,url,{'version':offer['version']},status=True)
test('Department and role restrictions',claim(outside)==404 and claim(emp)==403 and all(o['id']!=tid for o in api(outside,'offers')))
codes=race([lambda:claim(a),lambda:claim(b)])
test('Distinct eligible sessions yield one winner and one conflict',sorted(codes)==[200,409])
winner,loser=(a,b) if codes[0]==200 else (b,a)
detail=api(winner,path)
test('Single owner and history with no loser access',api(loser,path,status=True)==404 and detail['ticket']['status']=='IN_PROGRESS' and sum(h['body']=='Claimed and started work' for h in detail['history'])==1)
owner=detail['ticket']['engineer'];assert owner in ['r41@rx.test','r42@rx.test']
api(winner,path,dict(action='RESOLVED',text='Verified',version=detail['ticket']['version']))
sql("update users set available=false where department='R4' and role='ENGINEER'")
api(emp,path,dict(action='REOPENED',version=api(emp,path)['ticket']['version']))
reopened=api(emp,path)['ticket']
test('Reopening without capacity returns to pool',reopened['engineer']==None and reopened['status']=='OPEN')
sql("""update users set available=true where email='r41@rx.test';
insert into tickets(title,description,department,category,status,creator,engineer,priority,deadline)
select 'Queue '||i,'fixture','R4','Network','ASSIGNED','r43@rx.test','r41@rx.test',3,now()+interval '12 hours' from generate_series(1,19)i;""")
ids=race([lambda:submit(body=dict(draft,title='Last seat')),lambda:submit(body=dict(draft,title='Second request'))])
test('Concurrent creations do not exceed 20',sum(bool(api(emp,'tickets/'+i)['ticket']['engineer']) for i in ids)==1 and sql("select count(*) from tickets where engineer='r41@rx.test' and resolved is null")=='20')
base=dict(draft,title='Regional tunnel disconnected north r4',category='Access')
start=time.perf_counter()
group=race([(lambda u=u:submit(u,base)) for u in reporters])
first=api(admin,'tickets/'+group[0])['ticket']['incident']
assert isinstance(first,int)
ms=1000*(time.perf_counter()-start)
test('Concurrent cluster produces one parent',all(api(admin,'tickets/'+t)['ticket']['incident']==first for t in group))
latency=sql("select round(extract(epoch from (min(n.created)-i.created))*1000,3) from incidents i join notifications n on n.body='Suspected incident #'||i.id where i.id="+str(first)+" group by i.created")
test('Incident administrator notified',latency!='')
(raw/'cluster-timing.json').write_text(json.dumps(dict(batchToObservedMs=round(ms,3),incident=first,notificationTimestampDeltaMs=float(latency))))
for _ in range(5):group+=race([lambda:submit(emp,base) for i in range(4)])
def review(page=0):return api(admin,'incidents/'+str(first)+'/review?page='+str(page))
def act(action,snapshot=''):return api(admin,'resources/incidents',dict(name=str(first),value=action,note='Routing restored',snapshot=snapshot),status=True)
test('Confirmation succeeds',act('CONFIRMED')==200)
r=review()
test('All 25 records available in two pages',r['summary']['linked']==25 and set(group)=={t['id'] for t in r['rows']+review(1)['rows']})
late=submit(emp,base)
test('Stale selection after new link rejected',act('RESOLVED',r['summary']['snapshot'])==409)
stale=review()['summary']['snapshot']
tp='tickets/'+late
def edit(action,version):return api(admin,tp,dict(action=action,text='Already resolved',version=version),status=True)
v=api(admin,tp)['ticket']['version']
test('Concurrent administrator edits conflict',sorted(race([lambda:edit('comment',v),lambda:edit('comment',v)]))==[200,409])
sql("update tickets set status='RESOLVED',solution='Previous repair',resolved=now(),version=version+1 where id='"+late+"'")
test('Partial resolution requires refreshed preview',act('RESOLVED',stale)==409 and review()['summary']['unresolved']==25)
test('Bulk resolution preserves prior outcome',act('RESOLVED',review()['summary']['snapshot'])==200 and review()['summary']['unresolved']==0 and api(admin,tp)['ticket']['solution']=='Previous repair')
test('Each linked request retains its own resolution event',sql("select count(distinct ticket) from history where body like 'Incident #"+str(first)+" RESOLVED%'")=='25')
test('SLA alerts reached engineer and admin',sql("select count(distinct recipient) from notifications where body like '%SLA 100%' and recipient in ('engineer@rx.test','admin@rx.test')")=='2')

test('Oversize JSON blocked',api(emp,'tickets',dict(draft,description='x'*66000),status=True)==413)
test('Employee cannot inspect exhausted events',api(emp,'delivery-failures',status=True)==403)
event=sql("""begin;
insert into notifications(recipient,body) values('r43@rx.test','fixture') returning id;
update outbox_events set attempts=5,failed_at=now(),failure_stage='PUBLISH' where id=currval(pg_get_serial_sequence('notifications','id'));commit;""")
assert event.isdigit()
failures=api(admin,'delivery-failures')
entry=next(x for x in failures if str(x['id'])==event)
test('Failed delivery list excludes bodies',set(entry)=={'id','stage','attempts','replays','failed'})
replay='delivery-failures/'+event
reason={'reason':'R4 verified recovery','replays':entry['replays']}
test('Replay restricted to admin',api(emp,replay,reason,status=True)==403)
test('Replay race returns one conflict',sorted(race([lambda:api(admin,replay,reason,status=True),lambda:api(admin,replay,reason,status=True)]))==[200,409])
test('Replay audit retained',sql("select count(*) from audit where action='Replay notification "+event+" R4 verified recovery'")=='1')
private='R4-internal-data'
row=submit(emp,dict(draft,title='=SUM(1,2)'))
api(admin,'tickets/'+row,dict(action='note',text=private,version=api(admin,'tickets/'+row)['ticket']['version']))
def download(who,fmt):
 req=urllib.request.Request('http://127.0.0.1:18083/api/v1/reports/'+fmt+'?from=2000-01-01&to=2100-01-01',headers={'Authorization':'Bearer '+who})
 return urllib.request.urlopen(req,timeout=20).read()
ticket_csv=download(emp,'tickets').decode()
test('Ticket export escapes formula and excludes private notes',"'=SUM(1,2)" in ticket_csv and private not in ticket_csv)
test('Ticket CSV scoped to owner',b'=SUM(1,2)' not in download(reporters[2],'tickets'))
import pymupdf
with pymupdf.open(stream=download(emp,'pdf'),filetype='pdf') as report:
 content=report[0].get_text()
 test('PDF is readable and scoped',len(report)==1 and 'EMPLOYEE' in content and 'Total tickets' in content and private not in content)
test('Date filter enforced',api(emp,'reports/pdf?from=2026-01-05&to=2026-01-01',status=True)==400)
test('Source cap across synthetic accounts',429 in [api('','auth/login',{'email':str(uuid.uuid4())+'@rx.test','password':'bad'},status=True) for _ in range(31)])
