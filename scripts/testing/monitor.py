import csv,time,psutil,sys
from pathlib import Path
api=psutil.Process(int(sys.argv[1]))
def generator():
 return next((p for p in psutil.process_iter(['name','cmdline']) if p.info['name']=='k6.exe' and 'tests/performance/load.js' in (p.info['cmdline'] or [])),None)
load=generator()
if not load:raise RuntimeError('Start the local load profile first')
with (Path('benchmarks/raw-results') / ('high-resources.csv' if len(sys.argv)>2 else 'resources.csv')).open('w',newline='') as f:
 w=csv.writer(f)
 w.writerow(['epoch','host_cpu','memory_percent','api_rss_mb','generator_rss_mb','generator_cpu'])
 high=0
 while load.is_running():
  try:
   cpu=psutil.cpu_percent(interval=2)
   mem=psutil.virtual_memory()
   w.writerow([time.time(),cpu,mem.percent,api.memory_info().rss/1048576,load.memory_info().rss/1048576,load.cpu_percent()/psutil.cpu_count()])
   f.flush()
   high=high+1 if cpu>95 or mem.available<700*1048576 else 0
   if high>=10:
    print('Sustained pressure. Halting local test.')
    load.terminate()
    break
  except psutil.NoSuchProcess:break

