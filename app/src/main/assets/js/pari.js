/* Pari: bolne wala chehra. Sona, jaagna, sunna, sochna, bolna, palkein jhapakna. */
(()=>{
const still=matchMedia('(prefers-reduced-motion:reduce)').matches;
document.head.insertAdjacentHTML('beforeend',`<style>
.pari{display:block;border:0;padding:0;background:none;animation:none!important;aspect-ratio:1}
.pari svg{width:100%;height:100%;overflow:visible;display:block}
.pari .body{transform-origin:100px 100px;animation:pfloat 3.6s ease-in-out infinite}
.pari .wl,.pari .wr{transform-origin:100px 105px;animation:pflap 2.4s ease-in-out infinite}
.pari .wr{animation-name:pflapr}
.pari .eye{transform-origin:center;transform-box:fill-box;transition:transform .12s}
.pari .shut,.pari .zz{display:none}
.pari.sleep .eye{display:none}.pari.sleep .shut,.pari.sleep .zz{display:inline}
.pari.sleep .body{filter:saturate(.35) brightness(.6);animation-duration:6s}
.pari .zz{animation:pz 2.4s ease-in-out infinite}
.pari.blink .eye{transform:scaleY(.08)}
.pari.listening .eye{transform:scale(1.14)}
.pari.thinking .eyes{transform:translate(6px,-7px)}
.pari.speaking .wl,.pari.speaking .wr{animation-duration:.8s}
@keyframes pfloat{50%{transform:translateY(-6px)}}
@keyframes pflap{50%{transform:rotate(9deg) scaleX(.9)}}
@keyframes pflapr{50%{transform:rotate(-9deg) scaleX(.9)}}
@keyframes pz{50%{opacity:.3;transform:translateY(-8px)}}
@media(prefers-reduced-motion:reduce){.pari *{animation:none!important}}
</style>`);
let n=0;
function make(tag){
  const el=document.createElement(tag||'div'),id='pg'+(++n);el.className='pari';
  el.innerHTML='<svg viewBox="0 0 200 200" aria-hidden="true"><defs>'+
   '<radialGradient id="'+id+'" cx="38%" cy="30%" r="75%"><stop offset="0" stop-color="#fff"/><stop offset=".45" stop-color="#bdeaff"/><stop offset="1" stop-color="#2f9fe8"/></radialGradient></defs>'+
   '<g class="body">'+
   '<path class="wl" d="M48 104C6 50-14 96 14 112c-26 10-6 44 36 14z" fill="#9fdcff" opacity=".55"/>'+
   '<path class="wr" d="M152 104c42-54 62-8 34 8 26 10 6 44-36 14z" fill="#9fdcff" opacity=".55"/>'+
   '<circle cx="100" cy="106" r="62" fill="url(#'+id+')"/>'+
   '<ellipse cx="80" cy="66" rx="19" ry="9" fill="#fff" opacity=".75" transform="rotate(-24 80 66)"/>'+
   '<path d="M100 20l4 11 11 4-11 4-4 11-4-11-11-4 11-4z" fill="#eaf9ff"/>'+
   '<g class="eyes">'+[76,124].map(x=>'<g class="eye"><ellipse cx="'+x+'" cy="102" rx="9.5" ry="13" fill="#062340"/><circle cx="'+(x+3)+'" cy="97" r="3.8" fill="#fff"/><circle cx="'+(x-3)+'" cy="108" r="1.8" fill="#fff"/></g>').join('')+
   '<path class="shut" d="M66 103q10 9 20 0M114 103q10 9 20 0" fill="none" stroke="#062340" stroke-width="4" stroke-linecap="round"/></g>'+
   '<ellipse cx="62" cy="124" rx="10" ry="5.5" fill="#1670d8" opacity=".35"/><ellipse cx="138" cy="124" rx="10" ry="5.5" fill="#1670d8" opacity=".35"/>'+
   '<path class="mouth" fill="#062340" stroke="#062340" stroke-width="3.5" stroke-linejoin="round" stroke-linecap="round"/>'+
   '<text class="zz" x="160" y="52" font-size="26" font-weight="700" fill="#cfeeff">z</text></g></svg>';
  const mouth=el.querySelector('.mouth');
  /* w=chauraai, o=kitna khula */
  const shape=(w,o)=>mouth.setAttribute('d','M'+(100-w)+' 128Q100 '+(136+o*.4)+' '+(100+w)+' 128'+(o?'Q100 '+(132+o*1.9)+' '+(100-w)+' 128Z':''));
  let state='',talk,rest;
  el.state=s=>{
    if(s===state)return;state=s;clearInterval(talk);clearTimeout(rest);
    el.classList.remove('sleep','listening','speaking','thinking');if(s!=='idle')el.classList.add(s);
    if(s==='speaking'&&!still)talk=setInterval(()=>shape(8+Math.random()*7,Math.random()*11),110);
    else shape(s==='sleep'?5:s==='thinking'?6:13,s==='listening'?3:s==='speaking'?6:0);
    if(s==='idle')rest=setTimeout(()=>el.state('sleep'),45000);
  };
  if(!still)(function blink(){setTimeout(()=>{el.classList.add('blink');setTimeout(()=>el.classList.remove('blink'),140);blink()},2200+Math.random()*3500)})();
  el.state('idle');return el;
}
window.Pari={make};
})();
