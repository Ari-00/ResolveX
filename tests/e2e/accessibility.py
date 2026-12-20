from pathlib import Path
from playwright.sync_api import sync_playwright
import os,time,json
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
rows=[];details={}
out=Path('benchmarks/raw-results')
with sync_playwright() as p:
 for channel in ['chrome','msedge']:
  browser=p.chromium.launch(channel=channel,headless=True)
  page=browser.new_page(viewport=dict(width=1280,height=900))
  page.set_default_timeout(10000)
  page.goto('http://127.0.0.1:'+os.getenv('UI_PORT','5183'))
  page.get_by_label('Work email').wait_for()
  page.add_script_tag(path='frontend/node_modules/axe-core/axe.min.js')
  def audit(name):
   t=time.monotonic()
   result=page.evaluate("""async()=>{let r=await axe.run(document,{runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21aa']}});return r.violations.map(v=>[v.id,v.impact,v.nodes.slice(0,4).map(n=>[n.target,n.failureSummary])])}""")
   details[channel+' '+name]=result
   rows.append(dict(name=channel+' WCAG scan '+name,passed=not result,ms=round(1000*(time.monotonic()-t),1)))
   print(channel,name,[x[0] for x in result],flush=True)
   (out/'axe.json').write_text(json.dumps(details,indent=2))
   (out/'a11y.json').write_text(json.dumps(rows,indent=2))
  audit('sign in')
  page.get_by_label('Work email').fill('admin@rx.test')
  page.get_by_label('Password').fill(pw)
  page.get_by_role('button',name='Sign in').click()
  page.get_by_text('Ticket volume').wait_for()
  page.wait_for_timeout(1200)
  audit('overview')
  page.get_by_role('link',name='Team',exact=True).click()
  page.get_by_text('Save routing weights').wait_for()
  audit('team')
  if channel=='chrome':page.screenshot(path='docs/screenshots/routing.png',full_page=True)
  page.get_by_role('link',name='Settings',exact=True).click()
  page.get_by_text('Save preferences').wait_for()
  audit('preferences')
  browser.close()
