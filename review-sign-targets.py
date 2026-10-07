"""Review all boxed words without modifying original photographs."""
import json
from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
cards=json.loads(Path('assets/photos/cards.json').read_text())
font=ImageFont.truetype('/System/Library/Fonts/AppleSDGothicNeo.ttc',18)
for start in range(0,len(cards),25):
 canvas=Image.new('RGB',(1500,1050),'white');d=ImageDraw.Draw(canvas)
 for offset,c in enumerate(cards[start:start+25]):
  im=Image.open(c['photo']).convert('RGB');w,h=im.size;x,y,bw,bh=c['box'];rect=(x*w,y*h,(x+bw)*w,(y+bh)*h)
  pad=max(15,bh*h*.4);crop=(max(0,rect[0]-pad),max(0,rect[1]-pad),min(w,rect[2]+pad),min(h,rect[3]+pad))
  ImageDraw.Draw(im).rectangle(rect,outline='#245bff',width=3)
  im=im.crop(crop);im.thumbnail((290,154));left=(offset%5)*300;top=(offset//5)*210;canvas.paste(im,(left+(290-im.width)//2,top+28))
  d.text((left+4,top+2),c['id']+' '+c['korean'],font=font,fill='black');d.text((left+4,top+181),c['signText'][:24],font=font,fill='black')
 out=f'/tmp/sign-targets-{start//25}.jpg';canvas.save(out);print(out)
