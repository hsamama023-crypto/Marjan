/* Settings par PIN lock. PIN phone me hi (hash) rehta hai. */
(()=>{
const panel=document.getElementById('panel'),gear=document.getElementById('gear');
const open=()=>{X.close();panel.hidden=false;label()};
const field=(id,hint)=>'<input id="'+id+'" type="password" inputmode="numeric" maxlength="8" autocomplete="off" placeholder="'+hint+'">';
const note=t=>{const n=X.q('#msg');if(n)n.textContent=t};
const btn=document.createElement('button');document.getElementById('close').before(btn);
const label=()=>btn.textContent=P('pin.has')?'Settings lock badlein / hatayein':'Settings par lock lagayein';
function create(){X.sheet('Naya PIN',field('a','4 se 8 hindse')+field('b','Dobara likhein')+'<small id="msg"></small><button class="wide" id="ok">Lock lagayein</button>'+(P('pin.has')?'<button class="wide" id="off">Lock hatayein</button>':'<button class="wide" id="skip">Abhi nahi</button>'),{
  '#ok':()=>{const a=X.val('#a');if(!/^\d{4,8}$/.test(a))return note('PIN 4 se 8 hindson ka hona chahye');if(a!==X.val('#b'))return note('Dono PIN ek jaise nahi');P('pin.set',{pin:a});open()},
  '#off':()=>{P('pin.set',{pin:''});open()},'#skip':open})}
function ask(){panel.hidden=true;X.sheet('Settings locked',field('a','PIN')+'<small id="msg"></small><button class="wide" id="ok">Kholein</button><button class="wide" id="forgot">PIN bhool gaye?</button>',{
  '#ok':()=>{const r=P('pin.check',{pin:X.val('#a')});if(r==='ok')open();else{X.q('#a').value='';note(r||'Ghalat PIN')}},
  '#forgot':()=>P('pin.forgot')});X.q('#a').focus()}
gear.onclick=()=>{if(!window.Pro)return open();P('pin.has')?ask():create()};
btn.onclick=()=>{panel.hidden=true;create()};
/* der tak bahar rahein to settings band */
let left=0;document.addEventListener('visibilitychange',()=>{if(document.hidden)left=Date.now();else if(left&&Date.now()-left>60000&&P('pin.has'))panel.hidden=true});
window.Lock={reset(msg){if(msg){note(msg);return}create()}};
})();
