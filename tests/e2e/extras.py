from pathlib import Path
import os
from playwright.sync_api import sync_playwright
import time,json,uuid,subprocess
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
start=time.monotonic()
rows=[]
def test(name,ok):
 global start
 rows.append(dict(name=name,passed=bool(ok),ms=round(1000*(time.monotonic()-start),1)))
 start=time.monotonic()
 Path('benchmarks/raw-results/extras.json').write_text(json.dumps(rows,indent=2))
 print(name,ok)
def read(*args):
 prefix=['docker','compose']
 if os.environ.get('RX_TEST_PROJECT'):
  prefix+=['-p',os.environ['RX_TEST_PROJECT'],'-f','tests/fixtures/recovery.yaml']
  args=list(args)
  if args[0]=='redis':args[0]='cache'
 return subprocess.check_output([*prefix,'exec','-T',*args],text=True).strip()
def cache():return read('redis','redis-cli','GET','rx:authenticated:catalog:categories')
with sync_playwright() as p:
 api=p.request.new_context(base_url='http://127.0.0.1:18083/api/v1/',extra_http_headers={'X-Resolve':'1'})
 token=api.post('auth/login',data=dict(email='admin@rx.test',password=pw)).json()['token']
 auth={'Authorization':'Bearer '+token}
 api.get('me',headers=auth)
 test('Redis populated','Network' in cache())
 name='Device '+uuid.uuid4().hex[:6]
 api.post('resources/categories',headers=auth,data=dict(name=name))
 test('Catalog invalidation',not cache() and name in api.get('me',headers=auth).json()['categories'])
 counts=read('db','psql','-U','postgres','rx','-Atc','select count(*),count(sent),count(consumed) from outbox_events')
 test('Outbox published and consumed',len(set(counts.split('|')))==1 and counts!='0|0|0')
 test('Mailpit received mail',api.get('http://127.0.0.1:'+os.getenv('RX_INBOX_PORT','18025')+'/api/v1/messages').json()['total']>0)
