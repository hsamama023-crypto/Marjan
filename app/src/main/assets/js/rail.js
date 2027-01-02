/* Baen taraf 4 button: Memory, Skills, Character, Settings. Kirdar ka rang orb par. */
(()=>{
const $=id=>document.getElementById(id),A=()=>window.Android,esc=X.esc;
document.head.insertAdjacentHTML('beforeend',`<style>
#rail{position:fixed;left:6px;top:36%;z-index:3;display:flex;flex-direction:column;gap:10px;transition:opacity .25s,transform .25s}
#rail.away{opacity:0;transform:translateX(-70px);pointer-events:none}
#rail button{animation:none!important;width:52px;height:52px;padding:0;margin:0;border-radius:16px;clip-path:none;display:grid;place-content:center;justify-items:center;gap:2px;background:rgba(3,14,26,.82);border:1px solid #1d4a6b;color:#cfefff;font-size:8.5px;letter-spacing:0;box-shadow:none}
#rail svg{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:1.6;stroke-linecap:round}
#core .pari{filter:hue-rotate(-125deg)}
#core{filter:hue-rotate(var(--role,0deg));transition:filter .6s}
</style>`);
const icon=d=>'<svg viewBox="0 0 24 24" aria-hidden="true"><path d="'+d+'"/></svg>';
const rail=document.createElement('nav');rail.id='rail';rail.setAttribute('aria-label','Marjan');
const items=[['MEMORY','M6 3h12v18l-6-4-6 4z',()=>A()&&A().memoryList()],
 ['SKILLS','M13 3L4 14h6l-1 7 9-11h-6z',skills],
 ['CHARACTER','M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0',()=>A()&&A().roleList()],
 ['SETTINGS','M4 7h10M18 7h2M4 17h2M10 17h10M16 5v4M8 15v4',()=>{X.close();$('gear').click()}]];
for(const[name,d,fn]of items){const b=document.createElement('button');b.innerHTML=icon(d)+'<span>'+name+'</span>';b.setAttribute('aria-label',name);b.onclick=fn;rail.append(b)}
document.body.append(rail);
addEventListener('scroll',()=>rail.classList.toggle('away',scrollY>160),{passive:true});
const hue=h=>document.documentElement.style.setProperty('--role',h+'deg');
ui.role=hue;

ui.memories=(list,level)=>{X.sheet('Memory','<small>Bond Level '+level+' · '+list.length+' yaadein. ✕ phone se mitata hai; cloud copy Pari G me Cloud memory se mitti hai.</small><input id="newmem" placeholder="Nayi baat yaad karwaein"><button class="wide" id="addmem">Yaad rakho</button>'+
  (list.length?list.map((t,i)=>'<div class="item"><span>'+esc(t)+'</span><button data-m="'+i+'" aria-label="Mitayein">✕</button></div>').reverse().join(''):'<div class="item"><span>Abhi koi yaad nahi Sir.</span></div>'),
  {'#addmem':()=>{const v=X.val('#newmem');if(v&&A()){A().send('yaad rakho '+v);setTimeout(()=>A().memoryList(),300)}},
   '[data-m]':n=>{if(confirm('Ye baat mitayein?')){A()&&A().memoryDel(+n.dataset.m)}}})};
ui.roles=(list,current)=>X.sheet('Character',list.map(r=>'<button class="wide" data-r="'+r.id+'" aria-pressed="'+(r.id===current)+'" style="filter:hue-rotate('+r.hue+'deg)'+(r.id===current?';outline:2px solid #fff':';opacity:.75')+'">'+esc(r.name)+'</button>').join(''),
  {'[data-r]':n=>{X.close();A()&&A().roleSet(n.dataset.r)}});
function skills(){
  const ask=(id,make)=>()=>{const v=X.val(id);if(v&&A()){X.close();A().send(make(v))}};
  X.sheet('Skills','<small>Yaad rakhna</small><input id="s1" placeholder="Masalan: mujhe chai pasand hai"><button class="wide" id="b1">Yaad rakho</button>'+
   '<small>Reminder</small><input id="s2" placeholder="Masalan: kal 9 baje dawai leni hai"><button class="wide" id="b2">Yaad dilana</button>'+
   '<small>Search</small><input id="s3" placeholder="Kya dhoondna hai?"><button class="wide" id="b3">Dhoondo</button>'+
   '<small>Schedule</small><button class="wide" id="b4">Aaj ka schedule dekhein</button>',
   {'#b1':ask('#s1',v=>'yaad rakho '+v),'#b2':ask('#s2',v=>v+' yaad dilana'),'#b3':ask('#s3',v=>v+' ke bare me taza khabar batao'),'#b4':()=>A()&&A().duaaDash()})}

/* Settings me namaz ke waqt apni marzi ke */
const names=['Fajr','Zuhr','Asr','Maghrib','Isha'];
const box=document.createElement('div');
box.innerHTML='<label>Namaz ke waqt (khali = internet wale)</label>'+names.map((n,i)=>'<label for="nz'+i+'">'+n+'</label><input id="nz'+i+'" type="time">').join('')+'<button id="nzsave">Namaz ke waqt save karein</button>';
$('prof').after(box);
const saved=o=>names.forEach((n,i)=>$('nz'+i).value=o[i]||'');
ui.namazFix=saved;
$('nzsave').onclick=()=>{A()&&A().namazSet(JSON.stringify(names.map((n,i)=>$('nz'+i).value)))};
})();
