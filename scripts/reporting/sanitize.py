"""Remove host identifiers from shareable test artefacts. Preserve assertion outcomes."""
from pathlib import Path
import re,xml.etree.ElementTree as ET,os
root=Path("benchmarks/raw-results")
for p in root.glob("TEST-rx.*.xml"):
 tree=ET.parse(p)
 for node in list(tree.getroot()):
  if node.tag!='testcase':
   tree.getroot().remove(node)
   continue
  for e in list(node):
   if e.tag in ("system-out","system-err"):
    keep=[s for s in (e.text or "").splitlines() if s.startswith(("EVAL ","SIM "))]
    if keep:e.text="\n".join(keep)
    else:node.remove(e)
 tree.write(p,encoding="utf8",xml_declaration=True)
for p in root.iterdir():
 if p.suffix not in ('.json','.txt','.xml','.csv'):continue
 s=p.read_bytes()
 if p.name=='jacoco.xml':s=re.sub(rb'<sessioninfo [^>]+/>',b'',s)
 if os.getenv('USERNAME') and len(os.getenv('USERNAME'))>=4:
  s=re.sub(rb'(?i)(?<=users[\\/])'+re.escape(os.getenv('USERNAME').encode())+rb'(?=[\\/])',b'local-user',s)
 s=re.sub(rb'(?i)(users[\\/]+)[^\\/\s"]+([\\/]+)',rb'\1local-user\2',s)
 if p.read_bytes()!=s:p.write_bytes(s)
