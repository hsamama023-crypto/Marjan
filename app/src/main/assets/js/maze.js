/* Maze: playlist, shopping, mehndi, dulhan, kapre, selfie, room, dance, gana, birthday */
(()=>{
document.head.insertAdjacentHTML('beforeend','<style>.bmdance{animation:avdance .8s ease-in-out infinite alternate}</style>');
const get=(k,d)=>{try{return JSON.parse(localStorage.getItem(k))??d}catch(e){return d}},put=(k,v)=>{try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}};

function playlist(){const d=P('music.list')||{songs:[],playing:''};
  X.sheet('Playlist',(d.playing?'<div class="item"><span>▶️ '+X.esc(d.playing)+'</span><button data-stop>⏹️</button></div>':'')+
    '<button class="wide" id="file">+ Phone se gaana (MP3)</button><input id="nm" placeholder="Ya gaane ka naam (YouTube)"><button class="wide" id="yt">+ Naam save karein</button>'+
    d.songs.map((s,i)=>'<div class="item"><span>'+(s.uri?'🎵 ':'▶️ ')+X.esc(s.name)+'</span><button data-p="'+i+'">Chalao</button><button data-r="'+s.at+'">✏️</button><button data-d="'+s.at+'">🗑️</button></div>').join('')+
    '<small>Bolein: "playlist chalao", "(naam) chalao", "agla gana", "gana band". Awaaz se pehchan ke liye ✏️ se naam Urdu me likh dein. Gaana chalte waqt wake word kaam nahi karta: mic button dabayein, gaana ruk jayega. YouTube wale gaane par khud tap karna par sakta hai.</small>',{
  '#file':()=>P('music.add'),'#yt':()=>{const v=X.val('#nm');if(v){Data.add('songs',{name:v});playlist()}},
  '[data-stop]':()=>{P('music.stop');playlist()},
  '[data-p]':n=>{if(!P('music.play',{i:+n.dataset.p}))alert('Ye file nahi chali, dobara add karein');playlist()},
  '[data-r]':n=>{const l=Data.list('songs'),s=l.find(x=>x.at==n.dataset.r),v=prompt('Naya naam',s.name);if(v){s.name=v;Data.set('songs',l);playlist()}},
  '[data-d]':n=>{if(confirm('Playlist se nikalein?')){P('music.stop');Data.del('songs',+n.dataset.d);playlist()}}})}

function shopping(){const d=Data.list('shop');
  X.sheet('Shopping list','<input id="in" placeholder="Kya lena hai?"><button class="wide" id="add">+ Add</button>'+d.map((s,i)=>'<div class="item"><span data-t="'+i+'">'+(s.done?'✅ <s>'+X.esc(s.text)+'</s>':'⬜ '+X.esc(s.text))+'</span><button data-d="'+s.at+'">🗑️</button></div>').join('')+(d.length?'<button class="wide" id="wa">WhatsApp par bhejein</button>':''),{
  '#add':()=>{const v=X.val('#in');if(v){Data.add('shop',{text:v});shopping()}},
  '[data-t]':n=>{const l=Data.list('shop'),s=l[+n.dataset.t];s.done=!s.done;Data.set('shop',l);shopping()},
  '[data-d]':n=>{Data.del('shop',+n.dataset.d);shopping()},
  '#wa':()=>P('chat.share',{text:'Shopping list:\n'+d.filter(s=>!s.done).map(s=>'• '+s.text).join('\n')})})}

/* har bar naya gol mehndi pattern */
function mehndi(){const r=n=>Math.floor(Math.random()*n),ring=(n,el)=>Array.from({length:n},(_,i)=>'<g transform="rotate('+(360/n*i)+' 150 150)">'+el+'</g>').join('');
  const petal=(a,b,w)=>'<path d="M150 '+(150-a)+'q'+w+' -'+(b-a)/2+' 0 -'+(b-a)+'q-'+w+' '+(b-a)/2+' 0 '+(b-a)+'z"/>';
  const n=8+r(5)*2;
  const art='<circle cx="150" cy="150" r="10"/><circle cx="150" cy="150" r="3"/>'+ring(n,petal(12,48+r(10),9+r(8)))+'<circle cx="150" cy="150" r="62" stroke-dasharray="2 6"/>'+
    ring(n*2,'<circle cx="150" cy="'+(78-r(4))+'" r="'+(3+r(5))+'"/>')+ring(n,petal(78,118+r(12),10+r(10))+petal(86,108,5))+ring(n*2,'<path d="M138 30q12 '+(8+r(14))+' 24 0"/>');
  X.sheet('Mehndi design','<svg viewBox="0 0 300 300" width="100%" style="background:#f6d9bf;border-radius:16px;margin-top:8px"><g fill="none" stroke="#7a2e0e" stroke-width="2">'+art+'</g></svg><button class="wide" id="new">Naya design</button><small>Ye app ke banaye hue gol patterns hain, hath ki poori designs nahi.</small>',{'#new':mehndi})}

function dulhan(){const on=AV.get().bride;
  X.sheet('Dulhan look','<div style="text-align:center">'+AV.svg(220,{bride:true})+'</div><button class="wide" id="w">'+(on?'Saade kapron me wapas':'Har jagah yehi look')+'</button>',{'#w':()=>{AV.set({bride:!on});dulhan()}})}

function clothes(){const l=AV.get(),row=(key,label,colors)=>'<small>'+label+'</small><div>'+colors.map(c=>'<button data-k="'+key+'" data-c="'+c+'" style="background:'+c+';width:36px;height:36px;border-radius:50%;margin-right:8px;border:'+(l[key]===c?'3px solid #fff':'1px solid var(--line)')+'" aria-label="'+label+' '+c+'"></button>').join('')+'</div>';
  X.sheet('Kapre badlo','<div style="text-align:center">'+AV.svg(160)+'</div>'+row('dress','Jora',['#7b4dff','#e0245e','#0f9d76','#e07b00','#1565c0','#222'])+row('scarf','Dupatta',['#35d6ff','#ffd166','#ff8fc7','#ffffff','#7be495','#c2183a'])+row('hair','Baal',['#2b1b3d','#111111','#6b3a1f','#a4501e'])+'<button class="wide" id="du">Dupatta: '+(l.dupatta?'ON':'OFF')+'</button>',{
  '[data-k]':n=>{AV.set({[n.dataset.k]:n.dataset.c});clothes()},'#du':()=>{AV.set({dupatta:!l.dupatta});clothes()}})}

function selfieStart(){X.sheet('Saath selfie','<button class="wide" id="cam">📷 Camera</button><button class="wide" id="gal">🖼️ Gallery</button><small>Tasveer phone par hi judti hai, AI ko nahi jati.</small>',{'#cam':()=>P('maze.camera'),'#gal':()=>P('maze.gallery')})}
function selfie(data){const photo=new Image(),marjan=new Image();let n=0;
  const draw=()=>{if(++n<2)return;const c=document.createElement('canvas');c.width=photo.width;c.height=photo.height;const g=c.getContext('2d');g.drawImage(photo,0,0);
    const w=Math.min(c.width*.6,c.height*.55*marjan.width/marjan.height),h=w*marjan.height/marjan.width;g.drawImage(marjan,c.width-w,c.height-h,w,h);const out=c.toDataURL('image/jpeg',.9);
    X.sheet('Saath selfie','<img src="'+out+'" style="width:100%;border-radius:16px;margin-top:8px" alt="selfie"><button class="wide" id="sh">Share / Save</button>',{'#sh':()=>P('maze.shareImage',{data:out})})};
  photo.onload=marjan.onload=draw;photo.src=data;
  marjan.src=P('maze.marjan')}

const decor={lights:['Fairy lights','<path d="M0 8q50 26 100 0t100 0t100 0t100 0" stroke="#444" fill="none"/>'+[25,75,125,175,225,275,325,375].map((x,i)=>'<circle cx="'+x+'" cy="'+(19)+'" r="5" fill="'+['#ffd166','#ff5d9e','#35d6ff','#7be495'][i%4]+'"/>').join('')],
  plant:['Pauda','<path d="M244 220h30l-5 34h-20z" fill="#b5651d"/><path d="M259 222q-34-14-22-44q22 10 22 44q0-46 22-50q10 30-22 50z" fill="#3fae5a"/>'],
  books:['Kitabein','<path d="M150 100h90v8h-90z" fill="#6b4226"/><path d="M156 100v-30h10v30zM169 100v-38h12v38zM184 100v-26h9v26z" fill="#ffd166"/><path d="M196 100v-34h11v34z" fill="#35d6ff"/>'],
  teddy:['Teddy','<g fill="#c98a4b"><circle cx="352" cy="176" r="16"/><circle cx="340" cy="162" r="7"/><circle cx="364" cy="162" r="7"/><ellipse cx="352" cy="204" rx="18" ry="20"/></g><circle cx="346" cy="174" r="2"/><circle cx="358" cy="174" r="2"/>']};
window.roomExtra=()=>get('room',[]).map(k=>decor[k]?.[1]||'').join('');
function room(){const on=get('room',[]);
  X.sheet('Marjan ka room',Object.entries(decor).map(([k,[name]])=>'<button class="wide" data-k="'+k+'">'+(on.includes(k)?'✓ ':'+ ')+name+'</button>').join('')+'<button class="wide" id="see">🏠 Room dekho</button>',{
  '[data-k]':n=>{const k=n.dataset.k;put('room',on.includes(k)?on.filter(x=>x!==k):[...on,k]);room()},'#see':()=>Home.show()})}

function dance(){const hasSong=(P('music.list')?.songs||[]).findIndex(s=>s.uri);
  X.sheet('Dance','<div style="text-align:center;padding:20px 0">'+BM.img(220,'bmdance')+'</div>'+(hasSong>=0?'<button class="wide" id="m">🎵 Gaane ke saath</button><button class="wide" id="s">Gaana band</button>':'<small>Playlist me gaana dalein to saath bajega.</small>'),{'#m':()=>P('music.play',{i:hasSong}),'#s':()=>P('music.stop')})}

function song(){X.sheet('Gana','<button class="wide" id="own">🎵 Apne gaane (playlist)</button><input id="q" placeholder="YouTube par kaunsa gaana?"><button class="wide" id="yt">YouTube par dhoondo</button><small>Marjan khud gaana nahi gaati, aur app me muft gaane shamil nahi (copyright).</small>',{'#own':playlist,'#yt':()=>{const v=X.val('#q');if(v)X.send('youtube par '+v+' chalao')}})}

function birthday(){const b=get('mbd',null),now=new Date();
  const left=b&&(()=>{let t=new Date(now.getFullYear(),b.m-1,b.d);if(t<new Date(now.getFullYear(),now.getMonth(),now.getDate()))t.setFullYear(t.getFullYear()+1);return Math.round((t-new Date(now.getFullYear(),now.getMonth(),now.getDate()))/864e5)})();
  X.sheet('Marjan ka birthday',(b?'<div class="big">'+(left?left+' din':'🎂 Aaj!')+'</div>'+(left?'':'<div style="text-align:center">'+AV.svg(160)+'<div style="font-size:3rem">🕯️🎂🕯️</div></div>'):'<small>Tareekh aap rakhein.</small>')+'<input id="dt" type="date"><button class="wide" id="set">Tareekh rakhein</button>',{
  '#set':()=>{const[,m,d]=X.val('#dt').split('-').map(Number);if(!m)return;(P('daily.list')||[]).filter(x=>x.type==='mybirthday').forEach(x=>P('daily.remove',{id:x.id}));
    P('daily.add',{type:'mybirthday',text:'آج میرا birthday ہے! مجھے wish کریں 🎂',h:10,m:0,month:m,day:d});put('mbd',{m,d});birthday()}})}

X.section('Maze',[['🎶','Playlist',playlist],['🛒','Shopping',shopping],['🌿','Mehndi',mehndi],['👰','Dulhan look',dulhan],['👗','Kapre badlo',clothes],['📸','Saath selfie',selfieStart],['🛋️','Room sajao',room],['💃','Dance',dance],['🎤','Gana',song],['🎂','Marjan b-day',birthday]]);
window.Maze={playlist,selfie};
})();
