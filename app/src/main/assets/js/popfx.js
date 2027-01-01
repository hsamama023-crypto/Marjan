/* Background popup ka gola: opening jaisa (reactor phootta hai, jawab par energy gola) */
(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#po{position:fixed;left:50%;translate:-50% 0;bottom:52px;width:244px;height:244px;z-index:20;pointer-events:none}
#jx{left:auto!important;translate:none!important;right:calc(50% - 122px);bottom:240px!important;width:34px!important;height:34px!important;font-size:14px!important;background:rgba(4,14,28,.92)!important;border:1px solid #3fb6ff!important;box-shadow:0 0 12px rgba(63,182,255,.6)}
#js{border:1px solid rgba(95,216,255,.75);background:linear-gradient(180deg,rgba(10,32,58,.95),rgba(3,10,22,.95))!important;box-shadow:0 0 18px rgba(63,182,255,.55),inset 0 0 14px rgba(63,182,255,.18)}
#js:not(:empty){animation:jsIn .35s cubic-bezier(.2,1.4,.4,1)}
@keyframes jsIn{from{opacity:0;transform:translateY(16px) scale(.94)}}
.port{position:fixed;bottom:38px;width:150px;height:150px;z-index:0;pointer-events:none;border-radius:50%;background:radial-gradient(circle,rgba(40,150,255,.55),rgba(40,150,255,.18) 45%,transparent 70%);animation:port 2.4s ease-in-out infinite}
@keyframes port{50%{transform:scale(1.15);opacity:.65}}
/* text na ho to bitmoji screen ke bilkul neeche se lage, hawa me kate hue na lagein */
html body #mj,html body #us{transition:bottom .3s}
body:has(#js:empty) #mj,body:has(#js:empty) #us{bottom:0!important}
</style>`);
const cv=document.createElement('canvas');cv.id='po';cv.width=cv.height=460;document.body.append(cv);
document.body.insertAdjacentHTML('afterbegin','<div class="port" style="left:-52px"></div><div class="port" style="right:-52px"></div>');
const x=cv.getContext('2d'),still=matchMedia('(prefers-reduced-motion:reduce)').matches;
let born=performance.now(),mix=0,e=.2,spin=0,last=born;
window.popWake=()=>born=performance.now();
const clamp=v=>Math.max(0,Math.min(1,v)),back=v=>{v=clamp(v)-1;return 1+v*v*(2.7*v+1.7)};
/* awaaz ki lehrein aur bahar ghoomte HUD chhalle */
function ring(t,e,mix,a){
  if(a<=0)return;const TAU=Math.PI*2;x.save();x.globalCompositeOperation='lighter';x.lineCap='round';x.lineWidth=3.2;
  for(let i=0;i<72;i++){const n=Math.abs(Math.sin(i*.7+t*5)*Math.sin(i*.23-t*3.1)),len=4+n*(9+30*e*(.4+mix)),an=i/72*TAU,c=Math.cos(an),s=Math.sin(an),r=146;
    x.strokeStyle=i%9?'#3fb6ff':'#eaffff';x.globalAlpha=a*(.45+.55*n);x.beginPath();x.moveTo(230+c*r,230+s*r);x.lineTo(230+c*(r+len),230+s*(r+len));x.stroke()}
  for(let i=0;i<3;i++)FX.arc(x,230,230,190,3,'#5fd8ff',.85*a,t*.7+i*TAU/3,TAU*.17);
  x.setLineDash([2,9]);FX.arc(x,230,230,200,7,'#8ff0ff',.5*a,-t*.25);x.setLineDash([]);
  x.restore();x.globalAlpha=1;
}
/* poonch wale sitare */
function comets(t,e,a){
  if(a<=0)return;x.save();x.globalCompositeOperation='lighter';
  for(let k=0;k<4;k++){const d=k%2?-1:1,an=t*(1.1+k*.25+e)*d+k*1.6,r=140+k*14+6*Math.sin(t*2+k);
    for(let j=0;j<14;j++){const q=an-d*j*.055;x.globalAlpha=a*(1-j/14);x.fillStyle=j?'#5fd8ff':'#fff';x.beginPath();x.arc(230+Math.cos(q)*r,230+Math.sin(q)*r,4.2*(1-j/17),0,7);x.fill()}}
  x.restore();x.globalAlpha=1;
}
function draw(now){
  const dt=Math.min(50,now-last)/1000;last=now;const age=still?9:(now-born)/1000,t=now/1000,m=document.body.dataset.s||'listening';
  mix+=((m==='speaking'||m==='thinking'?1:0)-mix)*.09;e+=((m==='speaking'?.6+.4*Math.abs(Math.sin(t*9)):m==='thinking'?.35:.5)-e)*.12;
  const burst=clamp(1-(age-.5)/.9),grow=Math.max(.001,back(age/.6)),flash=clamp(1-Math.abs(age-.55)/.3);
  spin+=dt*(1+burst*5+e);
  x.clearRect(0,0,460,460);
  /* halka gehra gola, taake safed screen par bhi dikhe */
  const dark=x.createRadialGradient(230,230,0,230,230,225);dark.addColorStop(0,'rgba(2,8,18,.92)');dark.addColorStop(.6,'rgba(2,8,18,.82)');dark.addColorStop(1,'rgba(2,8,18,0)');
  x.globalAlpha=clamp(age/.25);x.fillStyle=dark;x.fillRect(0,0,460,460);x.globalAlpha=1;
  FX.streaks(x,230,230,230,t,burst);
  ring(t,e,mix,clamp((age-.35)/.6));
  FX.reactor(x,230,230,118*grow*(1+flash*.15),spin,Math.max(flash,.8+.2*Math.sin(t*3)),1-mix);
  FX.plasma(x,230,230,104*grow,t*(m==='thinking'?1.8:1),e,mix);
  comets(t,e,clamp((age-.6)/.6));
  if(flash>0)FX.glow(x,230,230,225,'235,250,255',flash*.85);
  /* lehar bahar nikalti hai */
  const w=clamp((age-.5)/.8);if(w>0&&w<1){FX.arc(x,230,230,60+165*w,6*(1-w),'#eaffff',1-w);x.globalAlpha=1}
  x.globalCompositeOperation='destination-in';const fade=x.createRadialGradient(230,230,170,230,230,230);fade.addColorStop(0,'#000');fade.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=fade;x.fillRect(0,0,460,460);x.globalCompositeOperation='source-over';
  requestAnimationFrame(draw);
}
requestAnimationFrame(draw);
})();
