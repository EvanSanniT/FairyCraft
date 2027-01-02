"edit.py <clip folder> <out.mp4> [t,t,t...] : cut the clips to the story, add captions and pop-ups. With times: stills only"
import sys,json,subprocess,math
sys.path.insert(0,'/tmp/ed')
from ui import *
from PIL import ImageFilter,ImageEnhance,ImageChops
D,OUT=sys.argv[1:3]; ST=[float(x) for x in sys.argv[3].split(',')] if len(sys.argv)>3 else None
FPS=30; V={l['id']:l for l in json.load(open('/tmp/ed/voice.json'))}; END=round(V['join']['end']+.75,2)
s=lambda k:V[k]['start']
def w(k,i): return V[k]['words'][i][1]
# clip, start, first source second, speed
CUT=[('hook',0,0,1),('rare',s('rare')-.1,0,1),('fire',s('fire')-.1,0.05,1),('guild',s('guild')-.05,0.05,1),('quest',s('quest')-.05,0,1),
 ('boss1',s('boss')-.1,0,1),('boss2',w('boss',5) ,0,1),('lose',s('lose')-.08,.2,1),('down',w('lose',4)+.05,0,1),('need',s('need')-.12,0,1),
 ('train',s('train')-.08,0.1,1),('search',s('search')-.06,0.05,1),('dragon1',s('dragon')-.05,0,1),('dragon2',w('dragon',6),0,1),
 ('teach',s('teach')-.12,0,1),('unlock',s('unlock')-.1,0,1),('revenge',s('revenge')-.12,0,1),('fight1',s('fight')-.1,.05,1),('fight3',s('fight')+.78,.1,1),
 ('final',s('final')-.1,0,1),('now',s('now')-.15,0,1),('join',s('join')-.1,0,1),('',END,0,1)]
CUES=[]
def cue(n,t,g=.6): CUES.append([n,round(t,3),g])
at={c[0]:c[1] for c in CUT}
for c in CUT[1:-1]: cue('whoosh',c[1]-.16,.28)
WHITE=[(at['lose']+.23,.5),(at['need'],.35),(at['unlock']+.12,.8),(at['revenge'],.35),(at['fight1']+.33,.45),(at['fight3']+.38,.4),(at['fight3']+.9,.35),(at['final']+.62,.5),(at['final']+1.0,.9),(at['now'],.5),(at['join'],.5)]
# sounds that go with the picture
cue('ding',at['hook']+1.5,.5); cue('riser',at['rare']+.2,.3); cue('pop',w('rare',3),.5); cue('tick',w('rare',7),.5)
cue('fire',at['fire']+.3,.6); cue('hit',at['fire']+.62,.6); cue('pop',at['guild']+.18,.6); [cue('pop',at['quest']+.15+.38*i,.5) for i in range(3)]
cue('boom',at['boss1']+.05,.7); cue('roar',at['boss2'],.65); cue('boom',at['lose']+.2,1); cue('hit',at['lose']+.2,.9); cue('sad',at['down']+.05,.7)
cue('train',at['train'],.6); cue('boom',at['dragon1']+.1,.5); cue('roar',at['dragon2'],.9); [cue('levelup' if i==2 else 'tick',at['teach']+.25+.33*i,.45) for i in range(3)]
cue('riser',at['unlock']-1.1,.5); cue('boom',at['unlock']+.1,.9); cue('fire',at['unlock']+.1,.7); cue('levelup',at['unlock']+.75,.7)
cue('riser',at['revenge']-.3,.4); cue('hit',at['fight1']+.33,1); cue('boom',at['fight1']+.33,.6); cue('fire',at['fight3']+.35,1); cue('hit',at['fight3']+.55,.8); cue('hit',at['fight3']+.9,1)
cue('roar',at['final']+.5,.8); cue('fire',at['final']+.55,1); cue('boom',at['final']+1.0,1); cue('levelup',at['final']+2.0,.8); cue('ding',at['now']+.3,.6); cue('pop',at['join']+.5,.6); cue('ding',at['join']+2.1,.7)
json.dump(CUES,open('/tmp/ed/cues.json','w'))
GOLD=(255,196,64); WH=(255,255,255); GR=(170,176,190); RED=(255,84,72)
SKIN=Image.open('/home/user/FairyCraft/neoforge/run-film/hero.png').convert('RGBA'); HERO=SKIN.crop((8,8,16,16)); HERO.alpha_composite(SKIN.crop((40,8,48,16)))
def grab(clip,t): 
    r=subprocess.run(['ffmpeg','-v','error','-ss',str(t),'-i',f'{D}/{clip}.mp4','-frames:v','1','-f','rawvideo','-pix_fmt','rgb24','-'],capture_output=True).stdout
    return Image.frombytes('RGB',(W,H),r)
APE=Image.open('/tmp/ed/ape.png').convert('RGBA')
def book(): return stack([mc('LOST MAGIC',9,GOLD),mc('Dragon Slayer',7,WH),mc('EXTREMELY RARE',5,RED)],edge=(170,90,230))
@functools.lru_cache(None)
def P(k):
    if k=='goal': return stack([mc('NEW GOAL',5,GOLD),mc('Become a',7,WH),mc('Dragon Slayer',8,(255,120,60))])
    if k=='rare': return book()
    if k=='odds': return stack([mc('Players who have it',5,GR),mc('Almost nobody',7,WH)],edge=(170,90,230))
    if k=='fire': return stack([mc('BASIC FIRE MAGIC',6,(255,140,60)),mc('Fire Blast',6,WH)])
    if k=='guild': return stack([mc('GUILD JOINED!',8,(110,235,120))],edge=(90,200,110))
    if k[:1]=='q': return stack([mc(k[1:],6,WH)],pad=24,edge=(110,235,120),minw=820)
    if k=='def': return mc('DEFEAT',21,(235,48,48))
    if k=='vic': return mc('VICTORY!',18,(255,205,60))
    if k=='found': return stack([mc('DRAGON FOUND',8,(255,110,60)),mc('Lost Magic teacher',5,WH)],edge=(230,70,40))
    if k[:1]=='t': return stack([mc(k[1:],7,WH),bar(620,30,1,(255,150,50))][:1],edge=(255,150,50),minw=620)
    if k=='un': return stack([mc('UNLOCKED',7,(110,235,120)),mc('FIRE DRAGON',11,(255,120,40)),mc('SLAYER',11,(255,120,40))],edge=(255,120,40))
    if k=='rank': return stack([mc('FIRE DRAGON SLAYER',6,(255,130,50)),mc('Defeated Old Frostback',5,WH)])
    if k=='logo': return stack([mc('FAIRYCRAFT',15,GOLD),mc('Fairy Tail Minecraft server',5,WH)])
    if k=='ip': return stack([mc('SERVER IP',6,GR),mc(IP,IPX,(110,235,120))],edge=(110,235,120),minw=720)
IP='fairycraft.apexmc.co'; IPX=7
def arrow():
    im=Image.new('RGBA',(240,250),(0,0,0,0)); d=ImageDraw.Draw(im); p=[(85,235),(155,235),(155,115),(215,115),(120,12),(25,115),(85,115)]
    d.polygon(p,fill=(255,214,40,255)); d.line(p+p[:2],fill=(0,0,0,255),width=13,joint='curve'); return im
ARR=arrow()
def pp(im,k,t,t0,t1,cy,cx=W//2,sc=1): 
    if t0<=t<t1: put(im,P(k),cx,cy,pop(t-t0)*sc*(1 if t1-t>.1 else max(.05,(t1-t)/.1)))
def frac(t):
    ev=[(at['fight1']+.33,.7),(at['fight3']+.55,.5),(at['fight3']+.9,.27),(at['final']+.62,.12),(at['final']+1.0,0)]
    f=tr=1
    for e,v in ev:
        if t>=e: tr=f+(v-f)*min(1,max(0,(t-e-.12)/.25)); f=v
    return f,max(tr,f)
WORDS=[(a,min(b+.12,nx),t) for l in V.values() for (t,a,b),nx in zip(l['words'],[x[1] for x in l['words'][1:]]+[l['end']+.25])]
def dmg(im,t,t0,n,x,y,col=(255,225,90)):
    u=t-t0
    if 0<=u<.75: put(im,mc(n,11,col),x,y-130*u,pop(u,.15),1 if u<.5 else (.75-u)*4)
def over(im,t):
    A_=at
    pp(im,'goal',t,1.5,A_['rare']-.02,360)
    pp(im,'rare',t,w('rare',1),A_['fire'],340); pp(im,'odds',t,w('rare',7),A_['fire'],700)
    pp(im,'fire',t,A_['fire']+.1,A_['guild'],330); pp(im,'guild',t,A_['guild']+.12,A_['quest'],330)
    for i,q in enumerate(('Clean Up the Pass','Bandit Cooking Contest','Bones of the First Guild')): pp(im,'q'+q+' \x07' if 0 else 'q+ '+q,t,A_['quest']+.15+.38*i,A_['boss1'],200+122*i)
    if A_['boss1']+.35<=t<A_['down'] or A_['revenge']+.1<=t<A_['final']+1.75:
        t0=A_['boss1']+.35 if t<A_['down'] else A_['revenge']+.1; f,tr=frac(t); put(im,boss('OLD FROSTBACK','LORD OF THE WILD',f,tr,APE),W//2,250,pop(t-t0))
    if A_['lose']<=t<A_['need']:
        h=20 if t<A_['lose']+.2 else 0 if t>A_['lose']+.5 else 7; j=8*math.sin(t*70) if A_['lose']+.2<t<A_['lose']+.8 else 0; put(im,hearts(h),W//2+j,1610)
    dmg(im,t,A_['lose']+.22,'-9,999',760,800,(255,70,60))
    if A_['down']+.02<=t<A_['need']: u=t-A_['down']-.02; put(im,P('def'),W//2,560,1+1.1*max(0,1-u/.14))
    pp(im,'found',t,A_['dragon2']+.12,A_['teach'],1130 if 0 else 1560)
    if A_['teach']<=t<A_['unlock']:
        d=min(3,int((t-A_['teach'])/.36)+1); put(im,P(f'tTraining: Day {d}'),W//2,300,1.06-.06*min(1,((t-A_['teach'])%.36)/.12))
    pp(im,'un',t,A_['unlock']+.6,A_['revenge'],330)
    dmg(im,t,A_['fight1']+.33,'4,812',330,780); dmg(im,t,A_['fight3']+.55,'6,240',800,820); dmg(im,t,A_['fight3']+.98,'7,777',640,700,(255,150,50)); dmg(im,t,A_['final']+1.0,'18,500',420,720,(255,110,40))
    if A_['final']+1.8<=t<A_['now']: u=t-A_['final']-1.8; put(im,P('vic'),W//2,480,1+1.1*max(0,1-u/.14))
    pp(im,'rank',t,A_['now']+.3,A_['join'],330)
    pp(im,'logo',t,A_['join']+.25,99,330); j=A_['join']+.5
    pp(im,'ip',t,j,99,610)
    if t>=A_['join']+2.0: put(im,ARR,W//2,840+16*math.sin(t*9),pop(t-A_['join']-2.0))
    for a,b,x in WORDS:
        if a<=t<b: put(im,word(x),W//2,1330,.86+.14*pop(t-a,.09)); break
    for a,k in WHITE:
        if 0<=t-a<.2: im=Image.blend(im,Image.new('RGB',(W,H),(255,255,255)),k*(1-(t-a)/.2))
    return im
def base(im,t,c):
    # quarter-size glow, a little more colour, a punch-in on each cut
    q=im.resize((W//4,H//4),2); g=q.point(lambda v:max(0,v-190)*3 if v>190 else 0).filter(ImageFilter.GaussianBlur(9)).resize((W,H),2)
    if GLOW: im=ImageChops.screen(im,g.point(lambda v:int(v*.28)))
    im=ImageEnhance.Color(im).enhance(1.16 if GLOW else 1.2); im=ImageEnhance.Contrast(im).enhance(1.05 if GLOW else 1.14)
    u=t-c[1]; z=1+.07*max(0,1-u/.18)**2
    if z>1.002: x=W*(1-1/z)/2; y=H*(1-1/z)/2; im=im.resize((W,H),2,box=(x,y,W-x,H-y))
    return im
GLOW='/b' not in D
def cutat(t): return next(c for c,n in zip(CUT,CUT[1:]) if t<n[1])
if __name__=='__main__':
    if ST:
        ims=[]
        for t in ST: c=cutat(t); ims.append(over(base(grab(c[0],(t-c[1])*c[3]+c[2]),t,c),t).resize((270,480),2))
        n=min(8,len(ims)); sh=Image.new('RGB',(270*n,480*((len(ims)+n-1)//n)))
        for i,m in enumerate(ims): sh.paste(m,(i%n*270,i//n*480))
        sh.save(OUT,quality=88)
    else:
        from multiprocessing import Pool
        N=int(END*FPS); 
        def seg(a): # one shot of the cut
            i,c,n=a; f0=math.ceil(c[1]*FPS-1e-6); f1=min(N,math.ceil(n[1]*FPS-1e-6)); 
            src=subprocess.Popen(['ffmpeg','-v','error','-ss',str(c[2]),'-i',f'{D}/{c[0]}.mp4','-f','rawvideo','-pix_fmt','rgb24','-'],stdout=subprocess.PIPE)
            o=f'{OUT}.{i:02d}.mkv'; enc=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{H}','-r','30','-i','-','-c:v','libx264','-preset','ultrafast','-qp','8',o],stdin=subprocess.PIPE)
            last=None
            for f in range(f0,f1):
                b=src.stdout.read(W*H*3)
                if len(b)==W*H*3: last=b
                else: print('short clip',c[0],f-f0,f1-f0) if f==f1-1 else 0
                enc.stdin.write(over(base(Image.frombytes('RGB',(W,H),last),f/FPS,c),f/FPS).tobytes())
            src.kill(); enc.stdin.close(); enc.wait(); return o
        with Pool(int(__import__('os').environ.get('J','4'))) as p: L=p.map(seg,[(i,c,n) for i,(c,n) in enumerate(zip(CUT,CUT[1:]))],1)
        open(OUT+'.txt','w').write(''.join(f"file '{x}'\n" for x in L))
        subprocess.run(['ffmpeg','-v','error','-y','-f','concat','-safe','0','-i',OUT+'.txt','-i','/tmp/ed/mix.wav','-map','0:v','-map','1:a','-c:v','libx264','-preset','medium','-crf','18','-maxrate','14M','-bufsize','20M','-pix_fmt','yuv420p','-c:a','aac','-b:a','192k','-shortest','-movflags','+faststart',OUT],check=True)
        for x in L: __import__('os').remove(x)
