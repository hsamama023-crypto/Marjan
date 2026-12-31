/* Extra: backup, photo, subah report, paani/dawai, SOS, habit, focus */
(()=>{
const two=n=>String(n).padStart(2,'0');
const daily=type=>(P('daily.list')||[]).filter(x=>x.type===type);
const rows=(type,label)=>daily(type).map(a=>'<div class="item"><span>'+two(a.h)+':'+two(a.m)+(label?' · '+X.esc(a.text):'')+'</span><button data-d="'+a.id+'">🗑️</button></div>').join('');
const addAt=(type,text,time)=>{const[h,m]=time.split(':').map(Number);P('daily.add',{type,text,h,m})};
const del=again=>n=>{P('daily.remove',{id:+n.dataset.d});again()};

function backup(){X.sheet('Backup / Restore','<button class="wide" id="s">💾 Backup file banayein</button><button class="wide" id="r">📂 Backup wapas layein</button><small>File me: chats, memory, kaam, orders, yaad dihaniyan, notes, hisab, shopping, diary, playlist, habits. API keys aur secrets NAHI jate, secret chat bhi nahi. File par password nahi hota, sambhal kar rakhein.</small>',{
  '#s':()=>P('extra.backup'),'#r':()=>{if(confirm('Mojooda lists file wali lists se badal jayengi. Jari rakhein?'))P('extra.restore')}})}

function photo(){X.sheet('Photo dikhao','<small>⚠️ Jo tasveer aap chunenge woh jawab ke liye AI provider (Google Gemini) ko bheji jayegi.</small><textarea id="q" placeholder="Is tasveer ke bare me kya poochna hai?"></textarea><button class="wide" id="c">📷 Camera se bhejein</button><button class="wide" id="g">🖼️ Gallery se bhejein</button>',{
  '#c':()=>send('camera'),'#g':()=>send('gallery')});
  function send(from){const q=X.val('#q');X.close();view='chat';render();P('extra.photo',{from,q})}}

function report(){X.sheet('Subah ki report','<input id="tm" type="time" value="07:00"><button class="wide" id="add">Roz is waqt report do</button><button class="wide" id="now">Abhi sunao</button>'+rows('report')+'<small>Mausam, namaz ke waqt, yaad dihaniyan aur kaam. Notification dabane par Marjan parh kar sunati hai. Net na ho to pichla mausam batati hai.</small>',{
  '#add':()=>{const t=X.val('#tm');if(t){daily('report').forEach(a=>P('daily.remove',{id:a.id}));addAt('report','report',t);report()}},
  '#now':()=>{X.close();P('extra.report')},'[data-d]':del(report)})}

function water(){X.sheet('Paani ki yaad','<input id="tm" type="time"><button class="wide" id="add">+ Waqt add karein</button>'+rows('water'),{
  '#add':()=>{const t=X.val('#tm');if(t){addAt('water','پانی پی لیں 💧',t);water()}},'[data-d]':del(water)})}
function medicine(){X.sheet('Dawai ki yaad','<input id="nm" placeholder="Dawai ka naam"><input id="tm" type="time"><button class="wide" id="add">+ Add karein</button>'+rows('medicine',true)+'<small>Sirf waqt yaad dilati hai. Kaunsi dawai aur kitni, ye apne doctor se poochein.</small>',{
  '#add':()=>{const t=X.val('#tm'),n=X.val('#nm');if(t){addAt('medicine','دوائی کا وقت'+(n?': '+n:''),t);medicine()}},'[data-d]':del(medicine)})}

function sos(){const s=Data.list('sos').pop();
  X.sheet('SOS',(s?'<div class="item"><span>'+X.esc(s.name)+'<br><small>'+X.esc(s.number)+'</small></span></div><button class="wide" id="go" style="background:#b00020;color:#fff;font-size:1.3rem">🆘 SOS bhejein</button>':'')+
    '<input id="nm" placeholder="Contact ka naam"><input id="no" type="tel" placeholder="Phone number"><button class="wide" id="save">Number save karein</button><small>Button dabane aur confirm karne par is number ko SMS jata hai, location ke saath. Pehli baar SMS aur location ki ijazat dein (abhi test SMS bhej kar dekh lein). Ye emergency helpline ka badal nahi.</small>',{
  '#go':()=>{if(confirm('SOS SMS '+s.name+' ('+s.number+') ko bhejein?')){window.Extra.sos('Location dhoond kar bhej rahi hun...');P('extra.sos')}},
  '#save':()=>{const number=X.val('#no').replace(/[^0-9+]/g,'');if(number.length<7){alert('Sahi number likhein');return}Data.set('sos',[{name:X.val('#nm')||'SOS contact',number,at:Date.now()}]);sos()}})}

const ymd=d=>d.getFullYear()+'-'+two(d.getMonth()+1)+'-'+two(d.getDate());
function streak(days){const d=new Date();let n=0;if(!days.includes(ymd(d)))d.setDate(d.getDate()-1);while(days.includes(ymd(d))){n++;d.setDate(d.getDate()-1)}return n}
function habits(){const d=Data.list('habits'),today=ymd(new Date());
  X.sheet('Habit tracker','<input id="in" placeholder="Nayi aadat (jaise: walk)"><button class="wide" id="add">+ Add</button>'+d.map((h,i)=>'<div class="item"><span>'+X.esc(h.text)+'<br><small>🔥 '+streak(h.days||[])+' din</small></span><button data-t="'+i+'">'+((h.days||[]).includes(today)?'✅':'⬜')+'</button><button data-d="'+h.at+'">🗑️</button></div>').join(''),{
  '#add':()=>{const v=X.val('#in');if(v){Data.add('habits',{text:v,days:[]});habits()}},
  '[data-t]':n=>{const l=Data.list('habits'),h=l[+n.dataset.t];h.days=h.days||[];h.days=h.days.includes(today)?h.days.filter(x=>x!==today):[...h.days,today].slice(-400);Data.set('habits',l);habits()},
  '[data-d]':n=>{if(confirm('Ye aadat mitayein?')){Data.del('habits',+n.dataset.d);habits()}}})}

const load=()=>{try{return JSON.parse(localStorage.getItem('focus'))}catch(e){return null}},save=v=>{try{v?localStorage.setItem('focus',JSON.stringify(v)):localStorage.removeItem('focus')}catch(e){}};
let run=load();
const left=()=>{const s=Math.max(0,Math.ceil((run.end-Date.now())/1000));return two(Math.floor(s/60))+':'+two(s%60)};
function focus(){X.sheet('Focus mode',run?'<div class="big" id="ft">'+left()+'</div><button class="wide" id="stop">Rokein</button>':'<input id="mn" type="number" inputmode="numeric" value="25" min="1" max="180"><button class="wide" id="go">Padhai shuru</button><small>Waqt poora hone par Marjan shabashi deti hai; app band ho to notification aati hai.</small>',{
  '#go':()=>{const min=Math.min(180,Math.max(1,+X.val('#mn')||25));run={min,end:Date.now()+min*60000,id:P('extra.focus',{min})};save(run);focus()},
  '#stop':()=>{P('extra.unfocus',{id:run.id});run=null;save(null);focus()}})}
setInterval(()=>{if(!run)return;const t=X.q('#ft');if(t)t.textContent=left();
  if(Date.now()>=run.end){const{min,end}=run;run=null;save(null);if(Date.now()-end<60000){window.app&&app.say('شاباش! آپ نے '+min+' منٹ دل لگا کر پڑھا۔ اب تھوڑا آرام کر لیں 🌟')}if(t)X.close()}},1000);

X.section('Extra',[['🆘','SOS',sos],['📷','Photo dikhao',photo],['🌅','Subah report',report],['💧','Paani',water],['💊','Dawai',medicine],['✅','Habits',habits],['⏳','Focus',focus],['💾','Backup',backup],
  ['📱','Widget',()=>X.sheet('Home screen widget','<small>Phone ki home screen par khali jagah daba kar rakhein → Widgets → Marjan PRO → mic wala widget laga dein. Ek tap par app khul kar sunne lagti hai.</small>')]]);
window.Extra={sos(text){X.sheet('SOS','<div style="font-size:1.2rem;margin-top:10px">'+X.esc(text)+'</div>')}};
})();
