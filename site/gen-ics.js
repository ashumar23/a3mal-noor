const R=Math.PI/180,sin=d=>Math.sin(d*R),cos=d=>Math.cos(d*R),tan=d=>Math.tan(d*R),asin=x=>Math.asin(x)/R,acos=x=>Math.acos(Math.max(-1,Math.min(1,x)))/R,atan2=(y,x)=>Math.atan2(y,x)/R,acot=x=>Math.atan(1/x)/R;
const fix=(a,b)=>a-b*Math.floor(a/b);
function sun(jd){const D=jd-2451545,g=fix(357.529+.98560028*D,360),q=fix(280.459+.98564736*D,360),L=fix(q+1.915*sin(g)+.02*sin(2*g),360),e=23.439-.00000036*D;return{d:asin(sin(e)*sin(L)),eq:q/15-fix(atan2(cos(e)*sin(L),cos(L))/15,24)}}
const lat=33.8938,lng=35.5018;
function pt(date){const y=date.getFullYear(),m=date.getMonth()+1,d=date.getDate();const tz=-new Date(y,m-1,d,12).getTimezoneOffset()/60;
 const jd=367*y-Math.floor(7*(y+Math.floor((m+9)/12))/4)+Math.floor(275*m/9)+d+1721013.5-lng/360;
 const mid=t=>fix(12-sun(jd+t).eq,24);const ang=(a,t,ccw)=>{const s=sun(jd+t),T=acos((-sin(a)-sin(s.d)*sin(lat))/(cos(s.d)*cos(lat)))/15;return mid(t)+(ccw?-T:T)};
 let T={f:5,m:18};for(let k=0;k<2;k++){const p=x=>x/24;T={f:ang(16,p(T.f),1),m:ang(4,p(T.m))}}
 const o=tz-lng/15,at=h=>new Date(y,m-1,d,0,Math.round((h+o)*60));return{f:at(T.f),m:at(T.m)}}
const ar=n=>String(n).replace(/\d/g,c=>'٠١٢٣٤٥٦٧٨٩'[c]);
const z=d=>d.toISOString().replace(/[-:]/g,'').replace(/\.\d+/,'');
const fold=l=>{let out='',cur='',b=0;for(const ch of l){const n=Buffer.byteLength(ch);if(b+n>73){out+=cur+'\r\n ';cur='';b=1}cur+=ch;b+=n}return out+cur};
const L=['BEGIN:VCALENDAR','VERSION:2.0','PRODID:-//A3mal Noor//AR','CALSCALE:GREGORIAN','METHOD:PUBLISH','X-WR-CALNAME:أعمال أشهر النور'];
const now=new Date();let n=0;
for(let day=1;day<=90;day++){
 const d=new Date(2026,11,10+day-1),m=pt(d).m,f=pt(new Date(2026,11,10+day)).f;
 for(let t=+m;t<+f-10*60000;t+=2*3600000){
  if(t<+now)continue;
  const left=+f-t,h=Math.floor(left/3600000),mi=Math.floor(left%3600000/60000);
  const rest='باقي '+(h?ar(h)+' س و':'')+ar(mi)+' د حتى صلاة الصبح';
  const title=(t===+m?'بدأ وقت أعمال أشهر النور':'تذكير: أعمال أشهر النور')+' — '+rest;
  const s=new Date(t);
  L.push('BEGIN:VEVENT','UID:a3mal-'+day+'-'+t+'@noor','DTSTAMP:'+z(now),'DTSTART:'+z(s),'DTEND:'+z(new Date(t+5*60000)),
   fold('SUMMARY:'+title),fold('DESCRIPTION:الليلة '+ar(day)+' من ٩٠ — الفجر الساعة '+f.toLocaleTimeString('ar-LB',{hour:'numeric',minute:'2-digit'})+' (توقيت بيروت)'),
   'TRANSP:TRANSPARENT','BEGIN:VALARM','ACTION:DISPLAY',fold('DESCRIPTION:'+title),'TRIGGER:PT0S','END:VALARM','END:VEVENT');n++}
}
L.push('END:VCALENDAR');require('fs').writeFileSync(process.argv[2]||'A3mal-Noor-iPhone.ics',L.join('\r\n')+'\r\n');console.log(n);
