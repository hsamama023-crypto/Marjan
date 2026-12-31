/* Chats: save, nayi/delete, naam, secret, group, search, pin, share, translate */
const Chat=(()=>{
let typing=true;try{typing=localStorage.getItem('typing')!=='0'}catch(e){}
const reload=()=>{const m=P('chat.messages');if(!m)return;chat=m.map(x=>[x.w,x.t]);view='chat';render();title()};
const title=()=>{const d=P('chat.list');if(!d)return;const c=d.chats.find(x=>x.id===d.current)||{};titles.chat=(c.secret?'🔒 ':c.group?'👥 ':'')+(c.name||'Chat');if(view==='chat')$('title').textContent=titles.chat};
function menu(who,text){X.sheet('Message','<div class="item"><span>'+X.esc(text)+'</span></div><button class="wide" id="a">Copy</button><button class="wide" id="b">WhatsApp par share</button><button class="wide" id="c">⭐ Pin / unpin</button><button class="wide" id="d">Urdu ↔ English tarjuma</button>',{
  '#a':()=>{app&&app.copy(text);X.close()},'#b':()=>{P('chat.share',{text});X.close()},'#c':()=>{P('chat.pin',{who,text});X.close()},
  '#d':()=>X.ask('Tarjuma','Agar ye Urdu ya Roman Urdu hai to English me, warna Urdu me tarjuma karo, sirf tarjuma do: '+text)})}
/* index.html ka row badal diya: tap par menu */
row=(who,t)=>Object.assign(document.createElement('p'),{className:who,textContent:t,onclick(){menu(who,t)}});
const plain=ui.chat;
ui.chat=(who,text)=>{plain.call(ui,who,text);if(!typing||who!=='marjan'||view!=='chat')return;const p=$('list').lastElementChild;if(!p)return;let i=0;p.textContent='';const step=Math.ceil(text.length/90),id=setInterval(()=>{i+=step;p.textContent=text.slice(0,i);$('list').scrollTop=1e6;if(i>=text.length||!p.isConnected)clearInterval(id)},28)};
function chats(){const d=P('chat.list');if(!d)return X.sheet('Chats','<small>Sirf app me chalega</small>');
  X.sheet('Chats',d.chats.map(c=>'<div class="item"><span data-o="'+c.id+'">'+(c.id===d.current?'▶ ':'')+(c.secret?'🔒 ':c.group?'👥 ':'')+X.esc(c.name)+'</span><button data-r="'+c.id+'">✏️</button><button data-d="'+c.id+'">🗑️</button></div>').join('')+
  '<input id="nm" placeholder="Nayi chat ka naam"><button class="wide" id="n">+ Nayi chat</button><button class="wide" id="s">🔒 Secret chat</button><button class="wide" id="g">👥 Group: aap + dono Marjan</button><small>Secret chat save nahi hoti aur app se nikalte hi mit jati hai, lekin us ke messages jawab ke liye AI provider (Gemini/Groq) aur awaaz ke liye ElevenLabs ko jate hain. Group me asli log shamil nahi ho sakte.</small>',{
  '[data-o]':n=>{P('chat.open',{id:n.dataset.o});X.close()},
  '[data-r]':n=>{const v=prompt('Naya naam');if(v){P('chat.rename',{id:n.dataset.r,name:v});title();chats()}},
  '[data-d]':n=>{if(confirm('Ye chat mitayein?')){P('chat.delete',{id:n.dataset.d});chats()}},
  '#n':()=>{P('chat.new',{name:X.val('#nm')});X.close()},'#s':()=>{P('chat.new',{name:X.val('#nm'),secret:true});X.close()},'#g':()=>{P('chat.new',{name:X.val('#nm'),group:true});X.close()}})}
const hits=list=>(list&&list.length)?list.map(h=>'<div class="item"><span data-o="'+h.id+'"><small>'+X.esc(h.chat+' · '+h.at)+'</small><br>'+X.esc(h.text)+'</span></div>').join(''):'<small>Kuch nahi mila</small>';
const openHit=n=>{P('chat.open',{id:n.dataset.o});X.close()};
function search(){X.sheet('Chat search','<input id="q" placeholder="Kya dhoondna hai?"><div id="r"></div>');X.q('#q').oninput=()=>{X.q('#r').innerHTML=hits(P('chat.search',{q:X.val('#q')}));X.el.querySelectorAll('#r [data-o]').forEach(n=>n.onclick=()=>openHit(n))}}
function pins(){X.sheet('Pinned messages',hits(P('chat.pinned')),{'[data-o]':openHit})}
X.section('Chat',[['💬','Chats',chats],['🔎','Search',search],['⭐','Pinned',pins],['⌨️','Typing',()=>{typing=!typing;try{localStorage.setItem('typing',typing?'1':'0')}catch(e){}X.sheet('Typing effect','<div class="big">'+(typing?'ON':'OFF')+'</div>')}]]);
$('clear').onclick=()=>{if(!confirm('Is chat ke saare messages mitayein?'))return;chat=[];view='chat';render();app&&app.clearChat()};
title();
return{reload,title}
})();
