import fs from 'node:fs/promises';
import assert from 'node:assert/strict';
import {readablePhotoViewBox} from './readable-photo.mjs';
const sources=JSON.parse(await fs.readFile('assets/photos/sources.json','utf8'));
const cards=JSON.parse(await fs.readFile('assets/photos/cards.json','utf8'));
let minimum=Infinity;
for(const row of cards){const c={...row,photo:sources.find(p=>p.file===row.photo)};
 for(const width of [320,390,430])for(const height of [120,260,640]){
  const [left,top,cw,ch]=readablePhotoViewBox(c,{width,height});
  const [x,y,w,h]=c.box,W=c.photo.width,H=c.photo.height,bw=w*W,bh=h*H,n=[...c.korean.replaceAll(' ','')].length;
  const scale=Math.min(width/cw,height/ch),vertical=bw/bh<.75;
  const glyph=scale*Math.min(vertical?bw:bw/n,vertical?bh/n:bh);minimum=Math.min(minimum,glyph);
  assert.ok(glyph>=28,`${c.id}: glyph too small (${glyph.toFixed(1)}px)`);
  assert.ok(left<=x*W&&top<=y*H&&left+cw>=(x+w)*W-.001&&top+ch>=(y+h)*H-.001,`${c.id}: clipped target`);
  assert.ok(left>=0&&top>=0&&left+cw<=W+.001&&top+ch<=H+.001,`${c.id}: outside source`);
 }
}
console.log(`PASS: ${cards.length} targets × 9 photo-area sizes; no clipping; minimum estimated glyph ${minimum.toFixed(1)}px.`);
