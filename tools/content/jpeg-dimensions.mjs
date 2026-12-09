// Read the actual downloaded frame, not Commons' requested thumbnail size.
export function jpegDimensions(bytes){
  if(bytes[0]!==255||bytes[1]!==216)throw Error('Not a JPEG');
  for(let i=2;i<bytes.length;){
    if(bytes[i++]!==255)throw Error('Invalid JPEG segment');
    while(bytes[i]===255)i++;
    const marker=bytes[i++];
    if(marker===217||marker===218)break;
    const length=bytes.readUInt16BE(i);
    if([192,193,194,195,197,198,199,201,202,203,205,206,207].includes(marker))return {width:bytes.readUInt16BE(i+5),height:bytes.readUInt16BE(i+3)};
    if(length<2)throw Error('Invalid JPEG segment length');
    i+=length;
  }
  throw Error('JPEG frame dimensions missing');
}
