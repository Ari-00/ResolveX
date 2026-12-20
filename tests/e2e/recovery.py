import os,json,time,uuid,secrets,re
from pathlib import Path
from playwright.sync_api import sync_playwright
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
rows=[]
start=time.monotonic()
def test(name,ok):
 global start
 rows.append(dict(name=name,passed=bool(ok),ms=round(1000*(time.monotonic()-start),1)))
 start=time.monotonic()
 Path('benchmarks/raw-results/recovery.json').write_text(json.dumps(rows,indent=2))
 print(name,ok)
with sync_playwright() as p:
 api=p.request.new_context(base_url='http://127.0.0.1:18083/api/v1/',extra_http_headers={'X-Resolve':'1'})
 token=api.post('auth/login',data=dict(email='admin@rx.test',password=pw)).json()['token']
 email='check'+uuid.uuid4().hex[:10]+'@rx.test'
 profile=dict(name=email,value='EMPLOYEE',department='IT',skill='Software',available='no')
 h={'Authorization':'Bearer '+token}
 test('Admin provisions employee',api.post('resources/team',headers=h,data=profile).ok)
 test('Recovery request accepted',api.post('auth/forgot',data=dict(email=email)).ok)
 inbox='http://127.0.0.1:'+os.getenv('RX_INBOX_PORT','18025')+'/api/v1/'
 letters=api.get(inbox+'messages').json()['messages']
 mail=next(m for m in letters if m['To'][0]['Address']==email)
 code=api.get(inbox+'message/'+mail['ID']).json()['Text'].strip()
 password=secrets.token_hex(20)
 payload=dict(code=code,password=password)
 test('Reset code accepted once',api.post('auth/reset',data=payload).ok and api.post('auth/reset',data=payload).status==401)
 session=api.post('auth/login',data=dict(email=email,password=password))
 test('New password accepted',session.ok)
 stale={'Authorization':'Bearer '+session.json()['token']}
 api.post('resources/team',headers=h,data={**profile,'value':'ENGINEER'})
 test('Account epoch invalidates old JWT',api.get('me',headers=stale).status==401)
 api.post('resources/team',headers=h,data=profile)
 test('Prometheus off public port',api.get('http://127.0.0.1:18083/actuator/prometheus').status in [401,403,404])
 test('Management port exposes metrics','jvm_memory_used_bytes' in api.get('http://127.0.0.1:18084/actuator/prometheus').text())
