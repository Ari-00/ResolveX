"""Run a bounded, loopback-only k6 profile. Invoke from the project root."""
from pathlib import Path
import csv, time, subprocess, os, psutil,sys,json
mode,exe,api_pid=sys.argv[1:]
assert mode in ('arrival','mixed')
api=psutil.Process(int(api_pid))
raw=Path('benchmarks/raw-results')
if psutil.virtual_memory().available<1100*1048576:raise SystemExit('Insufficient headroom')
password=dict(l.split('=',1) for l in Path('.env').read_text().splitlines() if '=' in l)['DEMO_PASSWORD']
with (raw/(mode+'.txt')).open('w') as log,(raw/(mode+'-host.csv')).open('w',newline='') as fp:
 w=csv.writer(fp)
 w.writerow(['time','host_cpu','ram_percent','api_rss_mb','generator_rss_mb','generator_cpu'])
 process=subprocess.Popen([exe,'run','--quiet','--no-usage-report','--summary-export',str(raw/(mode+'.json')),'tests/performance/workflows.js'],env={**os.environ,'MODE':mode,'DEMO_PASSWORD':password},stdout=log,stderr=subprocess.STDOUT)
 gen=psutil.Process(process.pid)
 pressure=0
 while process.poll() is None:
  cpu=psutil.cpu_percent(interval=2);mem=psutil.virtual_memory()
  try:
   w.writerow([time.time(),cpu,mem.percent,api.memory_info().rss/1048576,gen.memory_info().rss/1048576,gen.cpu_percent()/psutil.cpu_count()])
   fp.flush()
  except psutil.NoSuchProcess:break
  pressure=pressure+1 if cpu>93 or mem.available<850*1048576 else 0
  if pressure>=5:
   process.terminate();raise SystemExit('Resource cutoff reached')
 raise SystemExit(process.wait())
