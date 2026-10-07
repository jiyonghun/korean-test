// Rebuild the self-contained HTML photograph payload from reviewed local assets.
import fs from 'node:fs/promises';
import path from 'node:path';
const root=import.meta.dirname;
const sources=JSON.parse(await fs.readFile(path.join(root,'assets/photos/sources.json'),'utf8'));
const entries=await Promise.all(sources.map(async p=>({...p,data:'data:image/jpeg;base64,'+(await fs.readFile(path.join(root,p.file))).toString('base64')})));
const target=path.join(root,'design.html');
const html=await fs.readFile(target,'utf8');
const block='<!-- PHOTO_DATA_START -->\n<script id="photo-data" type="application/json">'+JSON.stringify(entries).replaceAll('<','\\u003c')+'</script>\n<!-- PHOTO_DATA_END -->';
const marker=/<!-- PHOTO_DATA_START -->[\s\S]*?<!-- PHOTO_DATA_END -->/;
if(!marker.test(html))throw Error('Photo payload marker missing');
await fs.writeFile(target,html.replace(marker,()=>block));
console.log('Embedded',entries.length,'real photographs; HTML remains standalone.');
