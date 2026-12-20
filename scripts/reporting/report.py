from pathlib import Path
import csv,datetime,json,re,statistics,xml.etree.ElementTree as ET
from docx import Document
from docx.shared import Inches,Pt,RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from PIL import Image,ImageDraw,ImageFont
raw=Path('benchmarks/raw-results')
out=Path('docs/reports/ResolveX-Test-and-Performance-Report')
charts=Path('benchmarks/charts')
charts.mkdir(exist_ok=True)
def load(name):return json.loads((raw/(name+'.json')).read_text())
def writecsv(file,rows):
 with file.open('w',newline='',encoding='utf8') as f:csv.writer(f).writerows(rows)
case=[]
monitoring=(raw/'grafana4.json').exists() and len(load('observability'))==5
monitor_groups=['observability'] if monitoring else []
def add(module,name,ms,status,evidence):
 case.append([f'RX{len(case)+1:03}',module,name,'Assertion holds',status,round(ms,2),evidence])
xml=ET.parse(raw/'TEST-rx.RulesTest.xml').getroot()
duration=0
for file in sorted(raw.glob('TEST-rx.*.xml')):
 suite=ET.parse(file).getroot()
 duration+=float(suite.get('time'))
 for x in suite.findall('testcase'):
  add('Database' if 'DatabaseTest' in file.name else 'Java',x.get('name'),float(x.get('time'))*1000,'FAILED' if x.find('failure')!=None or x.find('error')!=None else 'SKIPPED' if x.find('skipped')!=None else 'PASSED',file.name)
for suite in load('ui')['testResults']:
 for x in suite['assertionResults']:add('React',x['title'],x['duration'] or 0,x['status'].upper(),'ui.json')
for file in ['live','browser','security','extras','admin','recovery','revision','a11y','compose','r4','production',*monitor_groups]:
 for x in load(file):add(file,x['name'],x['ms'],'PASSED' if x['passed'] else 'FAILED',file+'.json')
writecsv(out.parent/'functional-appendix.csv',[['ID','Module','Scenario','Expected','Actual status','Elapsed ms','Evidence']]+case)
passed=sum(r[4]=='PASSED' for r in case)
failed=sum(r[4]=='FAILED' for r in case)
skip=len(case)-passed-failed
cov=list(csv.DictReader((raw/'jacoco.csv').open()))
def pct(k,mod=''):
 rows=[r for r in cov if not mod or r['CLASS'].split('.')[0] in buckets[mod]]
 a,b=[sum(int(r[k+'_'+v]) for r in rows) for v in ['COVERED','MISSED']]
 return 100*a/(a+b) if a+b else 0
def total(k):
 c=ET.parse(raw/'jacoco.xml').getroot().find(f"counter[@type='{k}']")
 return 100*int(c.get('covered'))/(int(c.get('covered'))+int(c.get('missed')))
lines,branches=total('LINE'),total('BRANCH')
buckets={'API':['Desk','ApiErrors','RequestId'],'Security':['Auth','Access','Guardrails','FilesPolicy','UploadScanner'],'Routing':['RoutingConfig','RoutingService','Rules','Weights'],'Background':['Automation','Delivery','BenchmarkProbe'],'Live events':['LiveUpdates','RefreshViews'],'Analytics':['Catalog','Analytics'],'Bootstrap':['App']}
owners={r['CLASS'].split('.')[0] for r in cov}
buckets={k:list(owners.intersection(v)) for k,v in buckets.items()}
buckets['New modules']=sorted(owners-set(sum(buckets.values(),[])))
mods=list(buckets)
assert set(sum(buckets.values(),[]))==set(r['CLASS'].split('.')[0] for r in cov)
perf=[]
large={}
for name in ['stress','stretch']:
 if (raw/(name+'.json')).exists() and (raw/(name+'-host.csv')).exists() and (raw/(name+'-size.txt')).exists():
  hist=list(csv.DictReader((raw/(name+'-host.csv')).open()))
  if not hist or float(hist[-1]['seconds'])<290:continue
  large[name]=hist

for n,count in [('smoke','1007–1008'),('baseline','1008'),('normal','1015'),('high',(raw/'high-size.txt').read_text().strip() if (raw/'high-size.txt').exists() else 'N/M')]+[(name,(raw/(name+'-size.txt')).read_text().strip()) for name in large]:
 if not (raw/(n+'.json')).exists():continue
 m=load(n)['metrics']
 d=m['http_req_duration']
 perf.append([int(m['vus']['max']),count,m['http_reqs']['count'],round(m['http_reqs']['rate'],2),*[round(d[k],2) for k in ['avg','med','p(90)','p(95)','p(99)','max']],round(m['http_req_failed']['value']*100,3)])
samples=list(csv.DictReader((raw/'resources.csv').open())) if (raw/'resources.csv').exists() else []
high=list(csv.DictReader((raw/'high-resources.csv').open())) if (raw/'high-resources.csv').exists() else []
def avg(k,n=50):
 if n>=250:
  return round(statistics.mean(float(r['ram_percent' if k=='memory_percent' else k]) for r in large['stress' if n==250 else 'stretch']),2)
 return round(statistics.mean(float(r[k]) for r in (high if n==100 else samples)),2)
times=[float(x) for x in re.findall(r'Execution Time: ([\d.]+)',(raw/'index.txt').read_text())]
before,after=map(statistics.median,[times[1:4],times[5:8]])
gain=100*(before-after)/before
query=[float(x) for x in re.findall(r'Execution Time: ([\d.]+)',(raw/'query.txt').read_text())]
q1,q2=map(statistics.median,[query[1:4],query[5:8]])
print('query',q1,q2,100*(1-q2/q1))
evidence=' '.join(xml.itertext())
tp,fp,fn,tn,ns=map(int,re.search(r'EVAL (\d+) (\d+) (\d+) (\d+) (\d+)',evidence).groups())
precision=tp/(tp+fp)
recall=tp/(tp+fn)
f1=2*tp/(2*tp+fp+fn)
sim=re.findall(r'SIM (true|false) (\d+) (\[.*?\])',evidence)
print(len(case),passed,failed,skip,lines,branches,perf,gain,sim)
doc=Document()
sec=doc.sections[0]
sec.page_width=Inches(8.5);sec.page_height=Inches(11)
sec.left_margin=sec.right_margin=Inches(.8)
sec.top_margin=sec.bottom_margin=Inches(.86)
ink='17223A';blue='4940D4'
for name,size,color in [('Normal',10,ink),('Title',32,ink),('Heading 1',19,ink),('Heading 2',13,blue)]:
 st=doc.styles[name];st.font.name='Calibri';st.font.size=Pt(size);st.font.color.rgb=RGBColor.from_string(color)
 st.paragraph_format.space_after=Pt(7);st.paragraph_format.space_before=Pt(9 if name!='Normal' else 0)
 st.paragraph_format.line_spacing=1.1
sec.header.paragraphs[0].add_run('RESOLVEX      /      ENGINEERING VERIFICATION                                         LOCAL   •   1.0.0').bold=True
footer=sec.footer.paragraphs[0];footer.add_run('Synthetic test environment     /     20 December 2026                                             RX    •    ')
field=OxmlElement('w:fldSimple');field.set(qn('w:instr'),'PAGE');footer._p.append(field)
md=[]
def page():doc.add_page_break()
def h(title,level=1):
 doc.add_heading(title,level);md.append('#'*max(1,level)+' '+title+'\n')
def p(s):
 doc.add_paragraph(s);md.append(s+'\n')
def table(headers,rows):
 t=doc.add_table(rows=0,cols=len(headers));t.autofit=False
 if headers[0]=='Scenario':
  for col,width in zip(t.columns,[4.60,1.25,1.05]):col.width=Inches(width)
 for i,row in enumerate([headers]+rows):
  for cell,text in zip(t.add_row().cells,row):
   shade=OxmlElement('w:shd');shade.set(qn('w:fill'),ink if not i else 'EDF0FA' if i%2 else 'F7F9FD');cell._tc.get_or_add_tcPr().append(shade)
   para=cell.paragraphs[0];para.paragraph_format.space_before=Pt(2);para.paragraph_format.space_after=Pt(2)
   if headers[0] in ('Scenario','Module','Page','Target','Check'):para.paragraph_format.space_before=Pt(1);para.paragraph_format.space_after=Pt(1);para.paragraph_format.line_spacing=Pt(10)
   r=para.add_run(str(text));r.bold=not i;r.font.size=Pt(8 if len(headers)>6 else 9);r.font.color.rgb=RGBColor.from_string('FFFFFF' if not i else ink)
  md.append('| '+' | '.join(map(str,row))+' |')
  if not i:md.append('|'+'---|'*len(headers))
 md.append('')
def picture(file,width):
 doc.add_picture(str(file),width=Inches(width));md.append('!['+file.stem+']('+Path(__import__('os').path.relpath(file,out.parent)).as_posix()+')\n')
def chart(name,sets):
 im=Image.new('RGB',(1260,315*len(sets)), 'white');dr=ImageDraw.Draw(im)
 font=ImageFont.truetype('arial.ttf',23)
 for idx,(label,data) in enumerate(sets):
  y=idx*315;dr.text((0,y),label,font=font,fill='#17223a')
  cap=max(.001,max((v for k,v in data),default=0))
  for i,(k,v) in enumerate(data):
   top=y+45+i*35
   dr.text((0,top),str(k),font=font,fill='#455170')
   dr.rectangle((230,top,1090,top+22),fill='#ebeff8')
   if v:dr.rectangle((230,top,230+860*v/cap,top+22),fill='#5047d4')
   dr.text((1110,top),str(round(v,2)),font=font,fill='#17223a')
 f=charts/(name+'.png');im.save(f);picture(f,6.7)
h('ResolveX',0);h('Test and performance report')
p('Enterprise IT incident management and automation platform')
p('Release 1.0.0    /    Local verification    /    20 December 2026')
h('1    Project overview',2)
p('Employees open support requests, engineers work a scoped queue and administrators coordinate incidents. A React client uses a Spring Boot application backed by PostgreSQL. Optional Redis and RabbitMQ services cache catalog data and deliver notifications.')
p('Revision 5. Built from the local R4 snapshot. The evidence covers a local development build and synthetic records. No production traffic or adoption is represented.')
h('Contents',2)
table(['Page','Sections'],[['2','Summary and environment'],['3','Functional and unit tests'],['4','Integration, UI and end-to-end tests'],['5','Security controls'],['6','Load and optimization'],['7','Incident and assignment evaluation'],['8','Performance charts'],['9','Resource sampling'],['10','Defects, limitations and appendix'],['11','Revision 2 load and automation experiments'],['12','Docker and monitoring verification'],['13','TLS and broker recovery'],['14','Historical read profiles'],['15','Mixed workflows'],['16','Recovery and incident review'],['17','R4 and R5 comparison']])
page();h('2    Executive summary')
p('The functional count excludes load tests. At 50 users, HTTP p95 missed the 400 ms gate. The runner skipped 100 users. All three runs drained their queues. See pages 15 to 17.' if (raw/'mixed5-50.json').exists() and load('mixed5-50')['metrics']['http_req_duration']['p(95)']>=400 and not (raw/'mixed5-100.json').exists() else 'Functional and load outcomes are assessed separately.')
table(['Executed','Passed','Failed','Skipped'],[[passed+failed,passed,failed,skip]])
h('Coverage and load',2)
p(f'JaCoCo measured {lines:.2f}% line and {branches:.2f}% branch coverage across unit tests and the instrumented application. The line target was 80%. Historical read profiles are summarized on page 6.')
p('Pages 6, 8, 11 and 14 retain earlier benchmarks. Page 15 covers current mixed writes. Earlier failed attempts and load profiles are excluded from the functional count.')
h('3    Test environment')
table(['Component','Observed configuration'],[['Host','Intel Core i5-1340P, 16 GB installed, 16,409,232 KiB visible'],['System','Windows 11 Home Single Language, Docker Desktop client 29.9.3'],['Runtime','JDK 23.0.2 targeting Java 21, Node 24.8.0, Python 3.12'],['Database','PostgreSQL 16.15, 256 MiB fixture, mixed test pool of eight'],['Optional services','Redis 7.4 and RabbitMQ 4.1 image tags, 160 MB and 512 MB'],['Application','384 MB main, 320 MB baseline and 256 MB revision benchmark heaps, Spring Boot 3.5.12, JaCoCo 0.8.13'],['Generator','k6 1.0.0 on the same laptop, shared CPU and memory'],['Dataset','1,000 functional and 10,000 mixed fixtures. Historical database up to 100,000 tickets']])
p('Chrome was launched headlessly through Playwright. The index microbenchmark used a separate temporary relation. Version labels for the optional services describe image tags.')
page();h('4    Functional results')
groups=['Database','Java','React','live','browser','security','extras','admin','recovery','revision','a11y','compose','r4','production',*monitor_groups]
table(['Module','Checks','Passed','Failed','Skipped'],[[g,len(rr:= [r for r in case if r[1]==g]),*[sum(r[4]==v for r in rr) for v in ['PASSED','FAILED','SKIPPED']]] for g in groups])
p('See functional-appendix.csv beside this document for each ID, scenario, expectation, status, elapsed milliseconds and evidence file. Live timings include intervening setup. The SLA assertion reads a saved SQL result and does not time the scheduler.')
h('5    Unit test report')
p(f"JUnit and container suite time {duration:.2f} s. React test durations sum to {sum(r[5] for r in case if r[1]=='React'):.1f} ms. Coverage below combines the server run with JUnit. Nested classes are grouped with their owners.")
table(['Module','Line coverage','Branch coverage'],[[m,f'{pct("LINE",m):.2f}%',f'{pct("BRANCH",m):.2f}%'] for m in mods])
p('Coverage includes the new local HTTPS and recovery fixture. The separately gated timing probe did not run under this coverage agent.')
page();h('6    Integration')
p('Flyway ran on a real PostgreSQL container. A two-request race used one ticket version. Tests checked the success and conflict codes, deduplicated creation, catalog invalidation, outbox publication, consumption and Mailpit receipt. Testcontainers verified a fresh migration, outbox and SLA boundaries. Page 13 covers an isolated broker outage.')
h('7    Frontend')
p('Vitest and Testing Library exercise role navigation, empty results and links. Playwright checked viewport overflow at 1440 and 390 pixels. Axe scanned sign-in, overview, team and settings in Chrome and Edge. Formal accessibility audits and Firefox or Safari checks were NOT RUN.')
h('8    End-to-end workflows')
p('Chrome covered sign-in, employee creation, file round trip, resolution, reopening and CSV export. Reassignment used the API. Chrome also verified bulk resolution and article publication. The overdue fixture supplied evidence for SLA events.')
picture(Path('docs/screenshots/desktop.png'),4.4)
p('Admin overview with synthetic records. Additional images are in docs/screenshots.')
page();h('9    Security controls')
table(['Control check','Result'],[[r[2],r[4]] for r in case if r[1] in ('security','recovery') or r[2] in ['Internal notes excluded','Ownership enforced','Anonymous denied','Audit restricted']])
h('Verification boundaries',2)
p('Local requests tested access boundaries with separate seeded accounts. Session checks used a copied test cookie before rotation and logout. A mislabeled text file exercised signature rejection. A synthetic unknown address exercised account throttling.')
p('Code inspection covered BCrypt, digest storage, short-lived JWTs, bound SQL parameters, protected download routes and plain-text rendering. Development cookies use HTTP. Local TLS and file checks appear on page 13. No adversarial payloads were tested.')
p('Logout clears the token digest checked at every API read. Session revocation on account changes uses the database epoch. Audit access is restricted, but the database does not provide tamper-proof retention.')
page();h('10    Historical load testing')
p('Local authenticated reads with 0.5–1.5 s think time. Profiles ramp up and down over ten seconds each. Durations are one, three and five minutes for 5, 25 and 50 users respectively. The 100-user run uses five minutes on a separate uninstrumented instance with 100,000 tickets and extras disabled. Shared-host builds and browser activity overlapped parts of testing. Earlier profiles predate optional service integration.')
table(['VUs','Tickets','HTTP','Req/s','Avg ms','p50','p95','p99','Error %'],[[r[i] for i in [0,1,2,3,4,5,7,8,10]] for r in perf])
table(['VUs','p90 ms','Max ms','CPU %','RAM %','Status'],[[r[0],r[6],r[9],avg('host_cpu',r[0]) if r[0]>=50 and (r[0]!=100 or high) and (r[0]!=50 or samples) else 'N/M',avg('memory_percent',r[0]) if r[0]>=50 and (r[0]!=100 or high) and (r[0]!=50 or samples) else 'N/M','PASSED' if r[10]<1 and r[7]<300 else 'FAILED'] for r in perf])
p('N/M means NOT MEASURED. CPU and memory are host means from the sampled interval. Pool utilization and cache hit ratio under load were NOT MEASURED. All these read profiles exclude mutations. The dashboard cache was off in the stress and stretch profiles.')
h('11    Performance optimization')
ab=load('comparisons5') if (raw/'comparisons5.json').exists() else load('comparisons')
def series(name,key='api'):
 return [statistics.median(x[key]) if key=='api' else x[key] for x in ab if x['run'] and x['variant']==name]
def compare(label,before,after,key='api'):
 x,y=[statistics.median(series(name,key)) for name in (before,after)]
 return [label,f'{x:.2f} ms',f'{y:.2f} ms',f'{abs(100*(1-y/x)):.1f}% '+('lower' if y<x else 'higher')]

table(['Experiment','Baseline','Optimized','Change'],[['Index',f'{before} ms',f'{after} ms',f'{gain:.2f}% lower'],compare('Dashboard','direct','cached'),['Read rewrite',f'{q1} ms',f'{q2} ms',f'{100*(1-q2/q1):.2f}% lower'],compare('Mail API','inline','queued'),compare('Mail completion','inline','queued','complete')])
p(f'PostgreSQL EXPLAIN ANALYZE, 100,000 synthetic rows, creator filter and latest 20 results. Discard one warm-up per variant. Median execution time from {times[1:4]} ms versus {times[5:8]} ms. See index.txt. Improvement = 100 × (before − after) / before.')
p(f'Query rewrite on 200 engineers and 100,000 rows. Correlated counts {query[1:4]} ms versus grouped join {query[5:8]} ms. Both use one warm-up and three trials. See query.txt.')
p('Short, sequential samples are sensitive to the buffer cache. This percentage applies to that SQL statement only.')
page();h('12    Incident detection')
p('RulesTest.evaluate compares ten labeled titles against a VPN gateway failure. Five positives include reordered terms and a synonym case. Five negatives include unrelated issues. Normalized token cosine uses a fixed 0.80 threshold.')
table(['TP','FP','FN','TN','Precision','Recall','F1'],[[tp,fp,fn,tn,f'{precision:.1%}',f'{recall:.1%}',f'{f1:.1%}']])
p(f'The ten comparisons took {ns/1e6:.3f} ms together. See page 16 for batch timing. A separate test used five distinct reporters. A small, hand-labeled set cannot establish generalization.')
chart('incident',[('Title classification   /   percent',[('Precision',precision*100),('Recall',recall*100),('F1',f1*100)])])
h('13    Assignment evaluation')
table(['Strategy','Per-engineer counts','Skill match','Unassigned'],[['Weighted' if flag=='true' else 'Round robin',counts,f'{int(hits)/60:.1%}',60-sum(json.loads(counts))] for flag,hits,counts in sim])
p('Four engineers received 60 synthetic requests with a 2 to 1 demand skew. Weighted routing favors matching skills, concentrating work. Round robin spreads work evenly. No elapsed service time or queue drain was simulated.')
page();h('14    Historical performance charts')
chart('profiles',[(label,[(str(r[0])+' users',r[i]) for r in perf]) for i,label in [(7,'HTTP p95   /   ms'),(3,'Throughput   /   requests per second'),(10,'HTTP failures   /   percent')]]+[('Index comparison   /   ms',[('Before',before),('After',after)])])
p('Each panel uses its own zero baseline. Dataset and optional service changes limit cross-profile comparisons. Zero error values have no visible bar.')
page();h('14    Coverage and historical host utilization')
chart('coverage',[('JaCoCo line coverage   /   percent',[(m,pct('LINE',m)) for m in mods])])
im=Image.new('RGB',(1260,530),'white');dr=ImageDraw.Draw(im);font=ImageFont.truetype('arial.ttf',24)
for n,(key,name) in enumerate([('host_cpu','Host CPU'),('memory_percent','Host memory')]):
 y=260*n
 dr.text((0,y),name+'   /   0 to 100%',fill='#17223a',font=font)
 for v in [0,50,100]:dr.line((0,y+240-v*1.9,1250,y+240-v*1.9),fill='#d7dce7')
 if len(samples)>1:dr.line([(i*1250/max(1,len(samples)-1),y+240-1.9*float(r[key])) for i,r in enumerate(samples)],fill='#5047d4',width=4)
im.save(charts/'resources.png');picture(charts/'resources.png',6.7)
if samples:p(f"50-user profile, {len(samples)} observations taken approximately two seconds apart, left to right. Sampling began after startup. Average API resident memory {avg('api_rss_mb')} MB. Generator resident memory {avg('generator_rss_mb')} MB and CPU {avg('generator_cpu')}% of host capacity.")
if high:p(f"100-user profile, {len(high)} samples. Average API resident memory {avg('api_rss_mb',100)} MB and generator memory {avg('generator_rss_mb',100)} MB. Host memory peaked at {max(float(r['memory_percent']) for r in high)}%. See high-resources.csv. Larger profiles are detailed on page 14.")
page();h('15    Defect log')
table(['ID / impact','Cause','Correction','Retest'],[['D1 High','Mail type import','Explicit JavaMailSender import','Build succeeded'],['D2 High','SQL date alias','Explicit AS and error dispatch','Dashboard rerun'],['D3 High','Numeric JDBC mapping','Cast average to float8','Creation rerun'],['D4 Medium','Mobile table clipping','Stack ticket fields','Chrome rerun'],['D5 High','SQL function quoting','Named dollar delimiter','Flyway rerun']])
p('These defects were corrected. Initial HTTP failures are retained in initial-failure.txt and creation-failure.txt. A Windows JAR lock was avoided by running a separate copy.')
h('16    Limitations and next steps')
p('Next priorities are independently labeled incident data, higher-volume mixed writes on separate hardware, and provider-side deduplication. SMTP can still duplicate a delivery after a rollback.')
h('17    Conclusion')
p('The local evidence supports a portfolio demonstration of the tested paths. It does not establish enterprise capacity, deployment security or production availability.')
h('18    Reproduction appendix')
p('Run mvn clean verify in backend, then npm ci, npm test and npm run build in frontend. From the project root follow docs/TESTING.md for the real service sequence. Use scripts/testing/smoke.ps1 and set USERS per profile.')
p('Evidence is in benchmarks/raw-results. The functional appendix links each assertion to a specific JUnit or JSON result. Stress profiles include k6 summaries, resource CSVs and ticket counts. Use scripts/reporting/report.py to rebuild this report.')
page();h('Historical workloads and R5 comparisons')
p('The historical API ran against the separate 100,000-ticket database with optional services off. The arrival test targeted 200 iterations/s for 40 seconds between two ten-second ramps. The mixed test used up to five virtual users with think time. Durations include all HTTP requests, including authentication.')
records=[]
for run in ['arrival','mixed']:
 if not (raw/(run+'.json')).exists():continue
 result=load(run)['metrics']
 records.append([run,result['http_reqs']['count'],round(result['http_reqs']['rate'],2),round(result['http_req_duration']['p(95)'],2),round(result['http_req_failed']['value']*100,2),result.get('dropped_iterations',{}).get('count',0)])
table(['Profile','Requests','Req/s','p95 ms','Error %','Dropped'],records)
if (raw/'mixed.json').exists():p(f"Completed ticket workflows: {load('mixed')['metrics'].get('completed_workflows',{}).get('count',0)}. The aggregate arrival average includes ramps and is not a sustained throughput claim.")
h('Cache and delivery comparisons',2)
if (raw/'comparisons5.json').exists():p('Current run on 10,000 synthetic tickets with an instrumented API. See comparisons5.json. The SQL index and read rewrite studies on page 6 are historical.')
p('One warm-up round and three measured rounds in alternating order. Each dashboard observation is the median of 18 sequential admin requests. Email observations time one fixed Mailpit notice per round. Completion includes polling until the database records consumption.')
table(['Variant','Run 1 ms','Run 2 ms','Run 3 ms'],[[label,*[round(v,2) for v in series(name,k)]] for label,name,k in [('SQL','direct','api'),('Redis','cached','api'),('Inline API','inline','api'),('Queued API','queued','api'),('Inline total','inline','complete'),('Queued total','queued','complete')]])
p('Polling every 120 ms can delay completion. Compare the API and completion medians separately on page 6. Three trials on a shared host limit precision.')
h('Correlation threshold study',2)
study=list(csv.DictReader((raw/'correlation.csv').open()))
best=max((r for r in study if r['partition']=='tune'),key=lambda r:float(r['f1']))
hold=next(r for r in study if r['partition']=='holdout' and r['threshold']==best['threshold'])
p(f"Six thresholds were compared on 60 examples. The highest tuning F1 selected {best['threshold']}. On 60 more examples with different service names, precision was {float(hold['precision']):.1%}, recall {float(hold['recall']):.1%} and F1 {float(hold['f1']):.1%}. False positives and negatives numbered {hold['fp']} and {hold['fn']}. Both sets reuse templates, so this measures template behavior only. See titles.csv and correlation.csv.")
page();h('Deployment and monitoring checks')
p('Docker Desktop ran Java 21 and Nginx in a dedicated Compose project. Check results below include the built application. Monitoring uses a separate stack.')
table(['Check','Result'],[[x[2],x[4]] for x in case if x[1] in ['compose','observability']])
if monitoring:
 panels=load('grafana4')
 empty=[r['title'] for r in panels if not r['values'] or all(x=='NaN' for x in r['values'])]
 p(f"Grafana returned success for {sum(r['status']=='success' for r in panels)} of {len(panels)} queries. No usable sample for {', '.join(empty) or 'none'}. See grafana4.json for raw series and values.")
elif (raw/'panel-series.json').exists():
 series_found=load('panel-series')
 for log in raw.glob('mixed5-*.csv'):
  if any(float(r.get('catalog_hit') or 0)>0 for r in csv.DictReader(log.open())):series_found['rx_catalog_hit_total']=True
 p(f"Current application scrape matched {sum(series_found.values())} of {len(series_found)} distinct series referenced by the dashboard. Missing here: {', '.join(k for k,v in series_found.items() if not v) or 'none'}. See panel-series.json and mixed5 CSV samples. Full Grafana queries were NOT RUN in this revision.")
picture(Path('docs/screenshots/monitoring.png'),3.6)
p('A healthy scrape verifies target connectivity. Idle services can have empty panels. No production traffic is shown.')
page();h('Revision 5    /    Operational checks')
h('Local TLS and recovery',2)
p('A disposable production-profile instance used a private TLS certificate, isolated PostgreSQL, a dedicated RabbitMQ broker and Mailpit. The client verified the certificate and loopback IP. Application and test traffic stayed on the local host and its Docker network.')
table(['Scenario','Elapsed ms','Result'],[[x['name'],x['ms'],'PASSED' if x['passed'] else 'FAILED'] for x in load('production')])
p('Elapsed times include setup and polling. See production.json for the individual checks.')
p('The outage preceded publication. See page 16 for committed replay and deferred failure.')
page();h('Historical five-minute read profiles')
def peak(data,key):return max(float(r[key]) for r in data)
table(['Profile','Peak CPU %','Peak RAM %','Min free MiB','Peak k6 MiB'],[[name,peak(hist,'host_cpu'),peak(hist,'ram_percent'),min(int(x['available_mb']) for x in hist),peak(hist,'generator_rss_mb')] for name,hist in large.items()])
fig=Image.new('RGB',(1250,690),'white')
draw=ImageDraw.Draw(fig)
font=ImageFont.truetype('arial.ttf',24)
for idx,(key,heading) in enumerate([('host_cpu','Host CPU utilization'),('ram_percent','Host RAM utilization')]):
 top=idx*350
 draw.text((0,top),heading,fill='#17223a',font=font)
 for tick in [0,25,50,75,100]:
  y=top+288-tick*2.18
  draw.text((0,y-13),str(tick)+'%',fill='#576478',font=font)
  draw.line((85,y,1230,y),fill='#d8ddec')
 for tick in range(0,301,60):
  draw.text((70+tick*3.72,top+298),str(tick)+'s',fill='#576478',font=font)
 for j,(name,hist) in enumerate(large.items()):
  color=['#5147db','#147b76'][j]
  draw.text((680+j*265,top),('250' if name=='stress' else '500')+' virtual users',font=font,fill=color)
  draw.line([(85+min(300,float(v['seconds']))*3.79,top+288-2.18*float(v[key])) for v in hist],fill=color,width=3)
if large:fig.save(charts/'extended-load.png');picture(charts/'extended-load.png',6.65)
else:p('These historical profiles were NOT RUN or lack complete host observations.')
p('Samples were taken approximately every two seconds. Values include other processes running on the laptop. CPU and RAM limits are guardrails for the test, not production service limits.')
p('The benchmark API used a 256 MiB heap and four JVM-visible processors. Each user signed in separately against the isolated database. Profiles ramp up over 45 seconds, hold for 210 seconds and ramp down over 45 seconds. The 250-user launcher column tracks the wrapper. Separate JVM observations in stress-jvm.csv begin after startup.')
p('These measurements apply to the authenticated read path. The later optional upload scanner was disabled. Remote CI, public deployment, malware challenge testing and independent usability review remain outside this local run.')
page();h('Revision 5    /    Mixed workflows')
runs=[]
for n in (5,25,50,100):
 name='mixed5-'+str(n)
 if not (raw/(name+'.json')).exists():continue
 m=load(name)['metrics']
 samples=list(csv.DictReader((raw/(name+'.csv')).open()))
 runs.append((n,m,samples))
p('A user lists tickets, creates one, accepts, comments and resolves, then reads analytics and articles. Every third iteration adds a reopen cycle. The instrumented API uses a 256 MiB heap.')
if (raw/'seed5.json').exists():
 seed=load('seed5')
 p(f"Initial synthetic data included {seed['tickets']:,} tickets across {seed['departments']} departments and {seed['states']} states, {seed['feedback']} ratings, {seed['files']} attachments and {seed['linked']} incident links. Later runs retain earlier writes.")
table(['Target','HTTP','Req/s','Done','p95 ms','HTTP % fail','Flow % fail'],[[n,m['http_reqs']['count'],round(m['http_reqs']['rate'],2),m.get('completed',{}).get('count',0),round(m['http_req_duration']['p(95)'],2),round(m['http_req_failed']['value']*100,2),round(m['workflow_errors']['value']*100,2)] for n,m,_ in runs])
p('Done counts verified workflows. Closed-loop ramps include sign-in and warm-up. Each profile schedules 15 seconds up, 30 flat and 15 down, with six seconds between levels. No fixed arrival target applies. Escalation stops at 1% errors or p95 of 150/250/400/600 ms by level, or on laptop pressure.')
h('Operation latency at p95 in milliseconds',2)
ops=['create','accept','comment','resolve','reopen']
table(['Target']+ops,[[n,*[round(m['rx_'+o]['p(95)'],1) if 'rx_'+o in m else 'N/M' for o in ops]] for n,m,_ in runs])
def largest(data,key):
 return max([float(r[key]) for r in data if r.get(key)] or ['N/M'])
table(['Target','CPU %','RAM %','k6 MiB','API MiB','Pool busy','Exhausted'],[[n,*[largest(data,k) for k in ['cpu','ram','k6_mb','api_mb','pool_active','exhausted']]] for n,_,data in runs])
p('Maxima are sampled every two seconds. Eight database slots are available. Catalog totals include admin probes. N/M means NOT MEASURED. Outstanding includes unsent and unconsumed outbox rows. Delay covers processed attempts only.')
def increment(data,key):
 values=[float(r[key]) for r in data if r.get(key)]
 return values[-1]-values[0] if values else 0
table(['Target','Outstanding peak','Retried peak','Mean delay s','Cache hits','Misses'],[[n,largest(data,'outstanding'),largest(data,'retried'),round(increment(data,'delay_s')/increment(data,'delay_n'),2) if increment(data,'delay_n') else 'N/M',int(increment(data,'catalog_hit')),int(increment(data,'catalog_miss'))] for n,_,data in runs])
for n,m,data in runs:
 status='PASSED' if m['vus']['max']>=n and m['workflow_errors']['value']<.01 and m['http_req_failed']['value']<.01 and m['http_req_duration']['p(95)']<{5:150,25:250,50:400,100:600}[n] else 'FAILED'
 p(f"{status} {n} target • peak {m['vus']['max']} users, {m['iterations']['rate']:.2f} iterations/s, {m.get('dropped_iterations',{}).get('count',0)} reported drops. See mixed5-{n}.json and matching CSV.")
pending=[str(n) for n in [5,25,50,100] if n not in [x[0] for x in runs]]
if pending:p('NOT RUN or incomplete without summary at '+', '.join(pending)+' users. See the progress ledger for stop conditions.')
page();h('Revision 5    /    Recovery and incident review')
if runs:
 outstanding=max((float(x['outstanding']) for _,_,data in runs for x in data if x.get('outstanding')),default=0)
 p(f'Outstanding notifications peaked at {int(outstanding):,}. The publisher selects up to 32 IDs per 120 ms interval. A completed HTTP workflow can still leave pending notifications. The disposable stack was removed after testing. Drain observations are in mixed5-*-drain.json.')
h('Conflicts and privacy',2)
p('Two eligible engineers submitted the same version concurrently. The test requires one success, one conflict, one owner and one claim event. A second test checks the last capacity slot. The export checks cover formula escaping, private notes, date validation and a PDF text readback. See r4.json.')
p('The incident fixture reviews 25 linked records across two pages. A late report and a prior resolution each invalidate the earlier preview. A fresh resolution must preserve the earlier repair and leave an individual event for each newly resolved request.')
if (raw/'cluster-timing.json').exists():
 p(f"Time from batch start to observed grouping was {load('cluster-timing')['batchToObservedMs']} ms including client overhead. Database timestamps inside one transaction cannot measure delivery time. See cluster-timing.json.")
h('Separate synthetic language check',2)
held=[dict(r,predicted=str(float(r['current'])>=.8).lower()) for r in csv.DictReader((raw/'evaluation5.csv').open()) if r['split']=='test']
a,b,c,d=[sum(r['related']==str(label) and r['predicted']==pred for r in held) for label,pred in [(1,'true'),(0,'true'),(1,'false'),(0,'false')]]
table(['TP','FP','FN','TN','Precision','Recall','F1'],[[a,b,c,d,f'{a/(a+b):.1%}',f'{a/(a+c):.1%}',f'{2*a/(2*a+b+c):.1%}']])
p(f'{len(held)} synthetic pairs were reserved from tuning. The fixed 0.80 rule misses paraphrases and can match similar wording about different failures. These examples measure a deterministic rule. See evaluation5.csv.')
h('Fault injection and earlier failures',2)
if (raw/'smtp-window.json').exists():
 gap=load('smtp-window')
 p(f"Mailpit received {gap['mailCopies']} copy or copies of the test notice after a deferred database failure. The database flagged the notice for review. Replaying an already committed ID separately produced no extra mail. Exactly-once SMTP is unsupported.")
p('Earlier failures are retained in r4-*.json. Corrections covered dispatch of a previously consumed ID, waiting for the saved admin status and granting the test role access to the fault injection sequence. See production.json for the final run.')
p('Hosted CI and publication are BLOCKED pending authorization. Independent review needs participants. New read stress tests and full cross-browser testing were NOT RUN.')
writecsv(out.parent/'workload-appendix.csv',[['target','peak_vus','requests','rps','complete','workflow_errors','http_errors','http_p95_ms','iterations_per_second','dropped','peak_outstanding','min_free_mib','status']]+[[n,m['vus']['max'],m['http_reqs']['count'],m['http_reqs']['rate'],m.get('completed',{}).get('count',0),m['workflow_errors']['value'],m['http_req_failed']['value'],m['http_req_duration']['p(95)'],m['iterations']['rate'],m.get('dropped_iterations',{}).get('count',0),largest(data,'outstanding'),min([int(x['free_mb']) for x in data] or ['N/M']),'PASSED' if m['vus']['max']>=n and m['workflow_errors']['value']<.01 and m['http_req_failed']['value']<.01 and m['http_req_duration']['p(95)']<{5:150,25:250,50:400,100:600}[n] else 'FAILED'] for n,m,data in runs])
page();h('Revision 5    /    Measured changes')
p('Both releases started with 10,000 synthetic tickets. The R5 pool increased from five to eight slots, routing history writes were consolidated and the outbox interval changed. These single runs measure the combined configuration. Shared host activity and differing write counts limit attribution.')
compare_rows=[]
for n,m,data in runs:
 old=load('mixed4-'+str(n))['metrics']
 drain=load('mixed5-'+str(n)+'-drain')
 a,b=[x['http_req_duration']['p(95)'] for x in (old,m)]
 compare_rows.append([n,round(a,1),round(b,1),f'{100*(b/a-1):+.1f}%',drain['created'],drain['consumed'],drain['outstanding'],drain['drain_seconds']])
table(['VUs','R4 p95','R5 p95','Delta','Events','Done','Left','Drain s'],compare_rows)
p('Latency in ms. Negative changes are faster. Drain time starts after generator termination and includes polling overhead. Counts describe events created during each stage. Left covers the entire outbox.')
h('Mail recovery',2)
p('R4 recorded two copies after a forced rollback. R5 commits delivery intent before contacting SMTP. On uncertainty the operator checks the mailbox and can acknowledge delivery without resending. A mistaken manual retry can still duplicate mail.')
h('Title comparison at threshold 0.80',2)
evalrows=list(csv.DictReader((raw/'evaluation5.csv').open()))
results=[]
for split in ('legacy','validation','test'):
 for model in ('baseline','current'):
  subset=[r for r in evalrows if r['split']==split]
  a,b,c,d=[sum(int(r['related'])==label and (float(r[model])>=.8)==pred for r in subset) for label,pred in [(1,True),(0,True),(1,False),(0,False)]]
  results.append([split,model,a,b,c,d,f'{2*a/max(1,2*a+b+c):.1%}'])
table(['Set','Rule','TP','FP','FN','TN','F1'],results)
p('The original 24 pairs informed development. The separate validation and test pairs were hand written after the rules were fixed. These are synthetic, not an independent field validation. See tests/fixtures/fifth.csv and benchmarks/scripts/Fifth.java.')
doc.save(out.with_suffix('.docx'))
out.with_suffix('.md').write_text('\n'.join(md),encoding='utf8')

