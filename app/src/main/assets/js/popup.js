/* Marjan popup: particle gola + jawab ke cards. App aur background dono me yahi. */
(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#jv{position:fixed;inset:0;z-index:20;background:radial-gradient(circle at 50% 35%,#062238,#01040a 75%);color:#d9f6ff;font:14px/1.45 system-ui,sans-serif;display:flex;flex-direction:column;padding:16px;gap:12px}
#jv[hidden]{display:none}
#jc{position:absolute;left:0;top:0;pointer-events:none;transition:transform .8s}
#jv.on #jc{transform:translate(32vw,38vh) scale(.28)}
#jg{flex:1;overflow:auto;display:grid;grid-template-columns:1fr 1fr;gap:10px;align-content:center;z-index:1;margin-top:44px}
.jp{border:1px solid var(--line,#35d6ff55);background:rgba(8,38,62,.75);padding:10px;animation:jin .6s backwards;transition:.4s;unicode-bidi:plaintext}
.jp b{display:inline-block;background:var(--cy,#35d6ff);color:#012;padding:0 6px;margin-bottom:6px;font-size:11px}
.jp.now{grid-column:1/-1;border-color:var(--cy,#35d6ff);box-shadow:0 0 22px var(--cy,#35d6ff);font-size:17px}
@keyframes jin{from{opacity:0;transform:scale(.6) translateY(30px)}}
#js{min-height:3em;text-align:center;font-size:16px;font-weight:600;margin-right:90px;z-index:1;unicode-bidi:plaintext}
#jx{position:absolute;top:10px;right:10px;z-index:2;min-height:44px;background:#0b3a55;color:#d9f6ff;border:1px solid #35d6ff;padding:0 14px}
@media (prefers-reduced-motion:reduce){.jp{animation:none}#jc{transition:none}}
</style>`);
document.body.insertAdjacentHTML('beforeend','<div id="jv" hidden><canvas id="jc" aria-hidden="true"></canvas><button id="jx">Band karein</button><div id="jg"></div><div id="js" aria-live="polite"></div></div>');
const v=document.getElementById('jv'),c=document.getElementById('jc'),x=c.getContext('2d'),g=document.getElementById('jg'),s=document.getElementById('js');
const still=matchMedia('(prefers-reduced-motion:reduce)').matches;
const pts=Array.from({length:700},(_,i)=>{const y=1-i/350,r=Math.sqrt(Math.max(0,1-y*y)),a=i*2.39996;return[Math.cos(a)*r,y,Math.sin(a)*r]});
let raf,timer,away,fast=1,t=0;
function draw(){const w=innerWidth,h=innerHeight;if(c.width!==w||c.height!==h){c.width=w;c.height=h}x.clearRect(0,0,w,h);const R=w*.28;t+=.006*fast;
  x.fillStyle=getComputedStyle(document.body).getPropertyValue('--cy').trim()||'#35d6ff';
  for(const [px,y,pz] of pts){const X=px*Math.cos(t)-pz*Math.sin(t),Z=px*Math.sin(t)+pz*Math.cos(t),k=1+Math.sin(t*6+y*6)*.04*fast;x.globalAlpha=.25+.75*(Z+1)/2;x.fillRect(w/2+X*R*k,h*.45+y*R*k,2,2)}
  if(!still&&!v.hidden)raf=requestAnimationFrame(draw)}
function show(){clearTimeout(away);if(!v.hidden)return;v.hidden=false;cancelAnimationFrame(raf);draw()}
function hide(){v.hidden=true;v.classList.remove('on');clearTimeout(timer);clearTimeout(away);cancelAnimationFrame(raf);g.replaceChildren();s.textContent=''}
function answer(text){show();clearTimeout(timer);v.classList.add('on');g.replaceChildren();
  const parts=(text.match(/[^.!?۔؟\n]+[.!?۔؟]*/g)||[text]).map(p=>p.trim()).filter(Boolean);let i=0;
  if(!parts.length)return;
  (function next(){g.querySelector('.now')?.classList.remove('now');const d=document.createElement('div'),b=document.createElement('b');d.className='jp now';b.textContent=i+1;d.append(b,document.createElement('br'),parts[i]);g.append(d);d.scrollIntoView({block:'nearest'});s.textContent=parts[i];
    const wait=Math.max(1800,parts[i].length*70);if(++i<parts.length)timer=setTimeout(next,wait)})()}
window.JV={enabled:true,hide,
  state(m){fast=m==='idle'?1:3;clearTimeout(away);
    if(m==='listening'){if(!this.enabled)return;if(!g.children.length)show();if(!v.hidden)s.textContent='Sun rahi hun...'}
    else if(m==='thinking'){if(!this.enabled)return;show();s.textContent='Soch rahi hun...'}
    else if(m==='idle'&&!v.hidden)away=setTimeout(hide,7000)},
  partial(t){if(!v.hidden)s.textContent=t},
  say(who,text){if(!this.enabled)return;if(who==='you'){g.replaceChildren();v.classList.remove('on');if(!v.hidden)s.textContent=text}else answer(text)}};
document.getElementById('jx').onclick=()=>{hide();window.PopupHost&&PopupHost.close()};
})();
