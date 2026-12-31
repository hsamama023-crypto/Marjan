/* Marjan aur user ka Bitmoji. App aur background popup dono me chalta hai. */
(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#mj{position:fixed;left:max(0px,calc(50% - 240px));bottom:118px;width:150px;height:175px;overflow:hidden;pointer-events:none;z-index:21;animation:none!important}
#mj img{position:absolute;left:0;bottom:0;width:100px;transform-origin:bottom left;transform:translate(0,46%) scale(.8);transition:transform .45s cubic-bezier(.3,1.5,.5,1)}
#mj.peek img{transform:translate(0,4%) scale(.85)}
body[data-s=listening] #mj img{transform:translate(0,12%) scale(.9)}
body[data-s=thinking] #mj img{transform:translate(0,4%) scale(.9)}
body[data-s=speaking] #mj img{transform:none;animation:mjin .55s cubic-bezier(.2,1.5,.4,1)}
@keyframes mjin{from{transform:translateX(-110%) scale(.6)}}
#mj div{position:absolute;left:58px;bottom:76px;width:56px;height:44px;opacity:0;scale:.3;transform-origin:bottom left;transition:.25s}
#mj svg{width:100%;height:100%;fill:#f4f6f8;stroke:#555f6b;stroke-width:2}
#mj .d{stroke:none;fill:#8b949e;animation:mjdot .9s infinite}
#mj .d:nth-of-type(3){animation-delay:.15s}#mj .d:nth-of-type(4){animation-delay:.3s}
@keyframes mjdot{40%{fill:#222}}
body[data-s=thinking] #mj div{opacity:1;scale:1}
@media(prefers-reduced-motion:reduce){#mj img,#mj .d{animation:none!important;transition:none}}
#mj img{filter:drop-shadow(1px 0 0 #fff) drop-shadow(-1px 0 0 #fff) drop-shadow(0 -1px 0 #fff) drop-shadow(0 4px 8px #000a)}#mj img{pointer-events:auto;cursor:pointer}
#mj.fun img{transform:scale(1.35)!important}
#mjsay{position:fixed;left:max(8px,calc(50% - 232px));bottom:272px;z-index:22;padding:8px 14px;border-radius:18px 18px 18px 4px;background:#fff;color:#c2185b;font:700 15px system-ui,sans-serif;pointer-events:none;animation:none!important}
#mjsay[hidden]{display:none}
#mj.r{left:auto!important;right:max(0px,calc(50% - 240px))}
#mj.r img{left:auto;right:0;transform-origin:bottom right}
#mj.r div{left:30px}
#mj.t{top:78px;bottom:auto!important}
body:not([data-s=speaking]):not([data-s=thinking]):not([data-s=listening]) #mj.t:not(.fun){transform:scaleY(-1)}
body[data-s=speaking] #mj.r:not(.fun) img{animation-name:mjinR}
@keyframes mjinR{from{transform:translateX(110%) scale(.6)}}
#mj.away img,#mj.away .h{translate:0 130%;transition:translate .4s}
#mj .h{position:absolute;bottom:-2px;width:26px;height:17px;left:4px;fill:#f7c7a8;stroke:#7a3b2a;stroke-width:1.3}
#mj .h+.h{left:72px}
#mj.r .h{left:auto;right:72px}#mj.r .h+.h{right:4px}
#mj.fun .h,body[data-s=speaking] #mj .h,body[data-s=thinking] #mj .h{display:none}

#us{position:fixed;right:max(0px,calc(50% - 240px));bottom:118px;width:150px;height:175px;overflow:hidden;pointer-events:none;z-index:21;animation:none!important}
#us img{position:absolute;right:0;bottom:0;width:112px;transform-origin:bottom right;transform:translateY(34%) scale(.85);transition:transform .45s cubic-bezier(.3,1.5,.5,1);filter:drop-shadow(1px 0 0 #fff) drop-shadow(-1px 0 0 #fff) drop-shadow(0 -1px 0 #fff) drop-shadow(0 4px 8px #000a)}
#us.l{right:auto;left:max(0px,calc(50% - 240px))}
#us.l img{right:auto;left:0;transform-origin:bottom left}
#us.t{top:78px;bottom:auto}
body:not([data-s=listening]) #us.t:not(.fun){transform:scaleY(-1)}
body[data-s=listening] #us img{transform:none}
@media(prefers-reduced-motion:reduce){#us img{transition:none}}

#us img{pointer-events:auto;cursor:pointer}
#us.fun img{transform:scale(1.3)!important}
#mj img,#us img{-webkit-user-select:none;user-select:none;-webkit-touch-callout:none;touch-action:manipulation}
#fxsay{position:fixed;left:50%;translate:-50% 0;bottom:296px;z-index:23;padding:9px 16px;border-radius:20px;background:#fff;color:#c2185b;font:700 15px system-ui,sans-serif;white-space:nowrap;pointer-events:none;animation:none!important}
#fxsay[hidden]{display:none}
#mj,#us{transition:opacity .25s,translate .25s,visibility .25s}
#mj.gone,#us.gone{opacity:0;translate:0 60px;visibility:hidden}
#mj.off,#us.off{display:none}
body:has(#xs:not([hidden]),#sheet:not([hidden]),#panel:not([hidden]),#pop:not([hidden]),#call:not([hidden])) #mj,
body:has(#xs:not([hidden]),#sheet:not([hidden]),#panel:not([hidden]),#pop:not([hidden]),#call:not([hidden])) #us{display:none}
body:has(#xs:not([hidden]),#sheet:not([hidden]),#panel:not([hidden]),#pop:not([hidden]),#call:not([hidden])) #fxsay,
body:has(#xs:not([hidden]),#sheet:not([hidden]),#panel:not([hidden]),#pop:not([hidden]),#call:not([hidden])) #mjsay{display:none}</style>`);
document.body.insertAdjacentHTML('beforeend',"<div id=\"mj\" aria-hidden=\"true\"><img alt=\"\" src=\"bitmoji/mj.webp\"><div><svg viewBox=\"0 0 56 44\"><path d=\"M15 32C5 33 1 22 10 18C7 8 19 3 26 8C31 0 45 3 45 11C55 12 56 27 46 29C44 37 33 38 28 33C24 37 17 37 15 32Z\"/><circle cx=\"7\" cy=\"39\" r=\"3.5\"/><circle class=\"d\" cx=\"19\" cy=\"20\" r=\"3\"/><circle class=\"d\" cx=\"28\" cy=\"20\" r=\"3\"/><circle class=\"d\" cx=\"37\" cy=\"20\" r=\"3\"/></svg></div></div><div id=\"mjsay\" role=\"status\" hidden></div><div id=\"us\" aria-hidden=\"true\"><img alt=\"\"></div><div id=\"fxsay\" role=\"status\" hidden></div>");
/* popup page me halat JV se aati hai */
if(!window.ui&&window.JV){const st=JV.state.bind(JV);JV.state=m=>{document.body.dataset.s=m;st(m)}}
})();
setInterval(()=>{const m=document.getElementById('mj');m.classList.add('peek');setTimeout(()=>m.classList.remove('peek'),1500)},6000);
(()=>{const e=document.querySelector('#mj img'),open=e.src,shut="bitmoji/mj_shut.webp",love="bitmoji/mj_love.webp";
[shut,love].forEach(s=>new Image().src=s);
const half="bitmoji/mj_half.webp";new Image().src=half;
let lid=0;window.mjShut=shut;window.mjLove=love;
const draw=()=>e.src=window.mjFun?window.mjFun:lid===2?shut:lid===1?half:document.body.dataset.s==='speaking'?love:open;
new MutationObserver(draw).observe(document.body,{attributeFilter:['data-s']});
const step=(v,ms)=>setTimeout(()=>{lid=v;draw()},ms);
setInterval(()=>{step(1,0);step(2,50);step(1,160);step(0,220)},3000);
if(!matchMedia('(prefers-reduced-motion:reduce)').matches){
e.animate({scale:['1 1','1.012 1.028']},{duration:1900,iterations:Infinity,direction:'alternate',easing:'ease-in-out'});
setInterval(()=>{if(document.body.dataset.s!=='speaking')return;const x=document.createElement('b');x.textContent='♥';
x.style.cssText='position:absolute;left:'+(70+Math.random()*30)+'px;bottom:70px;color:#ff4678;font-size:'+(12+Math.random()*8)+'px';e.parentNode.append(x);
x.animate({transform:['translateY(0) scale(.4)','translateY(-80px) scale(1.1)'],opacity:[1,0]},{duration:1300,easing:'ease-out'}).onfinish=()=>x.remove()},380)}})();
(()=>{const m=document.getElementById('mj'),e=m.querySelector('img'),say=document.getElementById('mjsay'),open=e.src,wink="bitmoji/mj_wink.webp";
new Image().src=wink;let n=0,timers=[];
const later=(f,ms)=>timers.push(setTimeout(f,ms)),face=v=>{window.mjFun=v;e.src=v||open};
const heart=()=>{const x=document.createElement('b');x.textContent='\u2665';x.style.cssText='position:absolute;left:'+(20+Math.random()*90)+'px;bottom:50px;color:#ff4678;font-size:'+(14+Math.random()*10)+'px;pointer-events:none';m.append(x);
x.animate({transform:['translateY(0) scale(.4)','translateY(-110px) scale(1.2)'],opacity:[1,0]},{duration:1200}).onfinish=()=>x.remove()};
const acts=[['Hehe! Pakar liya? \ud83d\ude1c',()=>{face(wink);later(()=>face(),900)}],
['Gudgudi hoti hai! \ud83d\ude02',()=>e.animate({rotate:['0deg','-9deg','9deg','-7deg','7deg','0deg']},{duration:800})],
['Jhaa! \ud83d\ude48',()=>{m.classList.remove('fun');later(()=>{m.classList.add('fun');face(wink);later(()=>face(),600)},700)}],
['Ye dil aap ke liye \u2764\ufe0f',()=>{for(let i=0;i<9;i++)later(heart,i*90)}],
['Uff, sharam aati hai \u263a\ufe0f',()=>{face(window.mjShut);e.animate({rotate:['0deg','-6deg','-6deg','0deg']},{duration:1800});later(()=>face(),1600)}],
['Yayyy! \ud83c\udf89',()=>e.animate({translate:['0 0','0 -45px','0 0','0 -25px','0 0']},{duration:900,easing:'ease-out'})],
['Gol gol ghoomi! \ud83d\udcab',()=>e.animate({scale:['1 1','-1 1','1 1','-1 1','1 1']},{duration:1100})],
['Aap bohot pyare ho \ud83e\udd70',()=>{face(window.mjLove);for(let i=0;i<6;i++)later(heart,i*150);later(()=>face(),2400)}]];
let taps=[];
e.addEventListener('click',()=>{timers.forEach(clearTimeout);timers=[];face();const[t,f]=acts[n++%acts.length];
m.classList.add('fun');say.textContent=t;
const now=Date.now();taps=taps.filter(x=>now-x<2500).concat(now);const angry=taps.length>=4;if(angry){say.textContent='Bas karo na! \ud83d\ude24';taps=[]}say.hidden=false;navigator.vibrate&&navigator.vibrate(angry?[60,40,60]:30);angry?e.animate({translate:['0','-8px','8px','-8px','8px','0']},{duration:500}):f();
later(()=>{m.classList.remove('fun');say.hidden=true;face()},2600)})})();
(()=>{const m=document.getElementById('mj'),say=document.getElementById('mjsay'),corners=[[],['r'],[],['r'],['t']];let n=0;
const place=()=>{const c=corners[n],r=c.includes('r'),t=c.includes('t');m.classList.toggle('r',r);m.classList.toggle('t',t);
Object.assign(say.style,{left:r?'auto':'',right:r?'8px':'',bottom:t?'auto':'',top:t?'262px':''})};
const move=()=>{n=(n+1)%5;place()};
setInterval(()=>{if(m.classList.contains('fun')||['speaking','thinking','listening'].includes(document.body.dataset.s))return;
m.classList.add('away');setTimeout(()=>{move();setTimeout(()=>m.classList.remove('away'),50)},450)},7000);
new MutationObserver(()=>{if(document.body.dataset.s==='thinking')move()}).observe(document.body,{attributeFilter:['data-s']})})();
(()=>{const us=document.getElementById('us'),e=us.firstChild,m=document.getElementById('mj'),open="bitmoji/us.webp",shut="bitmoji/us_shut.webp",love="bitmoji/us_love.webp";
[shut,love].forEach(s=>new Image().src=s);let closed=false;
window.usShut=shut;window.usLove=love;
const draw=()=>e.src=window.usFun?window.usFun:closed?shut:document.body.dataset.s==='listening'?love:open;
const place=()=>{us.classList.toggle('l',m.classList.contains('r'));us.classList.toggle('t',m.classList.contains('t'))};
new MutationObserver(()=>{draw();place()}).observe(document.body,{attributeFilter:['data-s']});
new MutationObserver(place).observe(m,{attributeFilter:['class']});
draw();place();
setInterval(()=>{closed=true;draw();setTimeout(()=>{closed=false;draw()},140)},3000);
if(!matchMedia('(prefers-reduced-motion:reduce)').matches)e.animate({scale:['1 1','1.012 1.028']},{duration:2100,iterations:Infinity,direction:'alternate',easing:'ease-in-out'})})();
(()=>{const $=i=>document.getElementById(i),mj=$('mj'),us=$('us'),a=mj.querySelector('img'),u=us.querySelector('img'),say=$('fxsay'),wink="bitmoji/us_wink.webp";
new Image().src=wink;
let timers=[],asleep=false,idle,hold,held=false,n=0,last=0;
const later=(f,ms)=>timers.push(setTimeout(f,ms));
const face=(m,w)=>{window.mjFun=m;window.usFun=w;if(m)a.src=m;if(w)u.src=w};
const reset=()=>{timers.forEach(clearTimeout);timers=[];face();say.hidden=true;mj.classList.remove('fun');us.classList.remove('fun');
document.querySelectorAll('.zz').forEach(z=>z.remove());
const s=document.body.dataset.s;document.body.dataset.s=s||'idle'};
const talk=(t,ms=2500)=>{say.textContent=t;say.hidden=false;later(reset,ms)};
const pop=(box,c='\u2665')=>{const x=document.createElement('b');x.textContent=c;x.style.cssText='position:absolute;left:'+(20+Math.random()*90)+'px;bottom:40px;color:#ff4678;font-size:'+(14+Math.random()*10)+'px';box.append(x);
x.animate({transform:['translateY(0) scale(.5)','translateY(-110px) scale(1.2)'],opacity:[1,0]},{duration:1300}).onfinish=()=>x.remove()};
const jump=e=>e.animate({translate:['0 0','0 -40px','0 0','0 -20px','0 0']},{duration:850});
const acts=[['Oye hoye! \ud83d\udd7a',()=>jump(u)],
['Chakkar aa gaya \ud83d\ude35',()=>u.animate({rotate:['0deg','360deg']},{duration:800})],
['Marjan, ye dil tumhara \u2764\ufe0f',()=>{face(undefined,window.usLove);for(let i=0;i<8;i++)later(()=>pop(us),i*120)}],
['Salute! \ud83e\udee1',()=>u.animate({rotate:['0deg','-12deg','-12deg','0deg']},{duration:1200})]];
const show=v=>{for(const x of[mj,us])x.classList.toggle('gone',!v);asleep=!v};
const wake=()=>{clearTimeout(idle);idle=setTimeout(sleep,40000);if(asleep)show(true);return false};
const sleep=()=>{const s=document.body.dataset.s;if(s&&s!=='idle')return wake();reset();show(false)};
u.addEventListener('click',()=>{reset();us.classList.add('fun');const[t,f]=acts[n++%acts.length];f();talk(t);navigator.vibrate&&navigator.vibrate(30)});
const duet=()=>{held=true;reset();mj.classList.add('fun');us.classList.add('fun');face(window.mjLove,window.usLove);for(let i=0;i<14;i++)later(()=>pop(i%2?mj:us),i*140);talk('Jodi salamat rahe \ud83d\udc9e',3200);navigator.vibrate&&navigator.vibrate([40,60,40])};
for(const e of[a,u]){e.draggable=false;e.addEventListener('pointerdown',()=>{held=false;hold=setTimeout(duet,600)});
for(const k of['pointerup','pointercancel','pointerleave'])e.addEventListener(k,()=>clearTimeout(hold));e.addEventListener('contextmenu',v=>v.preventDefault())}
addEventListener('pointerdown',v=>{if(wake())held=true},true);
addEventListener('click',v=>{if(held&&(v.target===a||v.target===u))v.stopPropagation();held=false},true);
addEventListener('devicemotion',v=>{const g=v.accelerationIncludingGravity;if(!g||Math.hypot(g.x,g.y,g.z)<24||Date.now()-last<3000)return;last=Date.now();wake();reset();mj.classList.add('fun');us.classList.add('fun');jump(a);jump(u);talk('Arre! Zalzala! \ud83d\ude32')});
new MutationObserver(()=>{if(document.body.dataset.s!=='idle')wake();else{clearTimeout(idle);idle=setTimeout(sleep,40000)}}).observe(document.body,{attributeFilter:['data-s']});
wake();
const hr=new Date().getHours();later(()=>talk(hr<12?'Subah bakhair \u2600\ufe0f':hr<17?'Dopahar mubarak \ud83c\udf3c':hr<21?'Shaam bakhair \ud83c\udf07':'Shab bakhair \ud83c\udf19',2800),1500)})();
window.BM={
  img:(width,cls,name)=>'<img class="'+(cls||'')+'" src="bitmoji/'+(name||'mj')+'.webp" width="'+width+'" alt="Marjan">',
  get on(){try{return localStorage.getItem('bitmoji')!=='off'}catch(e){return true}},
  set(v){try{localStorage.setItem('bitmoji',v?'on':'off')}catch(e){}for(const i of['mj','us'])document.getElementById(i).classList.toggle('off',!v)}
};
BM.set(BM.on);
dispatchEvent(new Event('av'));
