// Pad the reviewed word bounds without changing the original image or raw coordinates.
export function paddedPhotoBox(c){
 const W=c.photo.width,H=c.photo.height,[x,y,w,h]=c.box;
 const px=Math.max(w*.10,4/W),py=Math.max(h*.04,2/H);
 const left=Math.max(0,x-px),top=Math.max(0,y-py);
 return[left,top,Math.min(1,x+w+px)-left,Math.min(1,y+h+py)-top];
}
export function shouldFocusPhoto(c,viewport,minimumGlyph=44){
 const [x,y,w,h]=c.box,W=c.photo.width,H=c.photo.height,n=[...c.korean.replaceAll(' ','')].length;
 const vertical=w*W/(h*H)<.75;
 const glyph=Math.min(vertical?w*W:w*W/n,vertical?h*H/n:h*H);
 return glyph*Math.min(viewport.width/W,viewport.height/H)<minimumGlyph;
}
// The expanded rectangle, including margins, must remain inside the readable viewport.
export function readablePhotoViewBox(c, viewport={width:360,height:520}) {
 const W=c.photo.width,H=c.photo.height,[x,y,w,h]=paddedPhotoBox(c);
 const bx=x*W,by=y*H,bw=w*W,bh=h*H;
 const rawW=c.box[2]*W,rawH=c.box[3]*H,n=[...c.korean.replaceAll(' ','')].length;
 const vertical=rawW/rawH<.75;
 const glyph=Math.min(vertical?rawW:rawW/n,vertical?rawH/n:rawH);
 const desired=viewport.height<220?36:48;
 const scale=desired/glyph;
 const contextW=bw+Math.max(W*.08,bw*.5),contextH=bh+Math.max(H*.06,bh*.5);
 const cw=Math.min(W,Math.max(bw*1.04,Math.min(contextW,viewport.width/scale)));
 const ch=Math.min(H,Math.max(bh*1.04,Math.min(contextH,viewport.height/scale)));
 const left=Math.max(0,Math.min(W-cw,bx+bw/2-cw/2));
 const top=Math.max(0,Math.min(H-ch,by+bh/2-ch/2));
 return[left,top,cw,ch];
}
