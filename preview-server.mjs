// Allowlisted public prototype files only. Never expose .env or the repository.
import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
http.createServer(async(req,res)=>{
 const url=req.url.split('?')[0],file=url==='/'?'design-mobile.html':url.slice(1);
 const allowed=['design.html','design-mobile.html','design-color-board.html','assets/branding/korean-word-master-app-icon.png'].includes(file)||/^assets\/photos\/photo-(\d{2}|1\d{2}|2[0-4]\d)\.jpg$/.test(file)||/^qa-report-2026-10-29\/device-full\/screenshots\/[a-z0-9-]+\.png$/.test(file);
 if(req.method!=='GET'||!allowed){res.writeHead(404);res.end('Not found');return}
 try{const bytes=await fs.readFile(path.join(import.meta.dirname,file));const type=file.endsWith('.jpg')?'image/jpeg':file.endsWith('.png')?'image/png':'text/html; charset=utf-8';res.writeHead(200,{'Content-Type':type,'Cache-Control':'no-store','X-Content-Type-Options':'nosniff'});res.end(bytes)}catch{res.writeHead(404);res.end('Preview unavailable')}
}).listen(8765,'127.0.0.1',()=>console.log('HTML-only preview: http://127.0.0.1:8765/design.html'));
