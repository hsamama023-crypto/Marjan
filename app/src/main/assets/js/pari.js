/* Marjan Pari (apna design): moonge ke taaj wali roshni, titli jaise par, aawaz ki lehar. */
(()=>{
const still=matchMedia('(prefers-reduced-motion:reduce)').matches;
document.head.insertAdjacentHTML('beforeend',`<style>
.pari{display:block;border:0;padding:0;background:none;animation:none!important;aspect-ratio:1}
.pari svg{width:100%;height:100%;overflow:visible;display:block}
.pari .all{animation:pfloat 4s ease-in-out infinite}
.pari .side{transform-origin:100px 112px;transition:transform .7s cubic-bezier(.3,1.4,.5,1)}
.pari .flap{transform-origin:100px 112px;animation:pflap 2.6s ease-in-out infinite}
.pari .eye{transform-origin:center;transform-box:fill-box;transition:transform .12s}
.pari .shut,.pari .sparks{display:none}
.pari.blink .eye{transform:scaleY(.1)}
.pari.sleep .eye{display:none}.pari.sleep .shut{display:inline}
.pari.sleep .side{transform:scaleX(.34)}.pari.sleep .all{filter:saturate(.45) brightness(.62);animation-duration:7s}
.pari.listening .side{transform:scale(1.12)}
.pari.speaking .flap{animation-duration:.9s}
.pari.thinking .sparks{display:inline;transform-origin:100px 110px;animation:pspin 2.4s linear infinite}
.pari.thinking .eyes{transform:translateY(-4px)}
@keyframes pfloat{50%{transform:translateY(-6px)}}
@keyframes pflap{50%{transform:scaleX(.82)}}
@keyframes pspin{to{transform:rotate(360deg)}}
@media(prefers-reduced-motion:reduce){.pari *{animation:none!important}}
</style>`);
let n=0;
const WING='<path d="M96 108C70 60 30 24 8 40c-16 14-2 52 24 66 20 10 46 10 64 2z"/><path d="M96 118c-26-2-62 10-62 36 0 22 26 30 40 14 12-13 20-32 22-50z" opacity=".8"/>';
const VEIN='<path d="M94 106C70 82 46 60 22 48M92 110C70 100 46 92 24 78M94 122c-16 10-30 24-40 40" fill="none" stroke="#fff3e6" stroke-width="1.3" opacity=".65"/><circle cx="24" cy="52" r="3.5" fill="#fff"/><circle cx="46" cy="160" r="2.5" fill="#fff"/>';
function make(tag){
  const el=document.createElement(tag||'div'),w='pw'+(++n),b='pb'+n;el.className='pari';
  const side='<g class="side"><g class="flap"><g fill="url(#'+w+')">'+WING+'</g>'+VEIN+'</g></g>';
  el.innerHTML='<svg viewBox="0 0 200 200" aria-hidden="true"><defs>'+
   '<linearGradient id="'+w+'" gradientUnits="userSpaceOnUse" x1="100" y1="120" x2="6" y2="40"><stop offset="0" stop-color="#ff5c7a" stop-opacity=".95"/><stop offset=".6" stop-color="#ff8f6b" stop-opacity=".6"/><stop offset="1" stop-color="#ffd59a" stop-opacity=".35"/></linearGradient>'+
   '<radialGradient id="'+b+'" cx="50%" cy="62%" r="62%"><stop offset="0" stop-color="#fffdf6"/><stop offset=".55" stop-color="#ffe0c2"/><stop offset="1" stop-color="#ff7d86"/></radialGradient></defs>'+
   '<g class="all">'+side+'<g transform="matrix(-1 0 0 1 200 0)">'+side+'</g>'+
   /* moonge (marjan) ka taaj */
   '<path d="M100 60V28M100 44L88 32M100 38l12-12M90 64L74 40M80 49L68 48M110 64l16-24M120 49l12-1" fill="none" stroke="#ff6f7d" stroke-width="4.5" stroke-linecap="round"/>'+
   '<g fill="#fff3e6"><circle cx="100" cy="26" r="3.5"/><circle cx="73" cy="38" r="3"/><circle cx="127" cy="38" r="3"/></g>'+
   '<path d="M100 50c20 24 34 46 34 68a34 36 0 0 1-68 0c0-22 14-44 34-68z" fill="url(#'+b+')" stroke="#fff3e6" stroke-width="1.5"/>'+
   '<g class="eyes"><g class="eye"><path d="M77 111q9-11 18 0-9 8-18 0z" fill="#4a1030"/><circle cx="88" cy="109" r="2" fill="#fff"/></g>'+
   '<g class="eye"><path d="M105 111q9-11 18 0-9 8-18 0z" fill="#4a1030"/><circle cx="116" cy="109" r="2" fill="#fff"/></g>'+
   '<path d="M77 111l-5-4M123 111l5-4" stroke="#4a1030" stroke-width="2" stroke-linecap="round"/>'+
   '<path class="shut" d="M77 109q9 8 18 0M105 109q9 8 18 0" fill="none" stroke="#4a1030" stroke-width="3" stroke-linecap="round"/></g>'+
   '<path class="voice" fill="none" stroke="#c2245a" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>'+
   '</g><g class="sparks" fill="#ffd59a"><circle cx="100" cy="10" r="5"/><circle cx="187" cy="160" r="4"/><circle cx="13" cy="160" r="3"/></g></svg>';
  const voice=el.querySelector('.voice');
  const smile=d=>voice.setAttribute('d','M91 130q9 '+d+' 18 0');
  /* bolte waqt honton ki jagah aawaz ki lehar */
  const wave=()=>voice.setAttribute('d','M84 132'+[90,95,100,105,110].map((x,i)=>'L'+x+' '+(132+(i%2?1:-1)*(1+Math.random()*8))).join('')+'L116 132');
  let state='',talk,rest;
  el.state=s=>{
    if(s===state)return;state=s;clearInterval(talk);clearTimeout(rest);
    el.classList.remove('sleep','listening','speaking','thinking');if(s!=='idle')el.classList.add(s);
    if(s==='speaking'&&!still){wave();talk=setInterval(wave,110)}else smile(s==='sleep'?2:s==='thinking'?1:7);
    if(s==='idle')rest=setTimeout(()=>el.state('sleep'),45000);
  };
  if(!still)(function blink(){setTimeout(()=>{el.classList.add('blink');setTimeout(()=>el.classList.remove('blink'),140);blink()},2200+Math.random()*3500)})();
  el.state('idle');return el;
}
window.Pari={make};
})();
