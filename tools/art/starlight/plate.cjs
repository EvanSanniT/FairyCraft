const lib=require('fs'),base=lib.readFileSync('art.cjs','utf8').replace('const baked={}','const baked={},maps=[]').replace('return png(512,512,buf)','maps.push(buf);return png(512,512,buf)')
const page=lib.readFileSync('page.tpl','utf8')
function render(source,ids,maps,models,palette,raster,heights,png){
const library=[],W=1440,H=1584,out=Buffer.alloc(W*H*4),n=360
for(let j=0;j<16;j++){
 const offset=(j%4)*n+Math.floor(j/4)*396*W
 for(let i=0;i<396;i++)for(let x=0;x<n;x++){
 let a=Math.max(0,1-Math.hypot(i-180,x-180)/222)
 out.set([8+a*16,14+a*31,33+a*50,255],(offset+i*W+x)*4)
 }
 let c={globalAlpha:1,clearRect(){},save(){},translate(){},scale(){},rotate(){},restore(){},drawImage(src,...args){
 let [u,v,w,h,x,y,d,D]=args.length===4?[0,0,360,360,...args]:args
 if(u===256){x=220-d/2;y=215+135*heights[j][0]/heights[j][1]-D*.095;D*=.19}
 let sw=src.length===512*512*4?512:360
 for(let Y=Math.max(0,Math.floor(y*n/440));Y<Math.min(n,(y+D)*n/440);Y++)for(let X=Math.max(0,Math.floor(x*n/440));X<Math.min(n,(x+d)*n/440);X++){
 let sx=Math.floor(u+((X+.5)*440/n-x)*w/d),sy=Math.floor(v+((Y+.5)*440/n-y)*h/D)
 if(sx<u||sy<v||sx>=u+w||sy>=v+h)continue
 let q=(sx+sy*sw)*4,alpha=src[q+3]*this.globalAlpha/255,k=(offset+Y*W+X)*4
 for(let l=0;l<3;l++)out[k+l]=Math.round(out[k+l]*(1-alpha)+alpha*src[q+l])
 }}}
 library.push([c,maps[j],raster(models[ids[j]],palette,360,360,22,true)])
}
let t=2,mode=2,flash=.22,sizes=heights
eval(source+';draw()')
lib.writeFileSync('still.png',png(W,H,out))
}
eval(base+';render(page.slice(page.indexOf("function sprite"),page.indexOf("function tick")),ids,maps,models,palette,raster,heights,png)')
