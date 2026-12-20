"""Build and test the current source on an isolated Compose network."""
import subprocess as sp,secrets,os,sys,json
from pathlib import Path
args=['docker','compose','-p','rximage'+secrets.token_hex(6),'--env-file','.env','-f','tests/fixtures/container.yaml']
try:
 for target in ['api','web']:
  sp.run(args+['build',target],check=True,timeout=500)
 sp.run(args+['up','--no-build','-d'],check=True,timeout=100)
 url=sp.check_output(args+['port','web','8080'],text=True).strip()
 assert url.startswith('127.0.0.1:')
 sp.run([sys.executable,'tests/e2e/compose.py','compose'],env={**os.environ,'RX_IMAGE_TEST':'1','WEB_PORT':url.split(':')[1]},check=True,timeout=120)
 rows=json.loads(Path('benchmarks/raw-results/compose.json').read_text())
 assert len(rows)==10 and all(r['passed'] for r in rows)
finally:
 sp.run(args+['down','--timeout','10','--volumes','--rmi','local'],check=True,timeout=90)
