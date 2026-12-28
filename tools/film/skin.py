# original hero: messy dark-crimson hair, amber eyes, open white-and-black mage coat, orange sash
from PIL import Image
import random
random.seed(4)
im=Image.new('RGBA',(64,64),(0,0,0,0)); P=im.putpixel
def c(h,j=0):
    r,g,b=int(h[:2],16),int(h[2:4],16),int(h[4:],16); d=random.randint(-j,j); return tuple(max(0,min(255,v+d)) for v in(r,g,b))+(255,)
def rect(x,y,w,h,col,j=5):
    for a in range(x,x+w):
        for b in range(y,y+h): P((a,b),c(col,j))
SK='f0c3a0';SK2='dba883';H='6e1f2a';H2='8e2c36';H3='4d141e';CO='232738';CO2='2f354b';TR='e8a33a';SH='f2efe8';SA='e8622a';PA='3a3f52';BO='5a3a28';BO2='43291b'
# head: top 8,0 bottom 16,0; right 0,8 front 8,8 left 16,8 back 24,8
rect(8,0,8,8,H,10); rect(16,0,8,8,SK2,3)
for x in (0,8,16,24): rect(x,8,8,8,SK if x!=24 else H,4)
rect(24,8,8,8,H,10); rect(0,8,8,4,H,9); rect(16,8,8,4,H,9); rect(0,12,3,4,H3,6); rect(21,12,3,4,H3,6)
rect(8,8,8,2,H,9)
for x,y in ((8,10),(9,10),(11,10),(13,10),(15,10),(8,11),(15,11),(12,10)): P((x,y),c(H2,6))
for y,k,w in((12,'d98a1c','ffffff'),(13,'a85f12','f0ebe6')):
    P((9,y),c(w));P((10,y),c(k));P((13,y),c(k));P((14,y),c(w))
for x in (9,10,13,14): P((x,11),c(H3))
rect(11,14,2,1,'b9745a',2); rect(8,15,8,1,SK2,3)
# hat layer: spiky fringe
for x in range(40,48):
    for y in range(0,8):
        if random.random()<.75: P((x,y),c(H2,10))
for ox in (32,40,48,56):
    for x in range(ox,ox+8):
        n={32:5,40:2,48:5,56:7}[ox]+random.randint(-1,1)
        for y in range(8,8+n): P((x,y),c(H2 if random.random()<.45 else H,8))
for x,y in ((41,11),(44,10),(44,11),(47,11),(47,12),(40,12)): P((x,y),c(H2,6))
# body 16,16: right16,20 front20,20 left28,20 back32,20
rect(20,16,8,4,CO); rect(28,16,8,4,PA)
rect(16,20,4,12,CO); rect(28,20,4,12,CO); rect(32,20,8,12,CO)
rect(20,20,8,12,SH,4); rect(23,20,2,3,SK,3)
rect(20,20,2,12,CO2); rect(26,20,2,12,CO2)
for y in range(20,32): P((21,y),c(TR,5)); P((26,y),c(TR,5))
rect(16,28,4,2,SA,8); rect(20,28,8,2,SA,8); rect(28,28,4,2,SA,8); rect(32,28,8,2,SA,8); P((23,28),c(TR));P((24,28),c(TR));P((23,29),c(TR));P((24,29),c(TR))
rect(20,30,8,2,PA); 
# back emblem: flame drop
for x,y in ((35,21),(36,21),(35,22),(36,22),(34,23),(35,23),(36,23),(37,23),(34,24),(35,24),(36,24),(37,24),(34,25),(37,25),(35,26),(36,26)): P((x,y),c(SA if (x+y)%3 else TR,6))
P((35,25),c(TR));P((36,25),c(TR))
# jacket layer body 16,36: coat tails + collar
for ox,w in ((16,4),(28,4),(32,8)):
    rect(ox,46,w,2,CO2,4)
rect(20,36,2,4,CO2,4); rect(26,36,2,4,CO2,4); rect(32,36,8,1,TR,5); rect(20,36,2,1,TR,5); rect(26,36,2,1,TR,5)
def arm(x,y,ly):
    rect(x+4,y,4,4,CO2); rect(x+8,y,4,4,SK)
    rect(x,y+4,16,12,CO2,5); rect(x,y+9,16,1,TR,6); rect(x,y+10,16,6,SK,4); rect(x,y+13,16,1,SA,6)
arm(40,16,0); arm(32,48,0)
def leg(x,y):
    rect(x+4,y,4,4,PA); rect(x+8,y,4,4,BO2); rect(x,y+4,16,12,PA,5); rect(x,y+12,16,4,BO,6); rect(x,y+12,16,1,TR,6)
leg(0,16); leg(16,48)
# trouser layer: coat tails over the thighs
rect(12,36,4,5,CO,4); rect(0,36,4,5,CO,4); rect(12,52,4,5,CO,4); rect(8,52,4,5,CO,4)
im.save('/home/user/FairyCraft/neoforge/run-film/hero.png')
