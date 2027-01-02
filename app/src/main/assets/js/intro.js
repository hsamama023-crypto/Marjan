/* Opening: reactor jaagta hai -> roshni ki raftar -> safed chamak -> command room me Pari jaagti hai. Har figure asli. */
(()=>{
const old=document.getElementById('boot');if(old)old.remove();
if(matchMedia('(prefers-reduced-motion:reduce)').matches)return;
document.head.insertAdjacentHTML('beforeend',`<style>
#mintro{position:fixed;inset:0;z-index:60;background:#02060c;animation:none!important;transition:opacity .7s,transform .7s}
#mintro canvas{width:100%;height:100%;display:block}
#mintro .pari{position:absolute;left:50%;top:38%;width:min(40vw,28vh);translate:-50% -50%;opacity:0;transition:opacity .6s;filter:hue-rotate(var(--role,125deg))}
#mintro p{position:absolute;left:16px;right:16px;bottom:9%;margin:0;text-align:center;color:#fff;font:600 18px Outfit,system-ui,sans-serif;text-shadow:0 2px 12px #000,0 0 14px #2f9dff}
#mintro p span{animation:word .3s both}@keyframes word{from{opacity:0;filter:blur(6px)}}
#mintro.out{opacity:0;transform:scale(1.15);pointer-events:none}
</style>`);
document.body.insertAdjacentHTML('beforeend','<div id="mintro" role="img" aria-label="Marjan shuru ho rahi hai"><canvas></canvas><p></p></div>');
const el=document.getElementById('mintro'),cv=el.firstChild,cap=el.lastChild,g=cv.getContext('2d');
const face=Pari.make();face.state('sleep');el.insertBefore(face,cap);
const txt=id=>(document.getElementById(id)||{}).textContent||'';
const info=()=>window.marjanInfo||null;
let W,H,D,start,done=false,line=0,mute;
const end=()=>{if(done)return;done=true;el.classList.add('out');setTimeout(()=>el.remove(),750)};
el.onclick=end;window.skipIntro=()=>{done=true;el.remove()};
const clamp=v=>Math.max(0,Math.min(1,v)),at=(t,a,len)=>clamp((t-a)/len),ease=v=>1-Math.pow(1-clamp(v),3);
const say=s=>{cap.replaceChildren(...s.split(' ').map((w,i)=>{const n=document.createElement('span');n.textContent=w+' ';n.style.animationDelay=i*.14+'s';return n}));
  if(s&&start&&performance.now()-start>5000){face.state('speaking');clearTimeout(mute);mute=setTimeout(()=>face.state('listening'),s.split(' ').length*240)}};
const lines=[[.5,()=>'Wake up Marjan.'],[3,()=>''],[5.8,()=>(txt('greet')||'Assalam o Alaikum')+' '+((info()&&info().name)||'')+' Sir.'],[7.6,()=>'Aaj '+(txt('nt')||0)+' kaam aur '+(txt('nr')||0)+' yaad dihani hain.']];
const text=(s,x,y,size,color,weight=400)=>{g.fillStyle=color;g.font=weight+' '+size*D+'px Outfit,system-ui,sans-serif';g.textAlign='center';g.textBaseline='middle';g.fillText(s,x,y)};
/* tirchhi (curved) screen */
function screen(x1,x2,top1,top2,bot1,bot2,k,value,name){if(k<=0)return;g.save();g.globalAlpha=k;
  g.translate((1-ease(k))*(x1<W/2?-1:1)*W*.25,0);
  g.beginPath();g.moveTo(x1,top1);g.lineTo(x2,top2);g.lineTo(x2,bot2);g.lineTo(x1,bot1);g.closePath();
  const fill=g.createLinearGradient(x1,top1,x2,bot2);fill.addColorStop(0,'rgba(60,170,255,.34)');fill.addColorStop(1,'rgba(20,70,130,.14)');g.fillStyle=fill;g.fill();
  g.shadowColor='#4fc4ff';g.shadowBlur=16*D;g.strokeStyle='#8fdcff';g.lineWidth=1.3*D;g.stroke();g.shadowBlur=0;
  const cx=(x1+x2)/2,y=Math.max(top1,top2),h=Math.min(bot1,bot2)-y;g.clip();
  text(value,cx,y+h*.4,24,'#fff',300);text(name,cx,y+h*.62,10,'#a9dcff');
  g.globalAlpha=.5*k;g.fillStyle='#bfeaff';g.fillRect(Math.min(x1,x2),y+((performance.now()/14)%h),Math.abs(x2-x1),1*D);
  g.restore();g.globalAlpha=1}
/* asli halat: app ne jo bataya wahi */
const checks=()=>{const i=info();return i?[['AI key',i.ai],['Cloud memory',i.cloud],['Background me Marjan',i.bg]]:[['App se jawab ka intezar',null]]};
function room(t){
  const k=ease(at(t,5,1.4)),cx=W/2,hz=H*.6;
  const bg=g.createLinearGradient(0,0,0,H);bg.addColorStop(0,'#02060d');bg.addColorStop(.58,'#0a2440');bg.addColorStop(.62,'#123a60');bg.addColorStop(1,'#01040a');g.fillStyle=bg;g.fillRect(0,0,W,H);
  g.save();g.translate(cx,H*.5);g.scale(1.18-.18*k,1.18-.18*k);g.translate(-cx,-H*.5);
  /* chhat ke gol rails */
  for(let i=0;i<3;i++){g.globalAlpha=.75-i*.22;g.strokeStyle='#cfeeff';g.lineWidth=(4-i)*D;g.shadowColor='#4fc4ff';g.shadowBlur=18*D;g.beginPath();g.ellipse(cx,H*(.07-i*.035),W*(.62+i*.16),H*(.13+i*.015),0,.12,Math.PI-.12);g.stroke()}
  g.shadowBlur=0;
  /* door shehar ki roshni */
  for(let i=0;i<140;i++){const x=(i*.6180339%1)*W,y=hz-(i*.377%1)*H*.035;g.globalAlpha=.25+.6*Math.abs(Math.sin(t*2+i));g.fillStyle=i%9?'#9fd8ff':'#ffd08a';g.fillRect(x,y,2*D,2*D)}
  g.globalAlpha=1;
  /* farsh ki lakeerein */
  g.strokeStyle='rgba(120,200,255,.2)';g.lineWidth=1*D;for(let i=-6;i<=6;i++){g.beginPath();g.moveTo(cx+i*W*.035,hz);g.lineTo(cx+i*W*.24,H);g.stroke()}
  const T=H*.17,B=H*.56,lit=i=>at(t,5.5+i*.22,.6);
  screen(W*.02,W*.19,T,T+H*.04,B,B-H*.03,lit(0),txt('nt')||'0','kaam');
  screen(W*.21,W*.31,T+H*.045,T+H*.065,B-H*.04,B-H*.055,lit(2),txt('no')||'0','order');
  screen(W*.98,W*.81,T,T+H*.04,B,B-H*.03,lit(1),txt('nr')||'0','yaad dihani');
  screen(W*.79,W*.69,T+H*.045,T+H*.065,B-H*.04,B-H*.055,lit(3),txt('temp')||'--','mausam');
  /* mez */
  g.fillStyle='#040b14';g.beginPath();g.moveTo(W*.18,H*.62);g.lineTo(W*.82,H*.62);g.lineTo(W*.96,H*.71);g.lineTo(W*.04,H*.71);g.closePath();g.fill();
  g.strokeStyle='#8fdcff';g.shadowColor='#4fc4ff';g.shadowBlur=20*D;g.lineWidth=2*D;g.beginPath();g.moveTo(W*.24,H*.635);g.lineTo(W*.76,H*.635);g.stroke();g.shadowBlur=0;
  FX.glow(g,cx,H*.62,W*.4,'60,160,255',.28*k);
  checks().forEach(([name,ok],i)=>{g.globalAlpha=at(t,6+i*.5,.3);text((ok===null?'… ':ok?'✓ ':'✗ ')+name,cx,H*(.745+i*.032),13,ok===false?'#ffb36b':ok?'#5dffb0':'#9fd4ff',500)});g.globalAlpha=1;
  const d=new Date();text('M A R J A N',cx,H*.105,14,'#dff4ff',500);text(d.toLocaleTimeString([],{hour:'numeric',minute:'2-digit'}),cx,H*.135,11,'#9fd4ff');
  g.restore();
}
let woke=false;
function frame(now){
  if(done&&!el.isConnected)return;
  if(!start)start=now;const t=(now-start)/1000;
  D=Math.min(2,devicePixelRatio||1);W=Math.round(innerWidth*D);H=Math.round(innerHeight*D);if(cv.width!==W||cv.height!==H){cv.width=W;cv.height=H}
  while(line<lines.length&&t>=lines[line][0]){say(lines[line][1]());line++}
  const cx=W/2,cy=H*.45,R=Math.min(W,H)*.17;
  g.fillStyle='#02060c';g.fillRect(0,0,W,H);
  if(t<5){
    const lit=at(t,2.1,.9),zoom=Math.pow(at(t,3.7,1.25),3);
    FX.glow(g,cx,cy,Math.hypot(W,H)*.6,'80,150,200',.1+.25*lit);
    FX.streaks(g,cx,cy,Math.hypot(W,H)*.55,t,at(t,3,.5));
    FX.reactor(g,cx,cy,R*(.85+.15*ease(at(t,0,.8))+zoom*6),t+Math.pow(at(t,2.5,2.5),2)*4,lit,ease(at(t,0,.6)));
    if(t<2.6)text('Skip karne ke liye screen dabayein',cx,H*.72,11,'rgba(160,210,255,'+(.5+.4*Math.sin(t*5))+')');
  }else{room(t);face.style.opacity=1;if(t>5.6&&!woke){woke=true;face.state('listening')}}
  /* safed chamak */
  const flash=t<5?at(t,4.55,.45):1-at(t,5,.8);if(flash>0){g.fillStyle='rgba(240,250,255,'+flash+')';g.fillRect(0,0,W,H)}
  face.style.visibility=flash>.5?'hidden':'visible';
  if(t>10.2)end();
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);
})();
