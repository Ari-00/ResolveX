from pathlib import Path
import json,os,time,uuid
from playwright.sync_api import sync_playwright
pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines())['DEMO_PASSWORD']
base='http://127.0.0.1:'+os.getenv('UI_PORT','5183')
out=Path('benchmarks/raw-results/browser.json')
rows=[]
start=time.monotonic()
def result(name,ok):
 global start
 rows.append(dict(name=name,passed=ok,ms=round(1000*(time.monotonic()-start),1)))
 print(name,ok,flush=True)
 start=time.monotonic()
 out.write_text(json.dumps(rows,indent=2))
with sync_playwright() as p:
 browser=p.chromium.launch(channel='chrome',headless=True)
 def account(name):
  page=browser.new_page(viewport=dict(width=1440,height=920))
  page.set_default_timeout(9000)
  page.on('dialog',lambda d:d.accept('Fixed after cable replacement') if d.type=='prompt' else d.accept())
  page.goto(base)
  page.get_by_label('Work email').fill(name+'@rx.test')
  page.get_by_label('Password').fill(pw)
  page.get_by_role('button',name='Sign in').click()
  page.get_by_text('Ticket volume').wait_for()
  return page
 page=account("employee")
 page.get_by_text('New ticket',exact=True).click()
 title='Display flickering '+uuid.uuid4().hex[:5]
 page.get_by_label('Subject').fill(title)
 page.get_by_label('Description').fill('External monitor loses signal after wake.')
 page.get_by_label('Category').select_option('Hardware')
 page.get_by_text('Submit ticket').click()
 page.get_by_text(title,exact=True).wait_for()
 result('Employee creates ticket in Chrome',True)
 page.get_by_label('File',exact=True).set_input_files('docs/screenshots/mobile.png')
 page.get_by_text('Attach',exact=True).click()
 with page.expect_download() as info:page.get_by_text('Download png').click()
 result('Private attachment round trip',info.value.path().read_bytes()==Path('docs/screenshots/mobile.png').read_bytes())
 page.screenshot(path='docs/screenshots/ticket.png',full_page=True)
 who=page.locator('p').filter(has_text='engineer').last.inner_text().splitlines()[-1].split('@')[0]
 engineer=account(who)
 engineer.get_by_text('Assigned tickets',exact=True).click()
 engineer.get_by_text(title).click()
 engineer.get_by_role('button',name='IN_PROGRESS').click()
 engineer.keyboard.press('Escape')
 result('Escape restores workflow focus',engineer.get_by_role('button',name='IN_PROGRESS').evaluate('e=>document.activeElement===e'))
 engineer.keyboard.press('Enter')
 engineer.get_by_role('button',name='Confirm status').click()
 engineer.get_by_role('button',name='RESOLVED').click()
 engineer.get_by_label('Resolution notes').fill('Fixed after cable replacement')
 engineer.get_by_role('button',name='Confirm status').click()
 engineer.get_by_text('CLOSED',exact=True).first.wait_for(state='hidden')
 engineer.get_by_text('Fixed after cable replacement',exact=False).first.wait_for()
 result('Engineer accepts and resolves in Chrome',True)
 page.reload()
 page.get_by_role('button',name='REOPENED').click()
 page.get_by_role('button',name='Confirm status').click()
 page.get_by_text('REOPENED',exact=True).first.wait_for()
 result('Reopen after session refresh',True)
 admin=account('admin')
 for name,w in [('desktop',1440),('mobile',390),('small',360),('tablet',768),('laptop',1366),('wide',1920)]:
  admin.set_viewport_size(dict(width=w,height=920))
  admin.wait_for_timeout(1000)
  admin.screenshot(path='docs/screenshots/'+name+'.png',full_page=True)
  result(name+' layout after mobile table fix',admin.evaluate("document.documentElement.scrollWidth<=innerWidth"))
 browser.close()
