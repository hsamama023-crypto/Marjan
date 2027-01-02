/* Radar: duniya ke naqshe par taaza zalzale (USGS) aur qudrati waqiat (NASA EONET). Data asli hai, banaya hua nahi. */
window.Radar=(()=>{
const CDN='https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/';
let el,map,layer,timer;
const load=()=>window.L?Promise.resolve():new Promise((ok,no)=>{
  document.head.append(Object.assign(document.createElement('link'),{rel:'stylesheet',href:CDN+'leaflet.min.css'}));
  const s=Object.assign(document.createElement('script'),{src:CDN+'leaflet.min.js',onload:ok,onerror:()=>{s.remove();no()}});document.head.append(s)});
const safe=s=>String(s).replace(/[&<>"]/g,c=>'&#'+c.charCodeAt(0)+';');
const dot=(lat,lon,color,r,text)=>L.circleMarker([lat,lon],{radius:r,color,fillColor:color,fillOpacity:.6,weight:1}).bindPopup(safe(text)).addTo(layer);
async function refresh(){
  const note=el.querySelector('[data-note]');note.textContent='Taaza data aa raha hai...';let count=0,failed=[];
  layer.clearLayers();
  try{const q=await (await fetch('https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_day.geojson')).json();
    for(const f of q.features){const[lon,lat]=f.geometry.coordinates,m=f.properties.mag||0;dot(lat,lon,m>=5?'#ff3b30':'#ff9500',Math.max(4,m*1.6),'Zalzala '+m.toFixed(1)+' - '+f.properties.place);count++}}catch(e){failed.push('zalzale')}
  try{const n=await (await fetch('https://eonet.gsfc.nasa.gov/api/v3/events?status=open&limit=80')).json();
    for(const v of n.events){const p=v.geometry[v.geometry.length-1];if(!p||p.type!=='Point')continue;dot(p.coordinates[1],p.coordinates[0],'#ff3b30',6,v.title);count++}}catch(e){failed.push('NASA')}
  note.textContent=count+' live nishan'+(failed.length?' ('+failed.join(', ')+' nahi mile)':'')+' · laal: bara waqia, narangi: halka zalzala';
}
async function open(){
  if(!el){el=document.createElement('div');el.id='radar';
    el.innerHTML='<header><b>Radar</b><span data-note></span><button type="button">Band karein</button></header><div data-map></div>';
    document.body.append(el);el.querySelector('button').onclick=()=>{el.hidden=true;clearInterval(timer)}}
  el.hidden=false;
  try{await load()}catch(e){el.querySelector('[data-note]').textContent='Naqsha nahi aaya. Internet check karein.';return}
  if(!map){map=L.map(el.querySelector('[data-map]'),{worldCopyJump:true}).setView([25,60],2);
    L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap © CARTO',maxZoom:10}).addTo(map);layer=L.layerGroup().addTo(map)}
  setTimeout(()=>map.invalidateSize(),50);refresh();clearInterval(timer);timer=setInterval(refresh,300000);
}
return{open};
})();
