"""Bounded local mixed-write probes. Imported only from isolated.py."""
from pathlib import Path
import os,time,subprocess as sp,psutil,shutil,json,csv,urllib.request,re
def run(env,api,sql,docker):
 raw=Path('benchmarks/raw-results')
 exe=os.getenv('RX_K6') or shutil.which('k6')
 if not exe:raise RuntimeError('k6 required')
 sql(Path('scripts/seed/demo.sql').read_text(),'rx','-v','employees=1000','-v','engineers=60','-v','tickets=10000')
 sql(Path('scripts/seed/representative.sql').read_text())
 fixture=json.loads(sql("""select json_build_object('tickets',count(*),'departments',count(distinct department),'states',count(distinct status),'incidents',count(distinct incident),'linked',count(incident),'breaches',count(*) filter(where resolved>deadline),'comments',(select count(*) from history),'feedback',(select count(*) from feedback),'files',(select count(*) from attachments),'wrong_department',(select count(*) from tickets t join users u on t.engineer=u.email where u.department<>t.department)) from tickets"""))
 (raw/'seed5.json').write_text(json.dumps(fixture))
 assert fixture['tickets']==10000 and fixture['wrong_department']==0 and fixture['states']==7 and fixture['departments']==3 and fixture['linked']>=5
 print(fixture,flush=True)
 pw=dict(l.split('=',1) for l in Path('.env').read_text().splitlines() if '=' in l)['DEMO_PASSWORD']
 def read(path,headers={},body=None):
  return json.load(urllib.request.urlopen(urllib.request.Request('http://127.0.0.1:18083/api/v1/'+path,body,headers),timeout=8))
 admin=read('auth/login',{'Content-Type':'application/json','X-Resolve':'1'},json.dumps(dict(email='admin@rx.test',password=pw)).encode())
 h={'Authorization':'Bearer '+admin['token']}
 def sample():
  read('me',h)
  body=urllib.request.urlopen('http://127.0.0.1:18084/actuator/prometheus',timeout=5).read().decode()
  def metric(key):
   found=re.search('^'+key+r'(?:\{[^}]*\})? ([0-9.eE+-]+)',body,re.M)
   return float(found[1]) if found else None
  backlog=sql("select count(*) filter(where consumed is null),count(*) filter(where attempts>0) from outbox_events").split('|')
  return backlog+[metric(k) for k in ['hikaricp_connections_active','hikaricp_connections_max','rx_catalog_hit_total','rx_catalog_miss_total','rx_delivery_failed','rx_delivery_delay_seconds_sum','rx_delivery_delay_seconds_count','rx_publish_failures_total']]
 sp.run([__import__('sys').executable,'benchmarks/scripts/compare.py'],env=env,timeout=90,check=True)
 sample()
 body=urllib.request.urlopen('http://127.0.0.1:18084/actuator/prometheus',timeout=5).read().decode()
 dashboard=json.loads(Path('infrastructure/grafana/dashboards/operations.json').read_text())
 series={key:bool(re.search('^'+key+r'(?:\{| )',body,re.M)) for panel in dashboard['panels'] for target in panel['targets'] for key in re.findall(r'(?:http_server|jvm_|process_|hikaricp_|rx_|rabbitmq_)\w+',target['expr'])}
 (raw/'panel-series.json').write_text(json.dumps(series))
 for n in (5,25,50,100):
  label='mixed5-'+str(n)
  if psutil.virtual_memory().available<1700*1048576 or psutil.cpu_percent(1)>85 or shutil.disk_usage('.').free<8*1024**3:raise RuntimeError('Headroom check failed')
  print('Starting',n,flush=True)
  start_id=int(sql('select coalesce(max(id),0) from outbox_events'))
  start=time.monotonic()
  opts={**env,'DEMO_PASSWORD':pw,'USERS':str(n)}
  with (raw/(label+'.txt')).open('w') as out,(raw/(label+'.csv')).open('w',newline='') as log:
   writer=csv.writer(log);writer.writerow('time cpu ram free_mb api_mb k6_mb k6_cpu outstanding retried pool_active pool_max catalog_hit catalog_miss exhausted delay_s delay_n publish_errors'.split())
   child=sp.Popen([exe,'run','--quiet','--no-usage-report','--summary-export',str(raw/(label+'.json')),'tests/performance/mixed4.js'],env=opts,stdout=out,stderr=sp.STDOUT)
   app=psutil.Process(api.pid);gen=psutil.Process(child.pid);pressure=0
   try:
    while child.poll()==None:
     cpu=psutil.cpu_percent(2);ram=psutil.virtual_memory()
     if child.poll()!=None:break
     writer.writerow([time.time(),cpu,ram.percent,ram.available//1048576,app.memory_info().rss//1048576,gen.memory_info().rss//1048576,gen.cpu_percent()/psutil.cpu_count(),*sample()])
     log.flush()
     pressure=pressure+1 if cpu>92 or ram.available<1200*1048576 else 0
     if pressure>=5 or ram.available<800*1048576:raise RuntimeError('Sustained resource pressure')
   finally:
    if child.poll()==None:child.terminate();child.wait(10)
  result=json.loads((raw/(label+'.json')).read_text())['metrics']
  load_end=time.monotonic()
  pending=None
  while time.monotonic()-load_end<60:
   pending=int(sql("select count(*) from outbox_events where consumed is null"))
   if not pending or psutil.virtual_memory().available<1200*1048576:break
   time.sleep(1)
  delay=time.monotonic()-load_end
  summary=json.loads(sql(f"""select json_build_object('created',count(*),'published',count(sent),'consumed',count(consumed),'failed',count(failed_at),'attempts',sum(delivery_attempts),'p95_ms',percentile_cont(.95) within group(order by extract(epoch from consumed-created)*1000),'mean_ms',avg(extract(epoch from consumed-created)*1000)) from outbox_events join notifications using(id) where id>{start_id}"""))
  summary.update(drain_seconds=round(delay,2),outstanding=pending,seconds=round(load_end-start,2))
  (raw/(label+'-drain.json')).write_text(json.dumps(summary))
  print('Drain',summary,flush=True)
  print(n,result['http_reqs'],result['workflow_errors'],flush=True)
  if pending or child.returncode or result['workflow_errors']['value']>=.01 or result['http_req_failed']['value']>=.01 or result['http_req_duration']['p(95)']>={5:150,25:250,50:400,100:600}[n]:break
  time.sleep(6)
