/* Personality: mood, andaz, naam, diary, secrets, ghar, status, jhankne wali avatar */
(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#online{text-align:center;font-size:.72rem;letter-spacing:.15em;color:#3dffa8;margin:-2px 0 4px}
#peek{position:fixed;right:-70px;top:42%;width:74px;z-index:5;transition:right .9s cubic-bezier(.3,1.4,.4,1);rotate:-18deg;cursor:pointer}#peek.out{right:-20px}
#room{border-radius:16px;overflow:hidden;position:relative;height:300px}
#room>svg{position:absolute;inset:0;width:100%;height:100%}#room .who{position:absolute;left:50%;bottom:8px;translate:-50% 0}
</style>`);
const info=()=>P('persona.info')||{name:'Marjan',style:'pyari',mood:'',emoji:true,angry:false,wall:'#3a2366'};
const online=document.createElement('div');online.id='online';document.querySelector('h1').after(online);
const status=()=>{const i=info();online.textContent=document.body.dataset.s==='thinking'?'✍️ typing…':'● online'+(i.angry?' · thori naraz 😤':'');document.querySelector('h1').textContent=i.name};
const st=ui.state;ui.state=m=>{st.call(ui,m);status()};status();
const peek=document.createElement('div');peek.id='peek';document.body.append(peek);
peek.onclick=()=>{peek.classList.remove('out');app&&app.say('جی، میں یہیں ہوں 👀')};
setInterval(()=>{if(document.body.dataset.s&&document.body.dataset.s!=='idle')return;peek.innerHTML=AV.svg(74,{angry:info().angry});peek.classList.add('out');setTimeout(()=>peek.classList.remove('out'),4000)},38000);
const set=(k,v)=>{P('persona.set',{key:k,value:v});status()};
function mood(){const i=info();X.sheet('Aap ka mood',['khush','udaas','thaka hua','ghussa','normal'].map(m=>'<button class="wide" data-m="'+m+'">'+((i.mood||'normal')===m?'✓ ':'')+m+'</button>').join(''),{'[data-m]':n=>{set('mood',n.dataset.m==='normal'?'':n.dataset.m);X.close();app&&app.say(n.dataset.m==='khush'?'ماشاءاللہ! خوش رہیں 😊':n.dataset.m==='normal'?'ٹھیک ہے':'میں سن رہی ہوں، بتائیں کیا ہوا؟')}})}
function character(){const i=info();X.sheet('Marjan ka andaz','<button class="wide" data-s="pyari">'+(i.style==='pyari'?'✓ ':'')+'🌸 Pyari Marjan</button><button class="wide" data-s="shararti">'+(i.style==='shararti'?'✓ ':'')+'😜 Shararti Marjan</button><button class="wide" id="em">Emoji aur shairi: '+(i.emoji?'ON':'OFF')+'</button><input id="nm" value="'+X.esc(i.name)+'"><button class="wide" id="sv">Naam badlein</button><small>Wake word "Marjan" hi rahega. Rang neeche gol buttons se badlein.</small>',{
  '[data-s]':n=>{set('style',n.dataset.s);character()},'#em':()=>{set('emoji',!i.emoji);character()},'#sv':()=>{set('ainame',X.val('#nm')||'Marjan');character()}})}
function entries(title,key,hint){const d=P('persona.list',{key})||[];X.sheet(title,'<small>Ye phone par hi rehta hai, AI ko nahi jata.</small><textarea id="in" placeholder="'+hint+'"></textarea><button class="wide" id="add">Save karein</button>'+d.slice().reverse().map(e=>'<div class="item"><span><small>'+new Date(e.at).toLocaleDateString('en',{day:'numeric',month:'short'})+'</small><br>'+X.esc(e.text)+'</span><button data-d="'+e.at+'">🗑️</button></div>').join(''),{
  '#add':()=>{const v=X.val('#in');if(v){P('persona.add',{key,text:v});entries(title,key,hint)}},'[data-d]':n=>{if(confirm('Mitayein?')){P('persona.del',{key,at:+n.dataset.d});entries(title,key,hint)}}})}
function home(){const i=info(),h=new Date().getHours(),night=h<6||h>=18;
  X.sheet(i.name+' ka ghar','<div id="room"><svg viewBox="0 0 400 300" preserveAspectRatio="xMidYMid slice"><rect width="400" height="220" fill="'+i.wall+'"/><rect y="220" width="400" height="80" fill="#6b4226"/><rect x="28" y="36" width="100" height="90" rx="8" fill="'+(night?'#0b1440':'#8fd4ff')+'" stroke="#ffe9c2" stroke-width="6"/><circle cx="100" cy="62" r="14" fill="'+(night?'#fff6c2':'#ffd166')+'"/><path d="M78 36v90M28 81h100" stroke="#ffe9c2" stroke-width="4"/><rect x="270" y="170" width="120" height="56" rx="10" fill="#e05a8a"/><rect x="280" y="156" width="40" height="24" rx="10" fill="#fff"/><path d="M40 230v-70" stroke="#ddd" stroke-width="5"/><path d="M18 162h44l-10-30H28z" fill="#ffd166"/><ellipse cx="200" cy="264" rx="110" ry="24" fill="#35d6ff55"/><rect x="290" y="50" width="70" height="52" fill="#ffd166"/><path d="M325 90c-22-14-14-32 0-20 14-12 22 6 0 20z" fill="#e0245e"/>'+(window.roomExtra?roomExtra():'')+'</svg><div class="who">'+AV.svg(130,{angry:i.angry})+'</div></div><button class="wide" id="wc">Deewar ka rang badlo</button><button class="wide" id="man">'+(i.angry?'🌹 Manao':'💬 Baat karo')+'</button>',{
  '#wc':()=>{const c=['#3a2366','#8c2f5b','#14596b','#2f6b3a','#8a5a16'];set('wall',c[(c.indexOf(i.wall)+1)%c.length]);home()},'#man':()=>X.send(i.angry?'sorry maan jao':'kaisi ho')})}
X.section('Personality',[['🎭','Mood',mood],['🌸','Andaz aur naam',character],['📔','Diary',()=>entries('Roz ki diary','diary','Aaj kya hua?')],['🤫','Secrets',()=>entries('Best friend secrets','secrets','Koi raaz…')],
  ['🏠','Ghar',home],['🧠','Memory',()=>{view='memory';app&&app.lists();render();$('list').scrollIntoView({block:'center'})}],['🤲','12 baje dua',()=>{const on=P('persona.midnight');X.sheet('Raat 12 baje dua','<div class="big">'+(on?'ON':'OFF')+'</div><small>Raat 12 baje notification me dua aayegi.</small>')}]]);
window.Home={show:home};
})();
