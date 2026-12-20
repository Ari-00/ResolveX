import json,uuid,time,os,urllib.request as http,urllib.error,concurrent.futures
from pathlib import Path
from playwright.sync_api import sync_playwright
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
base="http://127.0.0.1:18083/api/v1/"
raw=Path("benchmarks/raw-results")
results=[]
start=time.monotonic()
def check(name,ok):
 global start
 results.append(dict(name=name,passed=bool(ok),ms=round((time.monotonic()-start)*1000,2)))
 start=time.monotonic()
 (raw/'live.json').write_text(json.dumps(results,indent=2))
 print(name,bool(ok),flush=True)
def call(token,path,data=None,expected=200,key=None):
 h={'X-Resolve':'1','Content-Type':'application/json','Idempotency-Key':key or str(uuid.uuid4())}
 if token:h['Authorization']='Bearer '+token
 req=http.Request(base+path,None if data is None else json.dumps(data).encode(),h)
 try:
  with http.urlopen(req,timeout=15) as r:
   if expected!=200:return r.status
   return json.loads(r.read() or 'null')
 except urllib.error.HTTPError as e:
  if expected!=200:return e.code
  print(path,e.code,e.read()[:180]);raise
def login(name):return call('',"auth/login",dict(email=name+"@rx.test",password=pw))['token']
check("Anonymous denied",call('','me',expected=401)==401)
a=login('admin');e=login('employee');other=login('employee2')
check("Role dashboards",all('summary' in call(x,'metrics') for x in [a,e,login('engineer')]))
check('Audit restricted',call(e,'resources/audit',expected=403)==403)
draft=dict(title='Office printer needs a new cartridge',description='Pages are coming out blank.',category='Hardware',impact=2,urgency=2)
key=str(uuid.uuid4())
tid=call(e,'tickets',draft,key=key)['id']
check('Duplicate submit returns original',tid==call(e,'tickets',draft,key=key)['id'])
path='tickets/'+tid
check('Ownership enforced',call(other,path,expected=404)==404)
def get():return call(e,path)['ticket']
eng=login(get()['engineer'].split('@')[0])
check('Hardware skill selected',get()['engineer']=='tech@rx.test')
def act(who,action,text=''):
 return call(who,path,dict(action=action,text=text,version=get()['version']))
v=get()['version']
with concurrent.futures.ThreadPoolExecutor(2) as pool:
 codes=list(pool.map(lambda _:call(eng,path,dict(action='IN_PROGRESS',version=v),expected=409),range(2)))
check('Concurrent acceptance 200 and 409',sorted(codes)==[200,409])
act(eng,'note','private diagnosis')
check('Internal notes excluded','private diagnosis' not in str(call(e,path)))
check('Resolution needs notes',call(eng,path,dict(action='RESOLVED',version=get()['version']),expected=400)==400)
act(eng,'PENDING_USER');act(eng,'IN_PROGRESS');act(eng,'RESOLVED','Replaced cartridge')
check('Resolved with notes',get()['solution']=='Replaced cartridge')
act(e,'REOPENED');check('Employee reopening',get()['status']=='REOPENED')
call(a,path,dict(action='assign',value='engineer@rx.test',version=get()['version']))
check('Admin reassignment',get()['engineer']=='engineer@rx.test')
group='VPN gateway connection failure '+uuid.uuid4().hex[:8]
for name in ['employee','employee2','employee3','employee4','employee5']:
 last=call(login(name),'tickets',dict(draft,title=group,category='Network',impact=1,urgency=1))['id']
inc=call(a,'tickets/'+last)['ticket']['incident']
check('Five distinct reporters',inc and len(call(a,'incidents/'+str(inc)))>=5)
if inc:
 for decision in ['CONFIRMED','UPDATE','RESOLVED']:call(a,'resources/incidents',dict(name=str(inc),value=decision,note='Gateway routing restored',snapshot=call(a,'incidents/'+str(inc)+'/review')['summary']['snapshot']))
 check('Bulk resolution',all(t['status']=='RESOLVED' for t in call(a,'incidents/'+str(inc))))
with sync_playwright() as p:
 browser=p.chromium.launch(channel='chrome',headless=True)
 page=browser.new_page(viewport={'width':1440,'height':960})
 page.set_default_timeout(9000)
 page.on('pageerror',lambda error:print(str(error)[:200]))
 page.goto('http://127.0.0.1:'+os.getenv('UI_PORT','5183'))
 page.get_by_label('Work email').fill('admin@rx.test')
 page.get_by_label('Password').fill(pw)
 page.get_by_role('button',name='Sign in').click()
 page.get_by_text('Ticket volume').wait_for()
 for label,width in [('desktop',1440),('mobile',390)]:
  page.set_viewport_size({'width':width,'height':920})
  page.wait_for_timeout(1200)
  page.screenshot(path='docs/screenshots/'+label+'.png',full_page=True)
  check(label+' dashboard fits',page.evaluate('document.documentElement.scrollWidth<=innerWidth'))
 page.set_viewport_size({'width':1400,'height':900})
 page.get_by_text('Analytics',exact=True).click()
 with page.expect_download() as dl:page.get_by_text('Export CSV').click()
 check('Analytics CSV','total' in dl.value.path().read_text())
 browser.close()
