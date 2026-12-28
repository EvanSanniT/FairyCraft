from PIL import Image,ImageDraw,ImageFont
import functools
W,H=1080,1920
A=Image.open('/tmp/ed/mc/ascii.png').convert('RGBA'); CW=A.width//16
def cell(c):
    o=ord(c); g=A.crop(((o%16)*CW,(o//16)*CW,(o%16+1)*CW,(o//16+1)*CW)).split()[3]
    b=g.getbbox(); return g,(b[2] if b else CW//2)
@functools.lru_cache(None)
def mc(text,px,col,shadow=True):
    "Minecraft lettering, px = size of one font pixel"
    x=0; gs=[]
    for c in text: g,w=cell(c); gs.append((g,x)); x+=(w if c!=' ' else 3)+1
    im=Image.new('RGBA',(x+1,CW+1),(0,0,0,0))
    if shadow:
        for g,a in gs: im.paste(tuple(v//4 for v in col)+(255,),(a+1,1),g)
    for g,a in gs: im.paste(tuple(col)+(255,),(a,0),g)
    return im.resize((im.width*px,im.height*px),0)
F={}
def font(s):
    if s not in F: F[s]=ImageFont.truetype('/tmp/ed/font/nunito900.ttf',s)
    return F[s]
@functools.lru_cache(None)
def word(t,size=104):
    f=font(size)
    while f.getlength(t)>W-170: size-=4; f=font(size)
    b=f.getbbox(t,stroke_width=13); im=Image.new('RGBA',(b[2]-b[0]+8,b[3]-b[1]+22),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.text((4-b[0],12-b[1]),t,font=f,fill=(0,0,0,255),stroke_width=13,stroke_fill=(0,0,0,255))
    d.text((4-b[0],4-b[1]),t,font=f,fill=(255,255,255,255),stroke_width=11,stroke_fill=(0,0,0,255))
    d.text((4-b[0],4-b[1]),t,font=f,fill=(255,255,255,255))
    return im
def panel(w,h,edge=(255,170,40),fill=(18,14,26,215),b=6):
    im=Image.new('RGBA',(w,h),fill); d=ImageDraw.Draw(im)
    d.rectangle((0,0,w-1,h-1),outline=(10,8,14,255),width=b); d.rectangle((b,b,w-1-b,h-1-b),outline=edge+(255,),width=b)
    return im
def put(im,o,cx,cy,scale=1,alpha=1,rot=0):
    if alpha<=0 or scale<=.02: return
    if scale!=1: o=o.resize((max(1,int(o.width*scale)),max(1,int(o.height*scale))),2)
    if rot: o=o.rotate(rot,3,expand=True)
    if alpha<1: a=o.split()[3].point(lambda v:int(v*alpha)); o=o.copy(); o.putalpha(a)
    im.paste(o,(int(cx-o.width/2),int(cy-o.height/2)),o)
def stack(rows,pad=34,gap=14,edge=(255,170,40),fill=(18,14,26,215),minw=0):
    w=max([r.width for r in rows]+[minw])+pad*2; h=sum(r.height for r in rows)+gap*(len(rows)-1)+pad*2
    im=panel(w,h,edge,fill); y=pad
    for r in rows: im.paste(r,((w-r.width)//2,y),r); y+=r.height+gap
    return im
def pop(t,d=.22):
    if t<0: return 0
    if t>=d: return 1
    x=t/d-1; return 1+2.7*x**3+1.7*x**2
def bar(w,h,f,col,trail=None):
    im=Image.new('RGBA',(w,h),(12,10,16,255)); d=ImageDraw.Draw(im)
    if trail and trail>f: d.rectangle((5,5,5+int((w-10)*trail)-1,h-6),fill=(255,240,190,255))
    if f>0:
        d.rectangle((5,5,5+int((w-10)*f)-1,h-6),fill=col+(255,)); d.rectangle((5,5,5+int((w-10)*f)-1,5+(h-10)//3),fill=tuple(min(255,c+55) for c in col)+(255,))
    return im
def boss(name,tag,f,trail,face,txt=None):
    im=panel(820,170,(120,190,235),(16,20,30,220)); 
    fc=face.resize((118,118),0); im.paste(fc,(28,26)); 
    n=mc(name,5,(255,255,255)); im.paste(n,(170,28),n); t=mc(txt or f'{round(f*100)}%',5,(255,90,80) if txt else (255,255,255)); im.paste(t,(790-t.width,28),t)
    b=bar(620,34,f,(214,38,46),trail); im.paste(b,(170,80)); g=mc(tag,3,(150,215,255)); im.paste(g,(172,124),g); return im
HF,HH,HE=[Image.open(f'/tmp/ed/mc/{n}.png').convert('RGBA') for n in('full','half','container')]
def hearts(n):
    im=Image.new('RGBA',(82*9,9*9),(0,0,0,0))
    for i in range(10):
        for s in ([HE]+([HF] if n>=2*i+2 else [HH] if n==2*i+1 else [])):
            q=s.resize((81,81),0); im.paste(q,(i*72,0),q)
    return im
