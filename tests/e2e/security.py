from playwright.sync_api import sync_playwright
from pathlib import Path
import json,time,uuid
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
base='http://127.0.0.1:18083/api/v1/'
rows=[]
start=time.monotonic()
def verify(name,result):
 global start
 rows.append(dict(name=name,passed=result,ms=round(1000*(time.monotonic()-start),1)))
 print(name,result)
 start=time.monotonic()
 Path('benchmarks/raw-results/security.json').write_text(json.dumps(rows,indent=2))
with sync_playwright() as p:
 api=p.request.new_context(base_url=base,extra_http_headers={'X-Resolve':'1'})
 credentials=dict(email='employee@rx.test',password=pw)
 login=api.post('auth/login',data=credentials)
 verify('HttpOnly SameSite refresh cookie',all(s in login.headers.get('set-cookie','') for s in ['HttpOnly','SameSite=Strict']))
 original=api.storage_state()
 fresh=api.post('auth/refresh',data={})
 verify('Refresh rotation',fresh.ok and p.request.new_context(base_url=base,storage_state=original,extra_http_headers={'X-Resolve':'1'}).post('auth/refresh',data={}).status==401)
 verify('Missing CSRF header denied',not p.request.new_context(base_url=base,storage_state=api.storage_state()).post('auth/refresh',data={}).ok)
 token=fresh.json()['token']
 headers={'Authorization':'Bearer '+token}
 verify('Input validation',api.post('tickets',headers={**headers,'Idempotency-Key':str(uuid.uuid4())},data={'title':''}).status==400)
 tid=api.get('tickets',headers=headers).json()[0]['id']
 verify('File signature rejection',api.post('tickets/'+tid+'/files',headers=headers,multipart={'file':{'name':'image.png','mimeType':'image/png','buffer':b'plain text'}}).status==400)
 verify('Team management restricted',api.post('resources/team',headers=headers,data=dict(name='nobody@rx.test',value='ADMIN')).status==403)
 verify('Employee note rejected',api.post('tickets/'+tid,headers=headers,data=dict(action='note',text='note',version=api.get('tickets/'+tid,headers=headers).json()['ticket']['version'])).status==403)
 state=api.storage_state()
 verify('Logout revokes refresh',api.post('auth/logout',data={}).ok and p.request.new_context(base_url=base,storage_state=state,extra_http_headers={'X-Resolve':'1'}).post('auth/refresh',data={}).status==401)
 verify('Logout invalidates access token',api.get('me',headers=headers).status==401)
 test=uuid.uuid4().hex+'@rx.test'
 verify('Login throttling',[api.post('auth/login',data=dict(email=test,password='invalid')).status for _ in range(9)]==[401]*8+[429])
 verify('Scheduled thresholds once each',Path('benchmarks/raw-results/sla.txt').read_text().splitlines()==['75|1','90|1','100|1'])
