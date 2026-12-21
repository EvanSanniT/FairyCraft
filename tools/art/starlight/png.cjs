const fs=require('fs'),zlib=require('zlib'),{randomUUID:id}=require('crypto')
const palette={ink:'201929',gold:'ec9d2b',sun:'ffdb68',gem:'39ebda',cream:'ffe9bb',white:'fff8e8',wood:'8b4729',hide:'542b24',navy:'233360',blue:'3666b8',sea:'158c95',teal:'104959',ice:'87e4ff',fire:'f56227',red:'a32439',pink:'ef7896',moss:'537d3a',lime:'b1cf54',brown:'945435',honey:'cd8052',peach:'f3b680',stone:'585477',violet:'6f41a4',wine:'681f3c',auburn:'bf4825',iron:'918e9d',coal:'35324a',sand:'e8ac5a',aqua:'168ebf',leaf:'147962',mid:'493875',light:'c39aff'}
const rgb=h=>h.match(/../g).map(n=>parseInt(n,16))
const save=(f,b)=>fs.writeFileSync(f,b)
function png(w,h,px){
 function n(x){let a=Buffer.alloc(4);a.writeUInt32BE(x);return a}
 function chunk(k,b){let t=Buffer.concat([Buffer.from(k),b]);return Buffer.concat([n(b.length),t,n(zlib.crc32(t))])}
 const raw=Buffer.alloc((4*w+1)*h)
 for(let y=0;y<h;y++)raw.set(px.subarray(y*w*4,(y+1)*w*4),y*(4*w+1)+1)
 return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([n(w),n(h),Buffer.from([8,6,0,0,0])])),chunk('IDAT',zlib.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))])
}
module.exports=png
