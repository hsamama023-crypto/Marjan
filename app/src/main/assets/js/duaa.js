/* Pari G wale features: waking up, mood %, agent swarm, dashboard, recalls, radar, PC link. Purana design wese hi. */
(()=>{
const $=id=>document.getElementById(id),A=()=>window.Android;
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const store=(k,v)=>{try{return v===undefined?localStorage.getItem(k):localStorage.setItem(k,v)}catch(e){return null}};
document.head.insertAdjacentHTML('beforeend',`<style>
#mood{display:block;width:max-content;margin:0 auto;padding:5px 14px;border:1px solid #1d4a6b;border-radius:20px;font-size:13px;color:#cfefff}
#agents{display:flex;gap:8px;justify-content:center;margin:12px 0;flex-wrap:wrap}
#agents span{padding:8px 12px;border:1px solid #16344b;border-radius:14px;font-size:12px;color:#7d9bb0;transition:.3s}
#agents span.on{color:#fff;border-color:#3fb6ff;box-shadow:0 0 16px #3fb6ff,inset 0 0 10px rgba(63,182,255,.4)}
#radar{animation:none!important;position:fixed;inset:0;z-index:55;background:#02060c;display:flex;flex-direction:column}#radar[hidden]{display:none}
#radar header{display:flex;gap:10px;align-items:center;justify-content:space-between;padding:10px 14px}#radar header span{flex:1;font-size:12px;color:#7d9bb0}#radar [data-map]{flex:1;background:#02060c}
#face{position:absolute;left:50%;top:50%;translate:-50% -50%;width:92%;margin:0;box-shadow:none;clip-path:none;cursor:pointer}#face[hidden]{display:none}#core:has(#face:not([hidden])) #orb{opacity:.22}
.bars{display:flex;gap:6px;align-items:flex-end;height:70px}.bars span{flex:1;background:#3fb6ff;border-radius:6px 6px 0 0;min-height:3px}
</style>`);

/* ---- asli halat (opening aur buttons ke liye) ---- */
const oldSettings=ui.settings;
ui.settings=o=>{oldSettings(o);window.marjanInfo={ai:!!(o.gemini||o.groq),cloud:!!o.cloud,bg:!!o.wake,name:o.name||''};$('cloudbtn')&&($('cloudbtn').textContent='Cloud memory: '+(o.cloud?'ON':'OFF'));cloud=o.cloud;ui.role&&ui.role(o.hue||0);ui.namazFix&&ui.namazFix(o.namazfix||[])};

/* ---- mood aur agents ---- */
const orb=$('orb'),box=orb.parentElement;
const mood=document.createElement('div');mood.id='mood';mood.textContent='Mood: abhi andaza nahi';
(box.closest('.stage')||orb).before(mood);
ui.mood=(l,p)=>mood.textContent='Mood (andaza): '+l+' '+p+'%';
const agents=document.createElement('div');agents.id='agents';
agents.innerHTML=[['research','Research Agent'],['memory','Memory Agent'],['task','Task Agent']].map(a=>'<span data-a="'+a[0]+'">'+a[1]+'</span>').join('');
$('stats').after(agents);
const timers={};
ui.agent=name=>{const s=agents.querySelector('[data-a='+name+']');if(!s)return;s.classList.add('on');clearTimeout(timers[name]);timers[name]=setTimeout(()=>s.classList.remove('on'),4000)};
const oldState=ui.state;ui.state=s=>{oldState(s);if(s==='thinking')ui.agent('research')};

/* ---- Pari ka chehra orb ke beech me ---- */
const face=Pari.make('button');face.id='face';face.setAttribute('aria-label','Pari se baat karein');face.hidden=store('pari')==='0';
const wrap=document.createElement('div');wrap.style.cssText='position:relative;width:100%;max-width:420px;margin:0 auto';
orb.before(wrap);wrap.append(orb,face);
face.onclick=()=>{face.state('listening');orb.onclick&&orb.onclick()};
new MutationObserver(()=>{const s=document.body.dataset.s;face.state(s==='listening'||s==='speaking'||s==='thinking'?s:'idle')}).observe(document.body,{attributes:true,attributeFilter:['data-s']});

/* ---- naye screens ---- */
let cloud=true;
function dashboard(){A()&&A().duaaDash()}
ui.dash=d=>{const max=Math.max(1,...d.week.map(w=>w[1]));
  X.sheet('Dashboard','<div class="big">'+new Date().toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'})+'</div>'+
  '<small>Bond Level '+d.level+' / 100 · '+d.stage+' · '+d.days+' din saath</small><progress max="100" value="'+d.level+'" style="width:100%;height:10px;accent-color:#3fb6ff"></progress>'+
  '<div class="item"><span>'+esc(d.weather||'Mausam abhi nahi mila')+'</span></div><div class="item"><span>'+esc(d.namaz||'Namaz ke waqt abhi nahi mile')+'</span></div>'+
  '<div class="item"><span>Yaad dihani: '+d.reminders+' · Yaadein: '+d.memory.length+'</span></div>'+
  '<small>Is hafte aap ki baatein</small><div class="bars">'+d.week.map(w=>'<span style="height:'+Math.round(w[1]/max*100)+'%" title="'+w[0]+': '+w[1]+'"></span>').join('')+'</div>'+
  '<small>Kaam</small>'+(d.tasks.length?d.tasks.slice(-8).reverse().map(t=>'<div class="item"><span>'+esc(t)+'</span></div>').join(''):'<div class="item"><span>Koi kaam nahi Sir.</span></div>'))};
function recalls(){A()&&A().duaaRecalls()}
ui.recalls=list=>X.sheet('Recalls','<small>'+list.length+' baatein mujhe yaad hain Sir</small>'+
  (list.length?list.slice().reverse().map(t=>'<div class="item"><span>'+esc(t)+'</span></div>').join(''):'<div class="item"><span>"Yaad rakho ..." bol kar koi baat yaad karwaein.</span></div>'));
ui.pair=code=>X.sheet('PC se jodein',code?'<div class="big">'+esc(code)+'</div><small>Laptop par "Marjan PC.html" kholein aur ye code 5 minute ke andar daalein. Phone par "Background me Marjan" ON rakhein.</small>':'<div class="item"><span>Code nahi bana. Internet check karein.</span></div>');
X.section('Pari G',[
  ['📊','Dashboard',dashboard],['🛰️','Radar',()=>Radar.open()],['🧠','Recalls',recalls],
  ['💻','PC se jodein',()=>A()&&A().duaaPair()],['📲','PC pe bhejo',()=>A()&&A().duaaToPc()],
  ['☁️','Cloud memory',()=>X.sheet('Cloud memory','<small>ON ho to baatein, yaadein aur kaam Supabase me save hote hain. Secret chat kabhi nahi jati.</small><button class="wide" id="cloudbtn">Cloud memory: '+(cloud?'ON':'OFF')+'</button><button class="wide" id="wipe">Cloud ka sara data mitayein</button>',
    {'#cloudbtn':()=>A()&&A().duaaCloud(!cloud),'#wipe':n=>{if(confirm('Cloud ka sara data mitayein? PC dobara jorna hoga.')){A()&&A().duaaForget();n.textContent='Mita diya'}}})],
  ['🙂','Chehra',()=>{face.hidden=!face.hidden;store('pari',face.hidden?'0':'1')}]]);
})();
