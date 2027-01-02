/* Opening (apna design): samandar ki gehrai -> moonga ugta hai -> moti jama hote hain -> Pari par kholti hai. Har figure asli. */
(()=>{
const old=document.getElementById('boot');if(old)old.remove();
if(matchMedia('(prefers-reduced-motion:reduce)').matches)return;
document.head.insertAdjacentHTML('beforeend',`<style>
#mintro{position:fixed;inset:0;z-index:60;background:#0b0416;animation:none!important;transition:opacity .7s,clip-path .7s;clip-path:circle(150% at 50% 40%)}
#mintro canvas{width:100%;height:100%;display:block}
#mintro .pari{position:absolute;left:50%;top:39%;width:min(76vw,42vh);translate:-50% -50%;opacity:0;scale:.5;transition:opacity .6s,scale .8s cubic-bezier(.2,1.5,.4,1);filter:hue-rotate(calc(var(--role,125deg) - 125deg))}
#mintro .pari.in{opacity:1;scale:1}
#mintro p{position:absolute;left:18px;right:18px;top:64%;margin:0;text-align:center;color:#fff3e6;font:600 19px/1.4 Outfit,system-ui,sans-serif;text-shadow:0 0 16px #ff5c7a}
#mintro p span{animation:word .35s both}@keyframes word{from{opacity:0;filter:blur(8px)}}
#mintro.out{opacity:0;clip-path:circle(0% at 50% 40%);pointer-events:none}
</style>`);
document.body.insertAdjacentHTML('beforeend','<div id="mintro" role="img" aria-label="Marjan jaag rahi hai"><canvas></canvas><p></p></div>');
const el=document.getElementById('mintro'),cv=el.firstChild,cap=el.lastChild,g=cv.getContext('2d');
const face=Pari.make();face.state('sleep');el.insertBefore(face,cap);
const txt=id=>(document.getElementById(id)||{}).textContent||'';
const info=()=>window.marjanInfo||null;
let W,H,D,start,done=false,line=0,mute,stage=0;
const end=()=>{if(done)return;done=true;el.classList.add('out');setTimeout(()=>el.remove(),750)};
el.onclick=end;window.skipIntro=()=>{done=true;el.remove()};
const clamp=v=>Math.max(0,Math.min(1,v)),at=(t,a,len)=>clamp((t-a)/len),ease=v=>1-Math.pow(1-clamp(v),3);
const say=s=>{cap.replaceChildren(...s.split(' ').map((w,i)=>{const n=document.createElement('span');n.textContent=w+' ';n.style.animationDelay=i*.13+'s';return n}));
  if(start&&performance.now()-start>4000){face.state('speaking');clearTimeout(mute);mute=setTimeout(()=>face.state('listening'),s.split(' ').length*230)}};
const lines=[[.6,()=>'Gehrai me kuch jaag raha hai...'],[4.6,()=>(txt('greet')||'Assalam o Alaikum')+' '+((info()&&info().name)||'')+' Sir.'],[6.8,()=>'Aaj '+(txt('nt')||0)+' kaam aur '+(txt('nr')||0)+' yaad dihani hain.']];
const text=(s,x,y,size,color,weight=400,align='center')=>{g.fillStyle=color;g.font=weight+' '+size*D+'px Outfit,system-ui,sans-serif';g.textAlign=align;g.textBaseline='middle';g.fillText(s,x,y)};
/* moonge ki shaakh, grow 0..1 */
function branch(x,y,len,angle,depth,grow,t,seed){
  if(grow<=0||depth<=0)return;
  const part=Math.min(1,grow*2.2),sway=Math.sin(t*1.3+seed)*.04,a=angle+sway,x2=x+Math.cos(a)*len*part,y2=y+Math.sin(a)*len*part;
  g.lineWidth=depth*1.5*D;g.beginPath();g.moveTo(x,y);g.quadraticCurveTo((x+x2)/2+Math.sin(seed)*len*.15,(y+y2)/2,x2,y2);g.stroke();
  if(depth===1){g.fillStyle='#ffd59a';g.beginPath();g.arc(x2,y2,2*D,0,7);g.fill();return}
  if(part<1)return;
  branch(x2,y2,len*.76,a-.42-.12*Math.sin(seed*3),depth-1,grow-.14,t,seed*1.7+1);
  branch(x2,y2,len*.72,a+.4+.12*Math.cos(seed*5),depth-1,grow-.18,t,seed*2.3+2);
}
function frame(now){
  if(done&&!el.isConnected)return;
  if(!start)start=now;const t=(now-start)/1000;
  D=Math.min(2,devicePixelRatio||1);W=Math.round(innerWidth*D);H=Math.round(innerHeight*D);if(cv.width!==W||cv.height!==H){cv.width=W;cv.height=H}
  while(line<lines.length&&t>=lines[line][0]){say(lines[line][1]());line++}
  const cx=W/2,cy=H*.39;
  const bg=g.createRadialGradient(cx,cy,0,cx,cy,H*.8);bg.addColorStop(0,'rgba('+(40+60*at(t,3,1))+',14,60,1)');bg.addColorStop(1,'#07020f');g.fillStyle=bg;g.fillRect(0,0,W,H);
  /* bulbule */
  for(let i=0;i<46;i++){const x=(i*.6180339%1)*W+Math.sin(t+i)*6*D,y=H-((t*(.05+(i%5)*.018)+i*.377)%1)*H;g.globalAlpha=.12+.3*((i%4)/4);g.strokeStyle='#ffd8e0';g.lineWidth=D;g.beginPath();g.arc(x,y,(1.5+i%4)*D,0,7);g.stroke()}
  g.globalAlpha=1;g.lineCap='round';
  g.strokeStyle='#ff5c7a';g.shadowColor='#ff5c7a';g.shadowBlur=10*D;
  const grow=at(t,.2,3.4),len=H*.085;
  branch(W*.1,H,len,-1.35,6,grow,t,1.3);branch(W*.9,H,len,-1.8,6,grow-.08,t,4.1);branch(W*.34,H+len*.5,len*.75,-1.7,5,grow-.2,t,2.2);branch(W*.68,H+len*.5,len*.7,-1.45,5,grow-.26,t,5.6);
  g.shadowBlur=0;
  /* moti ghoom kar markaz me jama */
  const gather=ease(at(t,1.4,2.6));
  if(t<4.4)for(let i=0;i<70;i++){const a=i*2.4+t*(1.2+gather*2),r=(1-gather)*Math.max(W,H)*(.25+(i%7)*.06)+(i%5)*3*D;
    g.globalAlpha=at(t,1.2+(i%10)*.08,.5);g.fillStyle=i%3?'#fff3e6':'#ffd59a';g.beginPath();g.arc(cx+Math.cos(a)*r,cy+Math.sin(a)*r,(1.5+i%3)*D,0,7);g.fill()}
  g.globalAlpha=1;
  /* lehrein: jab Pari aati hai */
  for(let i=0;i<3;i++){const k=at(t,3.9+i*.3,1.6);if(k>0&&k<1){g.strokeStyle='rgba(255,213,154,'+(1-k)+')';g.lineWidth=2*D;g.beginPath();g.arc(cx,cy,ease(k)*W*.75,0,7);g.stroke()}}
  if(t>3.9&&stage<1){stage=1;face.classList.add('in')}
  if(t>4.4&&stage<2){stage=2;face.state('listening')}
  text('M A R J A N',cx,H*.1,15,'rgba(255,243,230,'+at(t,4.2,.8)+')',600);
  if(t>1&&t<3.2)text('Skip karne ke liye screen dabayein',cx,H*.9,11,'rgba(255,216,224,.6)');
  /* asli halat: har moti tab jalta hai jab cheez waqai on ho */
  const i=info(),checks=i?[['AI key',i.ai],['Cloud',i.cloud],['Background',i.bg]]:[['Intezar',null]];
  if(t>5){g.fillStyle='rgba(11,4,22,'+.82*at(t,5,.4)+')';g.beginPath();g.roundRect?g.roundRect(W*.06,H*.72,W*.88,H*.095,18*D):g.rect(W*.06,H*.72,W*.88,H*.095);g.fill()}
  checks.forEach(([name,ok],n)=>{const k=at(t,5+n*.45,.4),x=cx+(n-(checks.length-1)/2)*W*.29,y=H*.755;if(!k)return;
    g.globalAlpha=k;g.beginPath();g.arc(x,y,9*D*ease(k),0,7);g.fillStyle=ok?'#fff3e6':'#3a2540';g.shadowColor=ok?'#ffd59a':'transparent';g.shadowBlur=ok?18*D:0;g.fill();g.shadowBlur=0;
    if(!ok){g.strokeStyle='#ffb36b';g.lineWidth=1.5*D;g.stroke()}
    text(name+(ok===false?' band':''),x,y+24*D,11,ok===false?'#ffb36b':'#ffd8e0',500);g.globalAlpha=1});
  if(t>9.6)end();
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);
})();
