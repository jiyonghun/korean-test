// Readability is measured per glyph, not by the presence of a rectangle.
export function readablePhotoViewBox(c, viewport={width:360,height:520}) {
 const W=c.photo.width,H=c.photo.height,[x,y,w,h]=c.box;
 const bx=x*W,by=y*H,bw=w*W,bh=h*H;
 const count=[...c.korean.replaceAll(' ','')].length;
 const vertical=bw/bh<.75;
 const glyph=Math.min(vertical?bw:bw/count,vertical?bh/count:bh);
 const desired=viewport.height<220?32:44;
 const scale=desired/glyph;
 const contextW=bw+Math.max(W*.11,bw*.9),contextH=bh+Math.max(H*.09,bh*.9);
 const cw=Math.min(W,Math.max(bw*1.10,Math.min(contextW,viewport.width/scale)));
 const ch=Math.min(H,Math.max(bh*1.12,Math.min(contextH,viewport.height/scale)));
 const left=Math.max(0,Math.min(W-cw,bx+bw/2-cw/2));
 const top=Math.max(0,Math.min(H-ch,by+bh/2-ch/2));
 return[left,top,cw,ch];
}
