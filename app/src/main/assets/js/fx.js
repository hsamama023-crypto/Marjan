/* reactor gola, energy gola, roshni ki lakeerein */
window.FX=(()=>{
const TAU=Math.PI*2;
function arc(g,x,y,r,w,c,a,from=0,len=TAU){if(a<=0)return;g.globalAlpha=Math.min(1,a);g.strokeStyle=c;g.lineWidth=w;g.beginPath();g.arc(x,y,r,from,from+len);g.stroke()}
function glow(g,x,y,r,rgb,a){const gr=g.createRadialGradient(x,y,0,x,y,r);gr.addColorStop(0,'rgba('+rgb+','+a+')');gr.addColorStop(1,'rgba('+rgb+',0)');g.globalAlpha=1;g.fillStyle=gr;g.beginPath();g.arc(x,y,r,0,TAU);g.fill()}
/* lit: 0 = neela shaant, 1 = safed chamakta */
function reactor(g,x,y,R,t,lit,alpha=1){
  if(alpha<=0)return;const a=alpha,c=lit>.5?'#8ff0ff':'#2f9dff',seg=lit>.5?'#eaffff':'#37a8ff';
  g.save();g.globalCompositeOperation='lighter';
  glow(g,x,y,R*(1.7+lit),'70,190,255',(.2+lit*.45)*a);
  arc(g,x,y,R,R*.018,c,a);arc(g,x,y,R*1.05,R*.008,c,.5*a);
  g.shadowColor='#5fd8ff';g.shadowBlur=R*.12*(.4+lit);
  for(let i=0;i<10;i++)arc(g,x,y,R*.86,R*.13,seg,(.75+.25*lit)*a,i*TAU/10+t*(.35+lit*.5),TAU/10*.68);
  g.setLineDash([R*.025,R*.06]);arc(g,x,y,R*.69,R*.025,c,a,-t*.8);g.setLineDash([]);
  arc(g,x,y,R*.55,R*.075,c,a);arc(g,x,y,R*.44,R*.015,c,.6*a);
  const core=g.createRadialGradient(x,y,0,x,y,R*.32);core.addColorStop(0,lit>.5?'#ffffff':'#4fb4ff');core.addColorStop(.75,lit>.5?'#dffaff':'#2d86d6');core.addColorStop(1,'rgba(40,130,220,0)');
  g.globalAlpha=a;g.fillStyle=core;g.beginPath();g.arc(x,y,R*(.3+.015*Math.sin(t*6)),0,TAU);g.fill();
  g.restore();g.globalAlpha=1;
}
/* ghoomte, larazte roshni ke chhalle */
function plasma(g,x,y,R,t,e,alpha=1){
  if(alpha<=0)return;g.save();g.globalCompositeOperation='lighter';
  glow(g,x,y,R*1.9,'40,150,255',(.28+e*.25)*alpha);
  for(let k=0;k<11;k++){
    const tilt=k*1.71+t*(.5+k*.07)*(k%2?1:-1),squash=.28+.72*Math.abs(Math.sin(t*(.6+k*.05)+k*2.2)),cs=Math.cos(tilt),sn=Math.sin(tilt);
    g.beginPath();
    for(let i=0;i<=70;i++){const a=i/70*TAU,w=1+(.07+e*.16)*Math.sin(a*3+t*4+k)+(.04+e*.1)*Math.sin(a*6-t*6+k*3),px=Math.cos(a)*R*w,py=Math.sin(a)*R*w*squash,X=x+px*cs-py*sn,Y=y+px*sn+py*cs;i?g.lineTo(X,Y):g.moveTo(X,Y)}
    g.strokeStyle=k%4?'#3fb6ff':'#d9fbff';
    g.globalAlpha=.16*alpha;g.lineWidth=R*.09;g.stroke();g.globalAlpha=(.55+e*.35)*alpha;g.lineWidth=R*.014;g.stroke();
  }
  glow(g,x,y,R*(.55+e*.25+.05*Math.sin(t*9)),'225,250,255',(.85)*alpha);
  g.restore();g.globalAlpha=1;
}
/* beech se bahar bhaagti lakeerein */
const stars=Array.from({length:170},(_,i)=>[i*2.39996,(i*.6180339)%1,.6+(i*.377)%1]);
function streaks(g,x,y,reach,t,alpha){
  if(alpha<=0)return;g.save();g.globalCompositeOperation='lighter';g.strokeStyle='#cfeeff';g.lineCap='round';
  for(const[a,p,v]of stars){const k=(p+t*v*.9)%1,r=reach*(.12+k*k),len=reach*(.02+.2*k*k);g.globalAlpha=alpha*Math.min(1,k*2);g.lineWidth=.6+2.2*k;g.beginPath();g.moveTo(x+Math.cos(a)*r,y+Math.sin(a)*r);g.lineTo(x+Math.cos(a)*(r+len),y+Math.sin(a)*(r+len));g.stroke()}
  g.restore();g.globalAlpha=1;
}
return{arc,glow,reactor,plasma,streaks};
})();
