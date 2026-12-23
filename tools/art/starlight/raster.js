function raster(boxes,colors,w,h,degrees,fish){
 let a=degrees*Math.PI/180,c=Math.cos(a),s=Math.sin(a),k=fish?.165:.55,b=Math.sqrt(1-k*k)
 let project=(x,y,z)=>[x*c-z*s,-y*b+(x*s+z*c)*k,(x*s+z*c)*b+y*k]
 let list=boxes.map(([x,y,z,X,Y,Z,t])=>({v:[[x,y,z],[X,y,z],[X,Y,z],[x,Y,z],[x,y,Z],[X,y,Z],[X,Y,Z],[x,Y,Z]].map(p=>project(...p)),t}))
 const vs=list.flatMap(o=>o.v)
 const extent=i=>[Math.min(...vs.map(p=>p[i])),Math.max(...vs.map(p=>p[i]))]
 let [x,X]=extent(0),[y,Y]=extent(1),scale=.845*Math.min(w/(X-x),h/(Y-y))
 let depth=new Float32Array(w*h).fill(-1e5),out=new Uint8ClampedArray(w*h*4)
 for(let {v,t}of list){
  let color=colors[t].match(/../g).map(x=>parseInt(x,16))
  for(let p of v){p[0]=(p[0]-(X+x)/2)*scale+w/2;p[1]=(p[1]-(Y+y)/2)*scale+h/2}
  for(let [i,j,m,light]of [[3,2,7,1.07],s>0?[1,5,2,.71]:[0,4,3,.71],c>0?[4,5,7,.89]:[0,1,3,.89]]){
   let p=v[i],u=v[j].map((x,l)=>x-p[l]),r=v[m].map((x,l)=>x-p[l]),det=u[0]*r[1]-u[1]*r[0]
   if(Math.abs(det)<.00001)continue
   let limits=i=>[Math.floor(p[i]+Math.min(u[i],0)+Math.min(r[i],0)),Math.ceil(p[i]+Math.max(u[i],0)+Math.max(r[i],0))]
   let [xl,xh]=limits(0),[yl,yh]=limits(1)
   for(let yy=yl;yy<=yh;yy++)for(let xx=xl;xx<=xh;xx++){
    let dx=xx+.5-p[0],dy=yy+.5-p[1],l=(dx*r[1]-dy*r[0])/det,d=(dy*u[0]-dx*u[1])/det
    if(l<0||l>1||d<0||d>1)continue
    let zz=p[2]+l*u[2]+d*r[2],idx=yy*w+xx
    if(xx<0||yy<0||xx>=w||yy>=h)continue;if(zz<=depth[idx])continue
    depth[idx]=zz
    let grain=((Math.floor(l*13)*11+Math.floor(d*10)*37)%17)-8
    let edge=Math.min(Math.min(l,1-l)*Math.hypot(u[0],u[1]),Math.min(d,1-d)*Math.hypot(r[0],r[1]))<1?.93:1
    for(let q=0;q<3;q++)out[idx*4+q]=color[q]*light*edge+grain
    out[idx*4+3]=255
   }
  }
 }
 return out
}
