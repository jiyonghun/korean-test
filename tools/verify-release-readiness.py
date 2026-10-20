"""A debug build is not permission to distribute unreviewed educational/media content."""
from pathlib import Path
import json,sys
root=Path(__file__).resolve().parent.parent
issues=[]
for path in sorted((root/'content/locales').glob('*.json')):
 d=json.loads(path.read_text())
 if d.get('reviewStatus')!='approved' or not d.get('reviewer','').strip():issues.append(path.stem+': native/educational review pending')
approval=json.loads((root/'content/release-approvals.json').read_text())
if approval.get('mediaDistributionReviewed') is not True or not approval.get('mediaReviewer','').strip():issues.append('media: distribution review pending')
if issues:
 print('Release gated; debug APK remains available.\n'+'\n'.join(issues));sys.exit(1)
print('PASS: recorded release approvals')
