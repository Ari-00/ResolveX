"""Verify saved artifacts are current, parseable and reference archived evidence."""
from pathlib import Path
import csv, io, json, zipfile, hashlib, sys
from xml.etree import ElementTree
from docx import Document
import pymupdf

project=Path.cwd()
bundle=project.parent/'ResolveX-Revision-5.zip'
def require(test,message):
 if not test:raise RuntimeError(message)
with zipfile.ZipFile(bundle) as z:
 require(z.testzip() is None,'Invalid ZIP CRC')
 paths=z.namelist()
 expected=set()
 for directory,dirs,files in __import__('os').walk(project):
  dirs[:]=[d for d in dirs if d not in {'node_modules','dist','target','.git','__pycache__'}]
  for file in files:
   if file.endswith(('.log','.tmp','.key','.pem','.p12','.jks','.pfx','.exec','.crt','.keystore','.zip')) or (file.startswith(('~$','.env')) and file!='.env.example'):continue
   expected.add((Path(directory)/file).relative_to(project.parent).as_posix())
 require(set(paths)==expected,'Missing or extra release files')
 require(len(paths)==len(set(paths)),'Duplicate archive members')
 for name in paths:
  path=Path(name)
  require(path.parts[0]=='ResolveX' and not set(path.parts).intersection({'..','.env','node_modules','target','.git','dist','__pycache__'}),'Unsafe archive entry '+name)
  require(path.suffix.lower() not in ('.jks','.p12','.pem','.key','.pfx'),'Private material in archive')
  require((project.parent/path).read_bytes()==z.read(name),'Archive is out of date for '+name)
 def artifact(ext):
  return z.read('ResolveX/docs/reports/ResolveX-Test-and-Performance-Report.'+ext)
 rows=list(csv.DictReader(io.StringIO(z.read('ResolveX/docs/reports/functional-appendix.csv').decode())))
 require(len({(row['Evidence'],row['Scenario']) for row in rows})==len(rows),'Duplicate check')
 require(len({r['ID'] for r in rows})==len(rows),'Duplicate functional ID')
 for row in rows:
  data=z.read('ResolveX/benchmarks/raw-results/'+row['Evidence'])
  if row['Evidence'].endswith('.xml'):
   node=next(x for x in ElementTree.fromstring(data).findall('testcase') if x.get('name')==row['Scenario'])
   state='SKIPPED' if node.find('skipped') is not None else 'FAILED' if any(x.tag in ['failure','error'] for x in node) else 'PASSED'
  elif row['Evidence']=='ui.json':
   state=next(x['status'].upper() for suite in json.loads(data)['testResults'] for x in suite['assertionResults'] if x['title']==row['Scenario'])
  else:
   state='PASSED' if next(x['passed'] for x in json.loads(data) if x['name']==row['Scenario']) else 'FAILED'
  require(state==row['Actual status'],'Mismatch '+row['ID'])
 counts=[sum(row['Actual status']==s for row in rows) for s in ['PASSED','FAILED','SKIPPED']]
 summary=[str(counts[0]+counts[1]),*map(str,counts)]
 require('| '+' | '.join(summary)+' |' in artifact('md').decode(),'Stale Markdown')
 doc=Document(io.BytesIO(artifact('docx')))
 require(any([c.text for c in r.cells]==summary for table in doc.tables for r in table.rows),'Stale DOCX')
 pdf=pymupdf.open(stream=artifact('pdf'),filetype='pdf')
 require(' '.join(summary) in ' '.join(pdf[1].get_text().split()),'Stale PDF totals')
 require(all(len(p.get_text())>200 for p in pdf),'Possible blank page')
 toc=next(t for t in doc.tables if t.cell(0,0).text=='Page')
 require([int(r.cells[0].text) for r in toc.rows[1:]]==list(range(2,len(pdf)+1)),'PDF and contents differ')
 workloads=list(csv.DictReader(io.StringIO(z.read('ResolveX/docs/reports/workload-appendix.csv').decode())))
 require(len(workloads)==sum('/mixed5-' in f and f.endswith('.json') and not f.endswith('-drain.json') for f in paths),'Workload count')
 for row in workloads:
  prefix='ResolveX/benchmarks/raw-results/mixed5-'+row['target']
  m=json.loads(z.read(prefix+'.json'))['metrics']
  require(int(row['requests'])==m['http_reqs']['count'] and int(row['complete'])==m.get('completed',{}).get('count',0),'Workload totals')
  require(float(row['http_p95_ms'])==m['http_req_duration']['p(95)'],'Stale p95')
  trace=list(csv.DictReader(io.StringIO(z.read(prefix+'.csv').decode())))
  if trace:require(float(row['peak_outstanding'])==max(float(r['outstanding']) for r in trace),'Backlog peak')
  gate=m['vus']['max']>=int(row['target']) and m['http_req_duration']['p(95)']<{5:150,25:250,50:400,100:600}[int(row['target'])] and m['http_req_failed']['value']<.01 and m['workflow_errors']['value']<.01
  require(row['status']==('PASSED' if gate else 'FAILED'),'Incorrect load assessment')
 for f in paths:
  if '/mixed5-' in f and f.endswith('.json') and not f.endswith('-drain.json'):
   require(str(json.loads(z.read(f))['metrics']['http_reqs']['count']) in artifact('md').decode(),'Missing mixed results')
 for section in ['Executive summary','Incident detection','Conclusion','Revision 5']:
  require(any(section.lower() in p.get_text().lower() for p in pdf),'Missing report section '+section)
 for label,n in [('stress',250),('stretch',500)]:
  base='ResolveX/benchmarks/raw-results/'+label
  if not all(base+ext in paths for ext in ['.json','-host.csv','-size.txt']):continue
  samples=list(csv.DictReader(io.StringIO(z.read(base+'-host.csv').decode())))
  if not samples or float(samples[-1]['seconds'])<290:continue
  stats=json.loads(z.read('ResolveX/benchmarks/raw-results/'+label+'.json'))['metrics']
  require(stats['vus']['max']<=n,'Unexpected concurrency')
  require(str(stats['http_reqs']['count']) in artifact('md').decode(),'Missing performance evidence')
 print(json.dumps({'files':len(paths),'pages':len(pdf),'checks':len(rows),'passed':counts[0],'failed':counts[1],'skipped':counts[2],'sha256':hashlib.sha256(bundle.read_bytes()).hexdigest()},indent=2))
