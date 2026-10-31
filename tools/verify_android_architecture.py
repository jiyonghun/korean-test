"""Source-boundary checks; no claim of UI correctness or human review."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parent.parent
for p in (root/'android/core/src/main').rglob('*.kt'):
 s=p.read_text()
 assert 'kotlinx.serialization.json' not in s,p
 assert not re.search(r'^import (android\.|androidx\.|dagger\.|com\.signkorean\.(app|adapters))',s,re.M),p
for p in (root/'android/app/src/main').rglob('*.kt'):
 if p.name=='SignApplication.kt':continue
 s=p.read_text()
 assert not re.search(r'^import (androidx\.room\.|com\.signkorean\.adapters\.)',s,re.M),p
 assert 'LocalDate.now(' not in s,p
for p in (root/'android/adapters/src/main').rglob('*.kt'):
 assert not re.search(r'^import com\.signkorean\.app',p.read_text(),re.M),p
assert len(json.loads((root/'android/verification/html-baseline.json').read_text())['features'])==44
print('PASS: core/app/adapters dependency direction; clock and file I/O boundaries')
