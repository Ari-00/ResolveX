"""Run against the dev,benchmark profile on localhost with extras enabled."""
from pathlib import Path
from time import perf_counter,sleep
import json,statistics,http.client
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
raw=Path('benchmarks/raw-results')
conn=http.client.HTTPConnection('127.0.0.1',18083,timeout=10)
headers={'Content-Type':'application/json','X-Resolve':'1'}
def call(url,data=None):
 t=perf_counter()
 conn.request('GET' if data is None else 'POST','/api/v1/'+url,None if data is None else json.dumps(data),headers)
 r=conn.getresponse();payload=r.read()
 if r.status!=200:raise RuntimeError((url,r.status))
 elapsed=1000*(perf_counter()-t)
 return json.loads(payload),elapsed
headers['Authorization']='Bearer '+call('auth/login',dict(email='admin@rx.test',password=pw))[0]['token']
rows=[]
for repeat in range(4):
 for fresh in ([True,False] if repeat%2==0 else [False,True]):
  path='metrics?fresh='+str(fresh).lower()
  first=call(path)[0]
  times=[]
  for _ in range(18):
   result,ms=call(path)
   assert result['summary']==first['summary']
   times.append(ms)
  rows.append(dict(run=repeat,variant='direct' if fresh else 'cached',api=times))
for repeat in range(4):
 for inline in ([True,False] if repeat%2==0 else [False,True]):
  t=perf_counter()
  id,ms=call('probe/notify?inline='+str(inline).lower(),{})
  while not call('probe/completed/'+str(id))[0]:
   if perf_counter()-t>12:raise TimeoutError('Notification delivery')
   sleep(.025)
  rows.append(dict(run=repeat,variant='inline' if inline else 'queued',api=[ms],complete=1000*(perf_counter()-t)))
(raw/('comparisons5.json' if __import__('os').getenv('RX_LADDER')=='1' else 'comparisons.json')).write_text(json.dumps(rows,indent=2))
for v in ['direct','cached','inline','queued']:
 print(v,[round(statistics.median(r['api']),2) for r in rows if r['variant']==v and r['run']])
