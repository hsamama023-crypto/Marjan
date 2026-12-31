/* Naye features ki buniyad: native call, sheet, aur buttons ke section */
const P=(name,args)=>{try{return window.Pro?JSON.parse(Pro.call(name,JSON.stringify(args||{}))):null}catch(e){return null}};
const X=(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#xs{position:fixed;left:50%;translate:-50% 0;bottom:0;width:min(480px,100%);max-height:82vh;overflow:auto;z-index:9;padding:18px 16px 26px;background:#04121f;border-radius:26px 26px 0 0;border-top:2px solid var(--cy);box-shadow:0 -10px 40px #000c;animation:rise .35s both!important}
#xs[hidden]{display:none}
#xs button{margin-top:8px;border-radius:12px;clip-path:none}#xs .wide{width:100%}
#xs input,#xs textarea,#xs select{width:100%;margin-top:8px;padding:10px;background:#00101c;color:var(--ink);border:1px solid var(--line);border-radius:12px;font:inherit}
#xs .item{display:flex;gap:8px;align-items:center;justify-content:space-between;margin-top:8px;padding:10px;border:1px solid var(--line);border-radius:12px;unicode-bidi:plaintext;overflow-wrap:anywhere}
#xs .item>span{flex:1;unicode-bidi:plaintext}#xs .item button{margin:0;padding:6px 10px}
#xs small{color:var(--dim)}
#xs .big{font-size:2.6rem;text-align:center;color:var(--cy)}
</style>`);
const el=document.createElement('div');el.id='xs';el.hidden=true;document.body.append(el);
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const q=s=>el.querySelector(s);
return{el,esc,q,
  close(){el.hidden=true},
  sheet(title,html,binds){el.dataset.title=title;el.innerHTML='<h2>'+esc(title)+'</h2>'+(html||'')+'<button class="wide" data-x>Band karein</button>';el.hidden=false;
    q('[data-x]').onclick=()=>el.hidden=true;
    for(const[sel,fn]of Object.entries(binds||{}))el.querySelectorAll(sel).forEach(n=>n.onclick=()=>fn(n))},
  val(sel){return q(sel).value.trim()},
  /* jawab chat me dikhe: kind = voice/typed command */
  send(t){el.hidden=true;view='chat';render();window.app&&app.send(t)},
  ask(label,prompt){el.hidden=true;view='chat';render();window.app&&app.ask(label,prompt)},
  section(title,items){const head=document.createElement('div');head.className='head';head.textContent=title;
    const grid=document.createElement('div');grid.className='grid';
    items.forEach(([icon,name,fn])=>{const b=document.createElement('button');b.innerHTML='<span>'+icon+'</span>'+esc(name);b.onclick=()=>{ripple(b);fn()};grid.append(b)});
    const before=$('themes');before.parentNode.insertBefore(head,before);before.parentNode.insertBefore(grid,before)}
};
})();
