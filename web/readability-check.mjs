import fs from 'node:fs/promises';
import assert from 'node:assert/strict';
import {readablePhotoViewBox,paddedPhotoBox,shouldFocusPhoto} from './readable-photo.mjs';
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
  const [px,py,pw,ph]=paddedPhotoBox(c);
  assert.ok(px<=x&&py<=y&&px+pw>=x+w-.000001&&py+ph>=y+h-.000001,`${c.id}: padded box lost original letters`);
  assert.ok(left<=px*W+.001&&top<=py*H+.001&&left+cw>=(px+pw)*W-.001&&top+ch>=(py+ph)*H-.001,`${c.id}: clipped expanded box`);
  assert.equal(typeof shouldFocusPhoto(c,{width,height}),'boolean');
  assert.ok(left>=0&&top>=0&&left+cw<=W+.001&&top+ch<=H+.001,`${c.id}: outside source`);
 }
}
console.log(`PASS: ${cards.length} targets × 9 photo-area sizes; no clipping; minimum estimated glyph ${minimum.toFixed(1)}px.`);
