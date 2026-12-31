/* Marjan ki apni cartoon avatar (SVG). Kapre badle ja sakte hain. */
const AV=(()=>{
const store={get(){try{return JSON.parse(localStorage.getItem('look'))||{}}catch(e){return{}}},set(v){try{localStorage.setItem('look',JSON.stringify(v))}catch(e){}}};
let look=Object.assign({dress:'#7b4dff',scarf:'#35d6ff',hair:'#2b1b3d',dupatta:false,bride:false},store.get());
document.head.insertAdjacentHTML('beforeend',`<style>
.av{display:block;overflow:visible}.av .all{animation:avbob 3s ease-in-out infinite;transform-origin:50% 100%;transform-box:fill-box}
.av .eyes{animation:avblink 4s infinite;transform-origin:center;transform-box:fill-box}
.av .open{display:none}
body[data-s=speaking] .av .open{display:block;animation:avtalk .28s ease-in-out infinite alternate;transform-origin:center;transform-box:fill-box}
body[data-s=speaking] .av .shut{display:none}
body[data-s=speaking] .av .all{animation:avsway .9s ease-in-out infinite alternate}
.av.dance .all{animation:avdance .8s ease-in-out infinite alternate!important}
.av.dance .l{animation:avarm .4s ease-in-out infinite alternate;transform-origin:78px 150px}
.av.dance .r{animation:avarm .4s ease-in-out infinite alternate-reverse;transform-origin:122px 150px}
@keyframes avbob{50%{translate:0 -4px}}@keyframes avblink{0%,93%,100%{transform:scaleY(1)}96%{transform:scaleY(.1)}}
@keyframes avtalk{from{transform:scaleY(.25)}to{transform:scaleY(1)}}
@keyframes avsway{from{rotate:-3deg}to{rotate:3deg}}
@keyframes avdance{from{rotate:-9deg;translate:-14px 0}to{rotate:9deg;translate:14px -12px}}
@keyframes avarm{from{rotate:-35deg}to{rotate:45deg}}
</style>`);
function svg(width,extra){const l=Object.assign({},look,extra);
return`<svg class="av" viewBox="0 0 200 300" width="${width}" role="img" aria-label="Marjan"><g class="all">
<path d="M52 92Q48 24 100 24T148 92L158 178Q100 196 42 178Z" fill="${l.hair}"/>
${l.dupatta||l.bride?`<path d="M46 96Q40 10 100 12T154 96L178 250Q150 230 144 150L56 150Q50 230 22 250Z" fill="${l.bride?'#c2183a':l.scarf}" opacity=".85"/>`:''}
<path class="l" d="M78 150Q48 175 44 212" stroke="#f3c29f" stroke-width="13" fill="none" stroke-linecap="round"/>
<path class="r" d="M122 150Q152 175 156 212" stroke="#f3c29f" stroke-width="13" fill="none" stroke-linecap="round"/>
<path d="M78 142Q100 154 122 142L156 270Q100 290 44 270Z" fill="${l.bride?'#b0102f':l.dress}"/>
<path d="M50 252Q100 270 150 252" stroke="#ffd166" stroke-width="${l.bride?9:4}" fill="none"/>
<path d="M82 278v14M118 278v14" stroke="#f3c29f" stroke-width="11" stroke-linecap="round"/>
<rect x="90" y="122" width="20" height="24" fill="#f3c29f"/>
<circle cx="100" cy="86" r="46" fill="#ffd2b0"/>
<path d="M55 80Q62 38 104 40Q140 42 146 80Q122 74 108 56Q92 78 55 80Z" fill="${l.hair}"/>
<g class="eyes"><ellipse cx="82" cy="90" rx="6" ry="8" fill="#2a1430"/><ellipse cx="118" cy="90" rx="6" ry="8" fill="#2a1430"/><circle cx="84" cy="87" r="2" fill="#fff"/><circle cx="120" cy="87" r="2" fill="#fff"/></g>
<ellipse cx="70" cy="104" rx="8" ry="5" fill="#ff8fa8" opacity=".6"/><ellipse cx="130" cy="104" rx="8" ry="5" fill="#ff8fa8" opacity=".6"/>
<path class="shut" d="${l.angry?'M88 116Q100 106 112 116':'M88 110Q100 122 112 110'}" stroke="#b03a5b" stroke-width="3.5" fill="none" stroke-linecap="round"/>
<ellipse class="open" cx="100" cy="114" rx="9" ry="8" fill="#b03a5b"/>
${l.angry?'<path d="M72 72l20 8M128 72l-20 8" stroke="#2a1430" stroke-width="3.5"/>':''}
${l.bride?'<path d="M100 40v18M70 52Q100 40 130 52" stroke="#ffd166" stroke-width="3" fill="none"/><circle cx="100" cy="62" r="6" fill="#ffd166"/><circle cx="54" cy="108" r="6" fill="#ffd166"/><circle cx="146" cy="108" r="6" fill="#ffd166"/><circle cx="108" cy="102" r="4" fill="none" stroke="#ffd166" stroke-width="2"/><path d="M82 142Q100 172 118 142" stroke="#ffd166" stroke-width="6" fill="none"/>':''}
</g></svg>`}
return{svg,get:()=>look,set(v){Object.assign(look,v);store.set(look);dispatchEvent(new Event('av'))}};
})();
