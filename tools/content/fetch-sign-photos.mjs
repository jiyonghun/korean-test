// Download explicitly selected Wikimedia Commons photographs and their attribution.
import fs from 'node:fs/promises';
import path from 'node:path';
import { createHash } from 'node:crypto';
import {jpegDimensions} from './jpeg-dimensions.mjs';
const root = path.resolve(import.meta.dirname, '../../assets/photos');
const names = [
 'COVID19 South Korea pharmacy with sold out sign.jpg',
 '화장실.jpg', '입구 (1).jpg', 'Chowol Station Exit 2.jpg',
 '신길역 환승통로.jpg', 'Starbucks in Insadong, Seoul.jpg',
 '20200806 164450 things places in south korea IMG 9606.jpg',
 '20200806 164454 things places in south korea IMG 9607.jpg',
 '20200806 164456 things places in south korea IMG 9608.jpg',
 '20200806 164500 things places in south korea IMG 9609.jpg',
 '20200806 164520 things places in south korea IMG 9610.jpg',
 '20200806 164524 things places in south korea IMG 9611.jpg',
 '20200806 164536 things places in south korea IMG 9612.jpg',
 '20200806 164808 things places in south korea IMG 9617.jpg',
 '20200806 164810 things places in south korea IMG 9618.jpg',
 '20200806 164828 things places in south korea IMG 9619.jpg',
 '20200806 165008 things places in south korea IMG 9621.jpg',
 '20200806 165010 things places in south korea IMG 9622.jpg',
 '20200806 165044 things places in south korea IMG 9623.jpg',
 '20200806 165154 things places in south korea IMG 9625.jpg',
 '1호선역 스크린도어.JPG', 'Imjin gak caution.jpg',
 '보행 중 스마트 폰주의.jpg', 'Sign of the National Museum of Korea.jpg',
 'Jongno Art Museum sign.jpg', 'Korean Sign - Railway Crossing and Stop.jpg',
 '커피숍.jpg', '베이커리 bakery.jpg',
 '편의점 sign.jpg', '여인숙.jpg', 'Masan Changwon Jinhae Bus Stop.jpg',
 'Korean Sign - No Parking or Stopping 1.jpg', 'Busan subway gates.jpg',
 'Seoraksan Cable Car 01.jpg', 'Sokcho Central Market 01.jpg',
 'Hadong Police Station Eumnae Police box.JPG', 'Road sign at the front of Gyeongbokgung.jpg',
 'JW Marriott Seoul Hotel Information sign on CCTV.jpg',
];
await fs.mkdir(root, { recursive: true });
const headers = { 'User-Agent': 'SignKoreanDesign/1.0 (educational design prototype)' };
const url = new URL('https://commons.wikimedia.org/w/api.php');
Object.entries({ action:'query', format:'json', prop:'imageinfo', iiprop:'url|size|sha1|extmetadata', iiurlwidth:'1200', titles:names.map(n=>'File:'+n).join('|') }).forEach(([k,v])=>url.searchParams.set(k,v));
const res = await fetch(url, { headers });
if(!res.ok)throw Error('Metadata HTTP '+res.status);
const data = await res.json();
const pages = Object.values(data.query.pages);
const records = [];
for (let i=0;i<names.length;i++) {
 const info = pages.find(p=>p.title.replace(/^File:/,'').replaceAll('_',' ')===names[i])?.imageinfo?.[0];
 if(!info){console.log('SKIP missing', names[i]);continue;}
 const m=info.extmetadata;
 const strip=s=>(s||'').replace(/<[^>]*>/g,'').replace(/&amp;/g,'&').trim();
 const license=strip(m.LicenseShortName?.value);
 if(!/CC|Public domain/.test(license)){console.log('SKIP license',names[i],license);continue;}
 const file=`photo-${String(i+1).padStart(2,'0')}.jpg`;
 let existing=false;try{await fs.stat(path.join(root,file));existing=true}catch{}
 if(!existing||process.argv.includes('--refresh')){const image=await fetch(info.thumburl||info.url,{headers});
 if(!image.ok){console.log('SKIP image',names[i],image.status);continue;}
 const bytes=Buffer.from(await image.arrayBuffer());
 if(bytes[0]!==0xff||bytes[1]!==0xd8){console.log('SKIP non-jpeg',names[i]);continue;}
 await fs.writeFile(path.join(root,file),bytes);
 console.log(file,Math.round(bytes.length/1024)+' KB',license);}
 const sha256=createHash('sha256').update(await fs.readFile(path.join(root,file))).digest('hex');
 const size=jpegDimensions(await fs.readFile(path.join(root,file)));
 records.push({file:'assets/photos/'+file,title:names[i],source:info.descriptionurl,original:info.url,...size,sha256,author:strip(m.Artist?.value),license,licenseUrl:m.LicenseUrl?.value||'https://creativecommons.org/publicdomain/mark/1.0/',description:strip(m.ImageDescription?.value),changes:'Uncropped Wikimedia thumbnail; target rectangle is a separate UI overlay, not added lettering.'});
}
let additional=[];try{additional=JSON.parse(await fs.readFile(path.join(root,'sources.json'),'utf8')).filter(p=>/photo-(1\d\d|2[0-4]\d)\.jpg$/.test(p.file))}catch{}
await fs.writeFile(path.join(root,'sources.json'),JSON.stringify([...records,...additional],null,2)+'\n');
console.log('Saved',records.length,'photographs with attribution.');
