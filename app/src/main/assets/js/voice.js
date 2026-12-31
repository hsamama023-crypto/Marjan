/* Voice: raftar, voice note sunna, call mode */
const Voice=(()=>{
document.head.insertAdjacentHTML('beforeend',`<style>
#call{position:fixed;inset:0;z-index:15;display:flex;flex-direction:column;align-items:center;justify-content:space-between;padding:40px 20px;background:radial-gradient(circle at 50% 40%,#3a1260,#02040c 75%);text-align:center}
#call[hidden]{display:none}#call .ring{padding:20px;border-radius:50%;box-shadow:0 0 0 2px var(--cy),0 0 50px var(--cy)}
body[data-s=speaking] #call .ring{box-shadow:0 0 0 3px #ff5fd2,0 0 80px #ff5fd2}
#call p{min-height:5em;unicode-bidi:plaintext;font-size:1.05rem}
#call button{width:84px;height:84px;border-radius:50%;clip-path:none;background:#d1203f}
</style>`);
document.body.insertAdjacentHTML('beforeend','<div id="call" hidden><div><h2>Marjan se call</h2><div id="ctime">00:00</div></div><div class="ring" id="cav"></div><p id="ctext"></p><button id="cend">Band</button></div>');
let timer,anim=true;
const end=()=>{$('call').hidden=true;clearInterval(timer);JV.enabled=anim;P('voice.call',{on:false})};
function call(){anim=JV.enabled;JV.enabled=false;JV.hide();$('cav').innerHTML=window.BM?BM.img(230):AV.svg(170);$('ctext').textContent='';$('call').hidden=false;let s=0;clearInterval(timer);timer=setInterval(()=>{s++;$('ctime').textContent=String(s/60|0).padStart(2,'0')+':'+String(s%60).padStart(2,'0')},1000);P('voice.call',{on:true})}
$('cend').onclick=end;
const ch=ui.chat;ui.chat=(w,t)=>{ch.call(ui,w,t);if(!$('call').hidden)$('ctext').textContent=t};
function speed(){const now=P('voice.speed')||1;X.sheet('Awaaz ki raftar',[['Ahista',.8],['Normal',1],['Tez',1.2],['Bohat tez',1.4]].map(([n,v])=>'<button class="wide" data-v="'+v+'">'+(Math.abs(now-v)<.05?'✓ ':'')+n+'</button>').join(''),{'[data-v]':n=>{P('voice.setSpeed',{v:+n.dataset.v});X.close();app&&app.say('اب میں اس رفتار سے بولوں گی')}})}
function note(){X.sheet('Voice note suniye','<small>Aap jo audio chunenge woh jawab ke liye Google Gemini ko bheji jayegi. WhatsApp voice note par Share daba kar bhi Marjan PRO chun sakte hain.</small><button class="wide" id="a">Audio file chunein</button>',{'#a':()=>{X.close();P('voice.note')}})}
X.section('Voice',[['📞','Call mode',call],['⏩','Raftar',speed],['🎧','Voice note',note]]);
/* salam card me chhoti avatar */
const mini=document.createElement('div');mini.id='mini';$('hello').prepend(mini);
const draw=()=>mini.innerHTML=window.BM?BM.img(60):AV.svg(52);draw();addEventListener('av',draw);
return{end}
})();
