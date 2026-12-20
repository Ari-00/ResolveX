from pathlib import Path
from playwright.sync_api import sync_playwright
import time,json,os,sys
env=dict(l.split('=',1) for l in Path('.env').read_text().splitlines() if '=' in l)
t=time.monotonic()
rows=[]
def record(name,result):
 global t
 print(name,result,flush=True)
 rows.append(dict(name=name,passed=bool(result),ms=round((time.monotonic()-t)*1000,1)))
 t=time.monotonic()
 Path('benchmarks/raw-results/'+sys.argv[1]+'.json').write_text(json.dumps(rows,indent=2))
with sync_playwright() as p:
 if sys.argv[1]=='compose':
  server='http://127.0.0.1:'+os.getenv('WEB_PORT','5183')
  api=p.request.new_context(base_url=server,extra_http_headers={'X-Resolve':'1'})
  for attempt in range(40):
   try:
    if api.get('/api/v1/me').status==401:break
   except Exception:
    if attempt==39:raise
   time.sleep(2)
  else:raise RuntimeError('API did not become ready')
  for user in ['employee','engineer','admin']:
   login=api.post('/api/v1/auth/login',data=dict(email=user+'@rx.test',password=env['DEMO_PASSWORD']))
   if not login.ok:record(user+' login',False);raise RuntimeError('Login rejected with HTTP '+str(login.status))
   token=login.json()['token']
   headers={'Authorization':'Bearer '+token}
   record(user+' via Nginx',api.get('/api/v1/me',headers=headers).json()['user']['role']==user.upper() and api.get('/api/v1/metrics',headers=headers).ok)
  record('Probe unavailable in regular demo',api.post('/api/v1/probe/notify?inline=true',headers=headers,data={}).status in (403,404))
  browser=p.chromium.launch(channel='chrome',headless=True)
  page=browser.new_page()
  page.goto(server)
  page.get_by_label('Work email').wait_for(timeout=10000)
  ok=page.evaluate("""t=>new Promise(resolve=>{let s=new WebSocket('ws://'+location.host+'/api/v1/live');s.onopen=()=>s.send(t);s.onmessage=e=>{resolve(e.data==='ready');s.close()};setTimeout(()=>resolve(false),4000)})""",token)
  record('WebSocket upgrade through Nginx',ok)
  if os.getenv('RX_IMAGE_TEST')=='1':
   import uuid
   page.get_by_label('Work email').fill('admin@rx.test')
   page.get_by_label('Password').fill(env['DEMO_PASSWORD'])
   page.get_by_role('button',name='Sign in').click()
   page.get_by_role('link',name='Team',exact=True).click()
   page.get_by_role('button',name='Edit employee4@rx.test',exact=True).click()
   record('Roster edit loads correct identity',page.locator('form:has(button:text("Save user")) input[name="name"]').input_value()=='employee4@rx.test' and page.locator('form:has(button:text("Save user")) select[name="value"]').input_value()=='EMPLOYEE')
   page.screenshot(path='docs/screenshots/routing.png',full_page=True)
   paths=[]
   for name in ['employee','employee2','employee3','employee4','employee5']:
    session=api.post('/api/v1/auth/login',data=dict(email=name+'@rx.test',password=env['DEMO_PASSWORD'])).json()['token']
    auth={'Authorization':'Bearer '+session}
    item=api.post('/api/v1/tickets',headers={**auth,'Idempotency-Key':str(uuid.uuid4())},data=dict(title='Lab switch orange fault',description='Synthetic',impact=1,urgency=2,category='Hardware'))
    paths.append('/api/v1/tickets/'+item.json()['id'])
   def ticket(path):return api.get(path,headers=headers).json()['ticket']
   incident=ticket(paths[0])['incident']
   record('Five reports share a suspected incident',bool(incident) and all(ticket(path)['incident']==incident for path in paths))
   result=api.post('/api/v1/resources/incidents',headers=headers,data=dict(name=str(incident),value='REJECTED',note='Independent local faults'))
   record('Rejection unlinks all individual reports',result.ok and all(ticket(path)['incident'] is None for path in paths))
   page.evaluate('''t=>{window.s=new WebSocket('ws://'+location.host+'/api/v1/live');s.onopen=()=>s.send(t);s.onmessage=e=>window.ready=e.data==='ready'}''',session)
   def await_socket(expression):
    for attempt in range(50):
     if page.evaluate(expression):return True
     page.wait_for_timeout(250)
    return False
   assert await_socket('()=>window.ready===true')
   changed=api.post('/api/v1/resources/team',headers=headers,data=dict(name='employee5@rx.test',value='ENGINEER',department='IT',skill='Hardware',available='yes'))
   record('Role change invalidates prior access',changed.ok and api.get('/api/v1/me',headers=auth).status in (401,403))
   record('Role change closes live session',await_socket('()=>window.s.readyState===3'))
  browser.close()
 elif sys.argv[1]=='observability':
  url='http://127.0.0.1:'+os.getenv('RX_GRAFANA_PORT','13000')
  if os.getenv('RX_GRAFANA_PORT'):
   env['GRAFANA_PASSWORD']=os.environ['GRAFANA_PASSWORD']
   host='http://127.0.0.1:'+os.environ['WEB_PORT']
   traffic=p.request.new_context(base_url=host,extra_http_headers={'X-Resolve':'1'})
   auth=traffic.post('/api/v1/auth/login',data=dict(email='admin@rx.test',password=env['DEMO_PASSWORD'])).json()
   for i in range(5):
    assert traffic.get('/api/v1/me',headers={'Authorization':'Bearer '+auth['token']}).ok
    time.sleep(1)
   time.sleep(16)
  api=p.request.new_context(base_url=url,http_credentials={'username':'admin','password':env['GRAFANA_PASSWORD'],'send':'always'})
  record('Grafana database healthy',api.get('/api/health').json()['database']=='ok')
  dashboard=api.get('/api/dashboards/uid/rx-service').json()['dashboard']
  record('11 provisioned panels',len(dashboard['panels'])==11)
  endpoint='/api/datasources/proxy/uid/rx/api/v1/query'
  for job in ['resolvex','broker']:
   result=[]
   for iteration in range(8):
    result=api.get(endpoint,params={'query':'up{job="'+job+'"}'}).json()['data']['result']
    if result and result[0]['value'][1]=='1':break
    time.sleep(3)
   record(job+' scrape healthy',bool(result and result[0]['value'][1]=='1'))
  browser=p.chromium.launch(channel='chrome',headless=True)
  if os.getenv('RX_GRAFANA_PORT'):
   panels=[]
   for panel in dashboard['panels']:
    query=panel['targets'][0]['expr']
    result=api.get(endpoint,params={'query':query}).json()
    values=[r['value'][1] for r in result.get('data',{}).get('result',[])]
    panels.append(dict(title=panel['title'],query=query,status=result['status'],values=values))
   Path('benchmarks/raw-results/grafana4.json').write_text(json.dumps(panels,indent=2))
  ctx=browser.new_context(viewport={'width':1440,'height':960})
  ctx.request.post(url+'/login',data={'user':'admin','password':env['GRAFANA_PASSWORD']})
  page=ctx.new_page()
  page.goto(url+'/d/rx-service/operations?orgId=1&from=now-5m&to=now&kiosk')
  page.get_by_text('HTTP requests / s',exact=True).first.wait_for(timeout=25000)
  page.get_by_text("JVM used bytes",exact=True).first.wait_for(timeout=15000)
  page.wait_for_timeout(5500)
  print(page.locator("body").inner_text()[:650])
  page.screenshot(path='docs/screenshots/monitoring.png',full_page=False)
  record('Dashboard rendered in Chrome',page.get_by_text('HTTP requests / s',exact=True).first.is_visible() and page.locator('canvas').count()>0)
  browser.close()
