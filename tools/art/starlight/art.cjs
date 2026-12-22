const fs=require('fs'),png=require('./png.cjs'),{models,palette}=require('./data.json'),raster=eval('('+fs.readFileSync('raster.js','utf8')+')')
const codes=['ffad34','38dbff','ffa3d6','ff713a','c5a3ff','ff8468','a7ee62','ad8dff','d372ff','51edbb','93bdff','67e6ff','49efad','ff759b','ffe072','f7b655']
const heights=[],ids=Object.keys(models),pi=Math.PI,dir='assets/arcaneguilds/textures/spirit_aura'
fs.mkdirSync(dir,{recursive:true})
const baked={}
function field(n){
 const rgb=codes[n].match(/../g).map(x=>parseInt(x,16)),gold=[255,208,104],white=[255,252,226],buf=new Uint8ClampedArray(512*512*4)
 function dot(x,y,c,a){
 if(x<0||x>=512||y<0||y>=512||a<=0)return
 let k=(x+y*512)*4,b=buf[k+3]/255;a=Math.min(1,a)
 for(let i=0;i<3;i++)buf[k+i]=(c[i]*a+buf[k+i]*b*(1-a))/(a+b*(1-a))
 buf[k+3]=(a+b*(1-a))*255
 }
 function star(x,y,r,c){
 for(let j=-r*2;j<=r*2;j++)for(let i=-r*2;i<=r*2;i++){
 let d=Math.hypot(i,j)/r,X=Math.round(x+i),Y=Math.round(y+j),t=Math.pow(Math.abs(i/r),.63)+Math.pow(Math.abs(j/r),.63)
 dot(X,Y,c,.85*Math.exp(-2.25*d*d))
 if(t<1.13)dot(X,Y,c,.95)
 if(t<.8)dot(X,Y,white,1)
 }}
 function line(x,y,u,v,c,a){
 let l=Math.ceil(Math.hypot(u-x,v-y)*1.4)
 for(let k=0;k<=l;k++) dot(Math.round(x+(u-x)*k/l),Math.round(y+(v-y)*k/l),c,a)
 }
 for(let y=0;y<256;y++)for(let x=0;x<256;x++){
 let r=Math.hypot(x-128,y-128),theta=Math.atan2(y-128,x-128)
 dot(x,y,rgb,.34*Math.exp(-((r-60)**2)/1500)+.22*Math.exp(-((r-87)**2)/120))
 if(Math.abs(r-89)<.55)dot(x,y,gold,.48)
 if(Math.abs(r-94)<.62&&Math.cos(8*theta)>.1)dot(x,y,rgb,.75)
 let dist=Math.min(Math.abs(r-107),Math.abs(r-91),Math.abs(r-101))
 dot(x+256,y,rgb,.6*Math.exp(-dist*dist/43))
 if(Math.abs(r-107)<1.5||Math.abs(r-91)<.85)dot(x+256,y,white,.9)
 if(Math.abs(r-101)<1.3&&Math.cos(theta*12)>.04)dot(x+256,y,gold,1)
 if(r>91&&r<99&&Math.cos(theta*48)>.93)dot(x+256,y,gold,.85)
 }
 let last
 for(let i=0;i<9;i++){
 let q=pi*(1+i/8),r=i%2===0?100:73+((n+1)*(i+1)*13)%17,x=128+r*Math.cos(q),y=128+r*Math.sin(q)
 if(last)line(...last,x,y,gold,.76)
 star(x,y,i===4?13:i%2?4:7,i%2?rgb:gold);last=[x,y]
 }
 for(let j=0;j<8;j++){let q=j*pi/4;star(384+99*Math.cos(q),128+99*Math.sin(q),8,gold)}
 star(64,320,30,rgb);star(192,320,30,gold)
 for(let i=0;i<24;i++)star(12+(i*67+n*37)%230,13+(i*39+n*23)%225,1+i%3,rgb)
 return png(512,512,buf)
}
ids.forEach((name,i)=>{
 let b=models[name],f=field(i);fs.writeFileSync(dir+'/'+name+'.png',f)
 let height=Math.max(...b.map(c=>c[4]))/16,width=Math.max(...b.map(c=>c[3]))-Math.min(...b.map(c=>c[0]))
 let span=Math.max(height,width/16*.98)
 heights.push([height,span])
 baked[name]=[f.toString('base64'),png(360,360,raster(b,palette,360,360,22,true)).toString('base64')]
})
let java=fs.readFileSync('Aura.tpl','utf8').replace('/*sizes*/',ids.map((id,i)=>'      case "'+id+'" -> '+i+';').join('\n')).replace('/*ids*/',ids.map(n=>'"'+n+'"').join(',')).replace('/*height*/',heights.map(h=>h[0].toFixed(3)+'f').join(',')).replace('/*span*/',heights.map(h=>h[1].toFixed(3)+'f').join(','))
fs.writeFileSync('CelestialAura.java',java)
fs.writeFileSync('Starlight.html',fs.readFileSync('page.tpl','utf8').replace('/*data*/',JSON.stringify(baked)).replace('/*sizes*/',JSON.stringify(heights)))
