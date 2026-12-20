from pathlib import Path
from playwright.sync_api import sync_playwright
import os,time,json,uuid
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
rows=[]
start=time.monotonic()
def test(name,ok):
 global start
 rows.append(dict(name=name,passed=bool(ok),ms=round(1000*(time.monotonic()-start),1)))
 start=time.monotonic()
 Path('benchmarks/raw-results/revision.json').write_text(json.dumps(rows,indent=2))
 print(name,ok,flush=True)
with sync_playwright() as p:
 api=p.request.new_context(base_url='http://127.0.0.1:18083/api/v1/',extra_http_headers={'X-Resolve':'1'})
 def login(name):
  return {'Authorization':'Bearer '+api.post('auth/login',data=dict(email=name+'@rx.test',password=pw)).json()['token']}
 a=login('admin'); e=login('employee'); other=login('employee5')
 config=api.get('me',headers=a).json()['routing']
 test('Non-admin cannot set weights',api.put('routing',data=config,headers=e).status==403)
 test('Require 100 percent total',api.put('routing',data={**config,'skill':0},headers=a).status==400)
 changed=api.put('routing',data={**config,'skill':45,'capacity':25},headers=a).json()
 try:
  test('JPA version advanced',changed.get('version')==config['version']+1)
  test('Stale policy edit returns conflict',api.put('routing',data=config,headers=a).status==409)
 finally:
  if 'version' in changed:api.put('routing',data={**config,'version':changed['version']},headers=a)
 profile=api.get('me',headers=e).json()['profile']
 try:
  api.put('profile',data=dict(displayName='Casey',dark=True,alerts=False),headers=e)
  test('Preferences saved',api.get('me',headers=e).json()['profile']==dict(name='Casey',dark=True,alerts=False))
 finally:api.put('profile',data=dict(displayName=profile['name'],dark=profile['dark'],alerts=profile['alerts']),headers=e)
 address='specialist'+uuid.uuid4().hex[:8]+'@rx.test'
 department='Lab '+uuid.uuid4().hex[:8]
 api.post('resources/departments',headers=a,data={'name':department})
 record=dict(name=address,department=department,value='ENGINEER',available='yes',skill='Network',skills='Access,Hardware')
 api.post('resources/team',headers=a,data=record)
 person=next(x for x in api.get('resources/team',headers=a).json() if x['email']==address)
 test('Multiple skill persistence',person['additional']=='Access, Hardware')
 test('Invalid skill rolls back',api.post('resources/team',headers=a,data={**record,'skills':'Missing category'}).status==400 and next(x for x in api.get('resources/team',headers=a).json() if x['email']==address)['additional']=='Access, Hardware')
 browser=p.chromium.launch(channel='chrome',headless=True)
 page=browser.new_page()
 page.set_default_timeout(6000)
 page.goto('http://127.0.0.1:'+os.getenv('UI_PORT','5183'))
 page.evaluate("""tokens=>{window.updates=[[],[]];window.connections=tokens.map((token,i)=>{let s=new WebSocket('ws://'+location.host+'/api/v1/live');s.onopen=()=>s.send(token);s.onmessage=m=>updates[i].push(m.data);return s})}""",[h['Authorization'][7:] for h in (e,other)])
 page.wait_for_function("updates.every(x=>x.includes('ready'))")
 test('WebSocket authentication',True)
 id=api.post('tickets',data=dict(title='Printer '+uuid.uuid4().hex,description='Check tray',impact=3,urgency=3,category='Hardware'),headers={**e,'Idempotency-Key':str(uuid.uuid4())}).json()['id']
 page.wait_for_function("updates[0].includes('refresh')")
 page.wait_for_timeout(300)
 test('WebSocket recipient isolation',page.evaluate("updates[1].length===1 && updates[0].every(x=>['ready','refresh'].includes(x))"))
 path='tickets/'+id
 t=api.get(path,headers=e).json()['ticket']
 page.evaluate('updates[0]=[]')
 api.post(path,headers=a,data=dict(version=t['version'],action='note',text='internal'))
 page.wait_for_timeout(400)
 test('Private note sends no employee signal',page.evaluate("updates[0].length===0"))
 test('Signature-only PNG rejected',api.post(path+'/files',headers=e,multipart={'file':dict(name='demo.png',mimeType='image/png',buffer=bytes.fromhex('89504e470d0a1a0a'))}).status==400)
 test('Correlation header present',bool(api.get('me',headers=e).headers.get('x-request-id')))
 api.post('auth/logout',data={})
 page.wait_for_function("connections[1].readyState===3",timeout=12500)
 test('Socket closed after logout',page.evaluate('connections[1].readyState===3'))
 browser.close()
