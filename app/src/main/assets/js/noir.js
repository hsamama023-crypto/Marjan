(()=>{
document.querySelector('h1').textContent='Marjan';
const blue=document.querySelector('#themes [data-th=blue]');if(blue){blue.style.color='#37b6ff'}
/* naya gola: moonge (marjan) jaisi lehrati lakeerein */
const cv=document.getElementById('orb');
const x=cv.getContext('2d'),still=matchMedia('(prefers-reduced-motion:reduce)').matches;
let mix=0,e=.15,burst=0,was='idle',spin=0,last=0;
function draw(ms=0){
  const m=document.body.dataset.s||'idle',t=ms/1000;
  if(m==='idle'&&burst===0&&ms-last<32){requestAnimationFrame(draw);return}
  const dt=Math.min(50,ms-last)/1000;last=ms;
  if(m==='listening'&&was!=='listening')burst=1;was=m;burst=Math.max(0,burst-dt*1.1);
  mix+=((m==='speaking'||m==='thinking'?1:0)-mix)*.09;e+=((m==='speaking'?.6+.4*Math.abs(Math.sin(t*9)):m==='thinking'?.35:m==='listening'?.9:.1)-e)*.15;spin+=dt*(1+e*2);
  x.clearRect(0,0,600,600);
  FX.streaks(x,300,300,300,t,burst);
  FX.reactor(x,300,300,190*(1+burst*.12),spin,m==='listening'?1:.15,1-mix);
  FX.plasma(x,300,300,165,t*(m==='thinking'?1.8:1),e,mix);
  /* kinare narm, chaukor dabba na dikhe */
  x.globalCompositeOperation='destination-in';const fade=x.createRadialGradient(300,300,200,300,300,300);fade.addColorStop(0,'#000');fade.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=fade;x.fillRect(0,0,600,600);x.globalCompositeOperation='source-over';
  if(!still)requestAnimationFrame(draw);
}
requestAnimationFrame(draw);
/* saare hisse tabs me */
const heads=[...document.querySelectorAll('body>.head')],tabs=document.createElement('div');tabs.id='tabs';tabs.setAttribute('role','tablist');
heads[0].before(tabs);
heads.forEach((h,i)=>{const grid=h.nextElementSibling,b=document.createElement('button');b.textContent=h.textContent.replace(' — naya','');b.setAttribute('role','tab');
  b.onclick=()=>{[...tabs.children].forEach(n=>n.setAttribute('aria-selected',n===b));document.querySelectorAll('body>.grid').forEach(g=>g.classList.toggle('on',g===grid));
    [...grid.children].forEach((c,j)=>{c.style.animation='none';c.offsetWidth;c.style.animation='';c.style.animationDelay=j*.035+'s'});b.scrollIntoView({inline:'center',block:'nearest'})};
  tabs.append(b);if(!i){grid.classList.add('on');b.setAttribute('aria-selected','true')}});
})();
