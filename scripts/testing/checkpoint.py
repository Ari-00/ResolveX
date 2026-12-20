"""Append durable milestones to both ledgers. Run from ResolveX."""
from pathlib import Path
import datetime,sys
status=sys.argv[1]
stamp=datetime.datetime.now().astimezone().isoformat(timespec='seconds')
for name in ('PLAN.md','PROGRESS.md','RESUME.md','docs/REVISION-5-STATUS.md'):
 with Path(name).open('a',encoding='utf8') as f:f.write(f'\n- {stamp} | {status}\n')
print(status)
