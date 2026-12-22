<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>FairyCraft • Starlight</title>
<style>body{margin:0;text-align:center;background:#070c1c;color:#ffdf9d;font:16px system-ui}h1{font:700 32px Georgia;margin-bottom:8px}header{position:sticky;top:0;background:#070c1cf7;padding:10px;z-index:2}button{color:#fbdfa1;background:#17243f;border:1px solid #495779;padding:9px 14px;border-radius:7px;cursor:pointer;margin:4px}button:hover{border-color:#ffcb57}main{display:grid;grid-template-columns:repeat(4,1fr);max-width:1400px;margin:auto}article{background:radial-gradient(ellipse,#172b4c,#070c1c 74%);padding-bottom:20px}canvas{width:100%;display:block}b{letter-spacing:.1em;text-transform:uppercase;font: bold 17px Georgia}small{color:#b9c6eb}@media(max-width:850px){main{grid-template-columns:repeat(2,1fr)}}@media(max-width:420px){main{grid-template-columns:1fr}}</style>
<h1>✦ Celestial spirits ✦</h1><small>FairyCraft · Lineup 1 · Effect preview</small>
<header><button id=pause>Pause</button><button id=mode>Effects · Full</button><button id=cast>Cast pulse</button></header>
<main></main><script>
const data=/*data*/,sizes=/*sizes*/,main=document.querySelector('main'),library=[]
let paused=matchMedia('(prefers-reduced-motion: reduce)').matches,mode=2,t=0,flash=0,last=0
function sprite(c,a,u,v,w,x,y,d,alpha){c.globalAlpha=Math.max(0,Math.min(1,alpha));c.drawImage(a,u,v,w,w,x-d/2,y-d/2,d,d)}
function draw(){
 library.forEach(([c,a,m],i)=>{
 const time=t+i*.43, wave=Math.sin(time*2),h=270*sizes[i][0]/sizes[i][1],foot=215+h/2
 c.clearRect(0,0,440,440)
 if(mode===2){
 c.save();c.translate(220,foot);c.scale(1,.19);c.rotate(time*.28);sprite(c,a,256,0,256,0,0,270*(1.12+.14*flash),.75+.2*flash);c.restore()
 }
 if(mode)sprite(c,a,0,0,256,220,foot-.555*h-5*wave,270*(1.51+.09*flash),.8+.09*wave+.16*flash)
 function dust(front){
 if(!mode)return
 for(let j=0;j<(mode===2?10:2);j++){
 const p=time*.95+j*2.39996,f=(time*.22+j*.381966)%1,x=Math.cos(p)*270*(.57+.04*Math.sin(p*2))
 if((Math.sin(p)>0)!==front||front&&Math.abs(x)<97&&f>.4)continue
 sprite(c,a,j%3?0:128,256,128,220+x,foot-h*(.06+1.1*f)+16*Math.sin(p),270*(.105+.048*Math.sin(p*3)+.07*flash),Math.sin(f*Math.PI))
 }}
 dust(false);c.globalAlpha=1;c.drawImage(m,60,55,320,320);dust(true)
 })
}
function tick(now){if(now-last>=32){let dt=Math.min(.1,(now-last)*.001);if(!paused)t+=dt;if(!paused||flash>0){flash=Math.max(0,flash-dt*1.8);draw()}last=now}requestAnimationFrame(tick)}
function load(src){const im=new Image();im.src='data:image/png;base64,'+src;return im.decode().then(()=>im)}
Promise.all(Object.entries(data).map(async ([n,[a,b]],i)=>{const article=document.createElement('article');article.innerHTML='<canvas width=440 height=440></canvas><b>'+n+'</b>';main.append(article);library[i]=[article.firstChild.getContext('2d'),await load(a),await load(b)]})).then(()=>{draw();requestAnimationFrame(tick)})
const pause=document.getElementById('pause'),toggle=document.getElementById('mode')
pause.textContent=paused?'Play':'Pause';pause.onclick=()=>{paused=!paused;pause.textContent=paused?'Play':'Pause'}
toggle.onclick=()=>{mode=(mode+2)%3;toggle.textContent='Effects · '+['Off','Reduced','Full'][mode];draw()}
document.getElementById('cast').onclick=()=>{if(!mode){mode=2;toggle.textContent='Effects · Full'}flash=1;draw()}
</script></html>
