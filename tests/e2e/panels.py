"""Run only from the project root. Build a fresh loopback-only dashboard fixture."""
import json,os,psutil,secrets,subprocess as sp,sys,tempfile,time,yaml,shutil
from pathlib import Path
if psutil.virtual_memory().available<2750*1048576 or shutil.disk_usage('.').free<8*1024**3 or psutil.cpu_percent(1)>85:
 raise SystemExit('Insufficient headroom for monitoring')
services=yaml.safe_load(Path('compose.yaml').read_text())['services']
for name,config in services.items():
 config.pop('profiles',None)
 config.pop('ports',None)
 if name in ['grafana','web']:config['ports']=['127.0.0.1::'+('3000' if name=='grafana' else '8080')]
services['db'].pop('volumes')
services['db']['mem_limit']='256m'
services['mail']['mem_limit']='96m'
services['rabbit']['environment']['RABBITMQ_SERVER_ADDITIONAL_ERL_ARGS']='+S 2:2'
services['api']['environment'].update(JAVA_TOOL_OPTIONS='-Xmx256m -XX:ActiveProcessorCount=3',RX_EXTRAS='true')
env={**os.environ,'GRAFANA_PASSWORD':secrets.token_hex(20)}
with tempfile.TemporaryDirectory() as folder:
 file=Path(folder)/'panels.yaml'
 file.write_text(yaml.safe_dump(dict(services=services)))
 args=['docker','compose','--project-directory',str(Path.cwd()),'--env-file','.env','-p','rxpanels'+secrets.token_hex(6),'-f',str(file)]
 def run(*cmd):
  return sp.check_output(args+list(cmd),env=env,text=True,timeout=200).strip()
 def port(service,n):
  addr=run('port',service,str(n))
  assert addr.startswith('127.0.0.1:')
  return addr.split(':')[1]
 try:
  for service in ['api','web']:run('build',service)
  run('up','--no-build','-d')
  env.update(WEB_PORT=port('web',8080),RX_GRAFANA_PORT=port('grafana',3000))
  for i in range(45):
   if psutil.virtual_memory().available<1100*1048576:raise RuntimeError('Memory guard')
   time.sleep(1)
  sp.run([sys.executable,'tests/e2e/compose.py','observability'],env=env,check=True,timeout=130)
  results=json.loads(Path('benchmarks/raw-results/observability.json').read_text())
  assert len(results)==5 and all(x['passed'] for x in results)
 finally:run('down','--timeout','8','--volumes','--rmi','local')
