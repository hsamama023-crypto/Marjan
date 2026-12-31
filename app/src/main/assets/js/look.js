/* Look: pink theme, wallpaper */
const Look=(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
body[data-t=pink]{--cy:#ff6fbf;--gold:#ffd1ec;--line:rgba(255,111,191,.4);--hue:130deg;background:radial-gradient(70% 45% at 50% 25%,#4a0730,transparent),#12010b}
body.wall{background:linear-gradient(#01060dcc,#01060de6),var(--wall) center/cover fixed!important}
</style>`);
const b=Object.assign(document.createElement('button'),{ariaLabel:'Pink'});b.dataset.th='pink';b.style.color='#ff6fbf';
b.onclick=()=>{document.body.dataset.t='pink';try{localStorage.setItem('theme','"pink"')}catch(e){}};$('themes').append(b);
const wallpaper=()=>{const d=P('look.wallpaper');document.body.classList.toggle('wall',!!d);if(d)document.body.style.setProperty('--wall','url('+d+')')};
X.section('Look',[['👧','Bitmoji on/off',()=>window.BM&&BM.set(!BM.on)],['🖼️','Wallpaper',()=>X.sheet('Wallpaper','<button class="wide" id="a">Gallery se chunein</button><button class="wide" id="b">Wallpaper hatayein</button>',{'#a':()=>{P('look.pick');X.close()},'#b':()=>{P('look.remove');wallpaper();X.close()}})],
  ['✨','Popup anim',()=>{JV.enabled=!JV.enabled;try{localStorage.setItem('jv',JV.enabled?'1':'0')}catch(e){}if(!JV.enabled)JV.hide();X.sheet('App ke andar popup animation','<div class="big">'+(JV.enabled?'ON':'OFF')+'</div>')}]]);
try{JV.enabled=localStorage.getItem('jv')!=='0'}catch(e){}
wallpaper();
return{wallpaper}
})();
