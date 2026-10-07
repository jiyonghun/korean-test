// Lightweight folder-based counterpart; original design.html stays standalone.
import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
const match=html.match(/<script id="photo-data" type="application\/json">([\s\S]*?)<\/script>/);
const photos=JSON.parse(match[1]).map(({data,...p})=>({...p,data:p.file}));
html=html.replace(match[0],()=>'<script id="photo-data" type="application/json">'+JSON.stringify(photos).replaceAll('<','\\u003c')+'</script>');
await fs.writeFile('design-mobile.html',html);
console.log('Mobile HTML:',Math.round(Buffer.byteLength(html)/1024),'KB; photos loaded as needed from assets/photos.');
