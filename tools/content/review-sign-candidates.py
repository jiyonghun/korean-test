"""QA sheets only: leaves source photographs unchanged."""
import json, sys
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
items=json.loads(Path('assets/candidates/proposals.json').read_text())
font=ImageFont.truetype('/System/Library/Fonts/AppleSDGothicNeo.ttc',17)
for start in range(0,len(items),25):
 canvas=Image.new('RGB',(1500,1550),'white');draw=ImageDraw.Draw(canvas)
 for offset,p in enumerate(items[start:start+25]):
  x=(offset%5)*300;y=(offset//5)*310
  image=Image.open(p['file']).convert('RGB');image.thumbnail((292,206));canvas.paste(image,(x+(292-image.width)//2,y+22))
  draw.text((x+5,y+2),str(start+offset)+' '+p['file'].split('/')[-1],font=font,fill='black')
  draw.text((x+5,y+230),' / '.join(c['korean'] for c in p['choices'][:5]),font=font,fill='black')
  draw.text((x+5,y+253),p['title'][5:][:28],font=font,fill='black')
  draw.text((x+5,y+278),p['title'][33:60],font=font,fill='black')
 out=f'/tmp/sign-candidates-{start//25}.jpg';canvas.save(out);print(out)
