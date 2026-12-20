from pathlib import Path
import zipfile,os,hashlib
root=Path.cwd()
assert root.name=='ResolveX'
secrets=[l.split('=',1)[1].encode() for l in Path('.env').read_text().splitlines() if '=' in l and len(l.split('=',1)[1])>15]
import sys
dest=root.parent/('ResolveX-R5-Checkpoint.zip' if '--checkpoint' in sys.argv else 'ResolveX-Revision-5.zip')
paths=[]
for folder,dirs,names in os.walk(root):
 dirs[:]=[d for d in dirs if d not in ['node_modules','dist','target','.git','__pycache__']]
 for n in names:
  if n.endswith(('.log','.tmp','.key','.pem','.p12','.jks','.pfx','.exec','.crt','.keystore','.zip')):continue
  if n.startswith(('~$','.env')) and n!='.env.example':continue
  p=Path(folder)/n
  assert not any(s in p.read_bytes() for s in secrets),p
  paths.append(p)
temporary=dest.with_suffix('.zip.tmp')
with zipfile.ZipFile(temporary,'w',compression=zipfile.ZIP_DEFLATED) as z:
 for p in paths:z.write(p,p.relative_to(root.parent))
with zipfile.ZipFile(temporary) as z:
 assert z.testzip()==None and 'ResolveX/.env' not in z.namelist()
temporary.replace(dest)
print(len(paths),'files',dest.stat().st_size,'bytes',hashlib.sha256(dest.read_bytes()).hexdigest())
