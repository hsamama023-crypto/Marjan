/* Background popup: sirf neeche chhoti patti (bitmoji + jo baat ho rahi hai). Peeche ki screen saaf rehti hai. */
(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#js{position:fixed;left:8px;right:8px;bottom:6px;z-index:22;box-sizing:border-box;max-height:76px;overflow:auto;padding:8px 14px;border-radius:18px;background:rgba(20,16,28,.88);color:#fff;text-align:center;font:600 15px/1.45 system-ui,sans-serif;unicode-bidi:plaintext}
#js:empty{display:none}
#jx{position:fixed;left:50%;translate:-50% 0;bottom:72px;z-index:23;width:44px;height:44px;border:0;border-radius:50%;background:rgba(20,16,28,.88);color:#fff;font-size:18px}
</style>`);
document.body.insertAdjacentHTML('beforeend','<div id="js" aria-live="polite"></div><button id="jx" aria-label="Band karein">✕</button>');
const s=document.getElementById('js');
let timer;
function text(t){clearTimeout(timer);s.textContent=t;s.scrollTop=0}
/* lamba jawab ek ek jumla */
function answer(t){const parts=(t.match(/[^.!?۔؟\n]+[.!?۔؟]*/g)||[t]).map(p=>p.trim()).filter(Boolean);let i=0;
  (function next(){if(!parts.length)return;text(parts[i]);const wait=Math.max(1800,parts[i].length*70);if(++i<parts.length)timer=setTimeout(next,wait)})()}
window.JV={
  state(m){if(m==='listening')text('Sun rahi hun...');else if(m==='thinking')text('Soch rahi hun...')},
  partial(t){text(t)},
  say(who,t){if(who==='you')text(t);else answer(t)}};
document.getElementById('jx').onclick=()=>{window.PopupHost&&PopupHost.close()};
})();
