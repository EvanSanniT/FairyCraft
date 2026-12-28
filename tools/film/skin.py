# Natsu skin, painted here: pink spiky hair, scaled scarf, open black waistcoat with gold trim, white trousers, sandals
from PIL import Image
import random
random.seed(7)
im=Image.new('RGBA',(64,64),(0,0,0,0)); P=im.putpixel
def c(h,j=0):
    d=random.randint(-j,j); return tuple(max(0,min(255,int(h[i:i+2],16)+d)) for i in(0,2,4))+(255,)
def rect(x,y,w,h,col,j=4):
    for a in range(x,x+w):
        for b in range(y,y+h): P((a,b),c(col,j))
SK='f3c39c';SK2='dda67d';H='f0849e';H1='ff9fb4';H2='cf5f7e';BK='1f1f27';BK2='2d2d38';GO='e3b04b';SC='f4efdf';SC2='c9c0aa';WH='f3f0e8';WH2='d6d1c4';SA='6b4630'
# head
rect(8,0,8,8,H,9); rect(16,0,8,8,SK2,2)
for x in (0,16): rect(x,8,8,8,SK,3); rect(x,8,8,4,H,8)
rect(0,12,3,2,H,8); rect(21,12,3,2,H,8); rect(24,8,8,8,H,9); rect(8,8,8,8,SK,2)
rect(8,8,8,2,H,8)
for x in (8,10,11,13,15): P((x,10),c(H,6))
for x in (9,10,13,14): P((x,11),c('b5496a'))
for y in (12,13): 
    P((9,y),c('ffffff'));P((10,y),c('2b2a1f' if y==12 else '4b4a2f'));P((13,y),c('2b2a1f' if y==12 else '4b4a2f'));P((14,y),c('ffffff'))
rect(10,14,4,1,'fffaf2',1); P((10,14),c('b06a50')); P((13,14),c('b06a50')); rect(8,15,8,1,SK2,2)
# hair layer: big spikes on every side
for x in range(40,48):
    for y in range(8): 
        if (x*3+y*5)%7!=0: P((x,y),c(H1 if (x+y)%3==0 else H,8))
F=[3,4,2,1,3,2,4,3]; S=[5,4,6,5,4,6,5,4]; B=[7,6,8,7,6,8,7,6]
for ox,L in ((32,S),(40,F),(48,S[::-1]),(56,B)):
    for i,n in enumerate(L):
        for k in range(n): P((ox+i,8+k),c(H2 if k==n-1 else H1 if (i+k)%4==0 else H,6))
# body: bare chest under an open waistcoat
rect(20,16,8,4,BK); rect(28,16,8,4,BK); rect(16,20,4,12,BK); rect(28,20,4,12,BK); rect(32,20,8,12,BK)
rect(20,20,8,12,SK,3); rect(20,20,2,10,BK); rect(26,20,2,10,BK)
for y in range(20,30): P((21,y),c(GO,5)); P((26,y),c(GO,5))
P((23,25),c(SK2));P((24,25),c(SK2)); 
for y in (24,26,28): P((22,y),c(SK2)); P((25,y),c(SK2))
P((23,27),c(SK2));P((24,27),c(SK2)); rect(16,29,24,1,GO,5); rect(20,29,8,1,SK2,2); rect(16,30,24,2,SA,5); rect(23,30,2,2,GO,4)
# scarf on the outer layer, with a long end down the back
def scale(x,y): P((x,y),c(SC2 if (x+2*y)%4==0 else SC,4))
for x in range(16,40):
    for y in range(36,39): scale(x,y)
for x in range(20,36):
    for y in range(32,36): scale(x,y)
for x in (33,34):
    for y in range(39,47): scale(x,y)
for x in (25,26):
    for y in range(39,42): scale(x,y)
# waistcoat tails
def leg(x,y,ox,oy):
    rect(x+4,y,4,4,WH); rect(x+8,y,4,4,SA); rect(x,y+4,16,8,WH,4)
    for a in range(x,x+16,3): rect(a,y+5,1,6,WH2,3)
    rect(x,y+11,16,1,BK,3); rect(x,y+12,16,2,SK,3); rect(x,y+14,16,2,SA,5); P((x+5,y+14),c(SK)); P((x+6,y+14),c(SK))
    rect(ox,oy+4,16,4,BK2,3); rect(ox,oy+8,16,1,GO,5); rect(ox+5,oy+4,2,5,WH,3)
leg(0,16,0,32); leg(16,48,0,48)
def arm(x,y):
    rect(x+4,y,4,4,SK); rect(x+8,y,4,4,SK2); rect(x,y+4,16,12,SK,3); rect(x,y+15,16,1,SK2,2)
arm(40,16); arm(32,48)
rect(40,28,16,2,BK,3)          # wristband, right arm
for x,y in ((41,21),(42,21),(41,22),(42,22),(43,22),(42,23),(41,24)): P((x,y),c('c23a34',5))   # red mark on the shoulder
im.save('/home/user/FairyCraft/neoforge/run-film/hero.png')
