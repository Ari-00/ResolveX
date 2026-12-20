"""Run a single bounded localhost profile against the separate, seeded database."""
import csv,json,os,psutil,subprocess,sys,time,urllib.request,shutil,socket
from pathlib import Path
n=int(sys.argv[1])
if n not in (250,500):raise ValueError('Use 250 or 500')
raw=Path('benchmarks/raw-results')
label='stress' if n==250 else 'stretch'
exe=sys.argv[2] if len(sys.argv)>2 else shutil.which('k6')
if not exe:raise RuntimeError('Install k6')
for port in (18085,18086):
 with socket.socket() as sock:sock.bind(('127.0.0.1',port))
env=dict(l.split('=',1) for l in Path('.env').read_text().splitlines() if '=' in l)
def sql(q):
 return int(subprocess.check_output(['docker','compose','exec','-T','db','psql','-U','postgres','rx_bench','-Atc',q],text=True).strip())
size=sql('select count(*) from tickets')
if sql("select count(*) from users where email like 'load%@rx.test'")<n:raise RuntimeError('Seed accounts first')
if psutil.virtual_memory().available<(1900 if n==250 else 2400)*1048576:raise RuntimeError('Insufficient memory reserve')
with (raw/(label+'-host.csv')).open('w',newline='') as f, (raw/(label+'.txt')).open('w') as log:
 writer=csv.writer(f);writer.writerow(['seconds','host_cpu','ram_percent','available_mb','api_rss_mb','generator_rss_mb','generator_cpu'])
 java_home=next(line.split('=',1)[1].strip() for line in subprocess.check_output(['java','-XshowSettings:properties','-version'],stderr=subprocess.STDOUT,text=True).splitlines() if 'java.home =' in line)
 api=subprocess.Popen([str(Path(java_home)/'bin'/('java.exe' if os.name=='nt' else 'java')),'-Xmx256m','-XX:ActiveProcessorCount=4','-jar','target/resolvex-1.0.0.jar'],cwd='backend',env={**os.environ,'BIND':'127.0.0.1','DB_URL':'jdbc:postgresql://127.0.0.1:55438/rx_bench','SERVER_PORT':'18085','MANAGEMENT_SERVER_PORT':'18086','RX_EXTRAS':'false','SPRING_PROFILES_ACTIVE':'dev'},stdout=subprocess.DEVNULL,stderr=subprocess.STDOUT)
 load=None
 try:
  for i in range(70):
   if api.poll()!=None:raise RuntimeError('API exited')
   try:
    with urllib.request.urlopen('http://127.0.0.1:18086/actuator/health',timeout=2) as r:
     if json.load(r)['status']=='UP':break
   except OSError:pass
   time.sleep(1)
  else:raise TimeoutError('API startup')
  time.sleep(2)
  if psutil.virtual_memory().available<1400*1048576:raise RuntimeError('Low available memory after startup')
  (raw/(label+'-size.txt')).write_text(str(size))
  load=subprocess.Popen([exe,'run','--quiet','--no-usage-report','--summary-export',str(raw/(label+'.json')),'tests/performance/load.js'],stdout=log,stderr=subprocess.STDOUT,env={**os.environ,'DEMO_PASSWORD':env['DEMO_PASSWORD'],'USERS':str(n),'LARGE':'1'})
  app=psutil.Process(api.pid);generator=psutil.Process(load.pid)
  pressure=0;start=time.monotonic()
  while load.poll()==None:
   cpu=psutil.cpu_percent(2);vm=psutil.virtual_memory()
   if load.poll()!=None:break
   writer.writerow([round(time.monotonic()-start,1),cpu,vm.percent,vm.available//1048576,app.memory_info().rss//1048576,generator.memory_info().rss//1048576,round(generator.cpu_percent()/psutil.cpu_count(),2)])
   f.flush()
   pressure=pressure+1 if cpu>92 or vm.available<1100*1048576 else 0
   if pressure>=5 or vm.available<750*1048576 or api.poll()!=None:raise RuntimeError('Resource guard stopped the load')
  print(label,load.wait(),size,flush=True)
  sys.exit(load.returncode)
 finally:
  for child in (load,api):
   if child and child.poll()==None:child.terminate();child.wait(timeout=15)
