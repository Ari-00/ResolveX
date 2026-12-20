from pathlib import Path
from playwright.sync_api import sync_playwright
import time,json,uuid,os
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
rows=[]
start=time.monotonic()
def test(name,ok):
 global start
 rows.append(dict(name=name,passed=bool(ok),ms=round(1000*(time.monotonic()-start),1)))
 start=time.monotonic()
 Path('benchmarks/raw-results/admin.json').write_text(json.dumps(rows,indent=2))
 print(name,ok)
with sync_playwright() as p:
 base='http://127.0.0.1:18083/api/v1/'
 browser=p.chromium.launch(channel='chrome',headless=True)
 page=browser.new_page(viewport=dict(width=1440,height=920))
 page.set_default_timeout(10000)
 page.on('dialog',lambda d:d.accept())
 title='Gateway outage '+uuid.uuid4().hex[:10]
 def auth(name):
  return {'Authorization':'Bearer '+api.post('auth/login',data=dict(email=name+'@rx.test',password=pw)).json()['token']}
 api=p.request.new_context(base_url=base,extra_http_headers={'X-Resolve':'1'})
 for x in ['employee','employee2','employee3','employee4','employee5']:
  token=auth(x)
  r=api.post('tickets',headers={**token,'Idempotency-Key':str(uuid.uuid4())},data=dict(title=title,description='No remote access',category='Network',impact=1,urgency=1))
  tid=r.json()['id']
 test('Distinct employee cluster',api.get('tickets/'+tid,headers=token).json()['ticket']['incident'] is not None)
 page.goto('http://127.0.0.1:'+os.getenv('UI_PORT','5183'))
 page.get_by_label('Work email').fill('admin@rx.test')
 page.get_by_label('Password').fill(pw)
 page.get_by_role('button',name='Sign in').click()
 page.get_by_role('link',name='Incidents',exact=True).click()
 page.get_by_role('link',name=title).first.click()
 page.get_by_label('Update or root cause').fill('Verified outage')
 page.get_by_text('Apply decision').click()
 page.get_by_role('button',name='Confirm decision').click()
 page.get_by_text('CONFIRMED ·',exact=False).first.wait_for()
 test('Browser incident confirmation',True)
 page.get_by_label('Decision').select_option('RESOLVED')
 page.get_by_label('Update or root cause').fill('Recovered service')
 page.get_by_text('Apply decision').click()
 page.get_by_role('button',name='Confirm decision').click()
 page.locator('main section > p').filter(has_text='Recovered service').filter(has_text='RESOLVED').first.wait_for()
 test('Browser bulk resolution',api.get('tickets/'+tid,headers=token).json()['ticket']['status']=='RESOLVED')
 page.get_by_role('link',name='Team',exact=True).click()
 page.get_by_label('Filter entries').fill('employee4@')
 page.get_by_text('employee4@rx.test',exact=True).wait_for()
 test('Roster search in browser',True)
 article='Access guide '+uuid.uuid4().hex[:6]
 api.post('resources/articles',headers=auth('engineer'),data=dict(name=article,value='Contact the help desk.'))
 test('Draft excluded from employee search',article not in api.get('resources/articles',headers=token).text())
 page.get_by_role('link',name='Knowledge base').click()
 page.get_by_role('button',name='Publish '+article).click()
 page.get_by_role('button',name='Publish '+article).wait_for(state='hidden')
 test('Admin publishes engineer article',article in api.get('resources/articles',headers=token).text())
 browser.close()
