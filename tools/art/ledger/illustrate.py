"""Build FairyCraft's original pixel-art ledger, practice plates and bound foci."""
import json
import math
import random
from pathlib import Path
from PIL import Image, ImageDraw

assets=Path(__file__).resolve().parents[3]/'common/src/main/resources/assets/arcaneguilds'
gui=assets/'textures/gui'
gui.mkdir(parents=True,exist_ok=True)
rng=random.Random(713)
paper=Image.new('RGB',(480,256),'#51372d')
d=ImageDraw.Draw(paper)
for y in range(256):
    d.line((0,y,480,y),fill=rng.choice(['#4c322b','#583c2f','#51372d']))
d.rounded_rectangle((3,3,476,251),4,fill='#ac8655',outline='#291e1d',width=2)
d.rectangle((7,24,472,246),fill='#e3c99c',outline='#6d4c35',width=2)
d.rectangle((9,26,470,242),outline='#b89a70')
for _ in range(1600):
    x=rng.randrange(10,470); y=rng.randrange(27,242)
    d.point((x,y),rng.choice(['#dac197','#e9d1aa','#dcc39a']))
d.rectangle((5,4,474,23),fill='#4d332b')
for x in [8,468]:
    for y in [8,239]:
        d.ellipse((x-3,y-3,x+3,y+3),fill='#c8a663',outline='#745633')
# Original guild-house watermark.
for x,h in [(297,14),(314,19),(333,13),(353,21),(379,16),(404,19),(430,15)]:
    d.rectangle((x,239-h,x+20,239),fill='#dac09a')
    d.polygon([(x-3,239-h),(x+10,229-h),(x+23,239-h)],fill='#d6bb93')
paper.save(gui/'magnolia.png')
ink='#514439';lite='#f6e4bd'
colors=['#69aabe','#508bab','#a15abb','#78a28c','#d8a647','#958374','#93a8b2','#9b73ab','#779694','#787682','#a46e91']
schools=['ice_make','water','fire','wind','lightning','earth','sword_magic','card_magic','guns_magic','beast','demon']
for n,school in enumerate(schools):
    sheet=Image.new('RGB',(144,34),'#f0dcb7')
    for beat in range(3):
        im=Image.new('RGB',(48,34),'#f1ddbb')
        b=ImageDraw.Draw(im);c=colors[n]
        b.rectangle((0,0,47,33),outline='#bba27e')
        b.line((3,28,45,28),fill='#bfab8f');b.ellipse((4,26,18,29),fill='#cbbb9d')
        b.rectangle((7,12,12,17),fill='#b38a66',outline=ink)
        b.rectangle((7,18,13,24),fill='#846e5f',outline=ink)
        b.line((8,24,7,27),ink,2);b.line((12,24,15,27),ink,2)
        b.line((12,18,16,19-beat),ink,2)
        x=17+beat*5
        if n==0:
            r=4+beat*2
            for i in range(6):
                a=i*math.pi/3;xx=x+math.cos(a)*r*.5;yy=17+math.sin(a)*r*.7
                b.ellipse((xx-3,yy-4,xx+3,yy+4),fill=c,outline=ink)
            if beat==2:b.line((43,17,33,17),ink,2)
        elif n==1:
            for j in range(3):b.arc((x-3+j*3,8+j*2,x+9+j*2,24+j),280,95,fill=c,width=2)
        elif n==2:
            for j in range(5):
                xx=x+3+(j%2)*3; yy=17+(j-2)*(1+beat)
                b.polygon([(xx-5,yy+1),(xx+1,yy-2),(xx+3,yy),(xx+1,yy+2)],fill=c);b.point((xx+1,yy),lite)
        elif n in (3,8):
            for j in range(3):b.arc((x+j*3,8+j,x+j*3+6,25-j),45,335,fill=c,width=2)
            if n==8:b.line((13,17,19,15),ink,2);b.line((13,19,19,19),ink,2)
        elif n in (4,7):
            if n==7:
                for j in range(beat+1):b.rectangle((17+j*3,7+j,21+j*3,14+j),outline=ink,fill=c)
            if n==4 or beat==2:b.line([(x-4,17),(x+2,13),(x,19),(x+7,15),(x+5,20),(x+14,14)],fill=c,width=2)
        elif n==5:
            for j in range(4):b.polygon([(24+j*4,27),(25+j*4,24-beat*4-(j%2)*3),(28+j*4,27)],fill=c,outline=ink)
        elif n==6:
            for j in range(3+beat):
                xx=4+j*4;b.line((xx,14,xx-3,7-j%2*3),c,2);b.line((xx-2,14,xx+1,13),ink)
            if beat==2:b.arc((18,9,37,26),295,100,fill=c,width=2)
        elif n==9:
            b.polygon([(11,16),(16,14),(20+beat,16),(21+beat,21),(16,23),(12,20)],fill=c,outline=ink)
        elif n==10:
            b.polygon([(8,19),(3,9),(2,21),(5,18),(8,23)],fill=c,outline=ink)
            b.polygon([(12,19),(20,8),(22,22),(17,17),(13,24)],fill=c,outline=ink)
            if beat==2:b.ellipse((23,14,32,23),fill='#693c64',outline=ink)
        sheet.paste(im,(beat*48,0))
    sheet.save(gui/(school+'.png'))
for item in ['heavens_wheel_blade','cana_magic_deck','alzack_focus','bisca_focus']:
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    if item=='heavens_wheel_blade':
        d.polygon([(6,25),(9,20),(25,3),(28,1),(26,8),(12,24)],fill='#acccdc',outline='#364b62')
        d.line((11,21,25,6),fill='#f3f4de');d.line((6,18,15,26),fill='#d0ac61',width=2);d.line((4,29,10,23),fill='#845c40',width=3)
    elif item=='cana_magic_deck':
        for j,col in enumerate(['#935c83','#6e709e','#b7974d']):
            x=4+5*j;y=7-j;d.rounded_rectangle((x,y,x+12,y+19),2,fill=col,outline='#3c3347')
            d.polygon([(x+6,y+4),(x+9,y+9),(x+6,y+14),(x+3,y+9)],outline='#f3df9e')
    else:
        for j in range(2 if item=='alzack_focus' else 1):
            y=4+j*10;d.polygon([(2,y+11),(5,y+5),(13,y+5),(21,y+1),(29,y),(26,y+5),(12,y+10),(8,y+10),(7,y+15)],fill='#739ba6',outline='#3b4453')
            d.line((12,y+7,24,y+2),fill='#ddc789',width=2);d.ellipse((20,y+1,24,y+5),fill='#b479be')
    im.save(assets/'textures/item'/(item+'.png'))
    (assets/'models/item'/(item+'.json')).write_text(json.dumps({'parent':'minecraft:item/handheld','textures':{'layer0':'arcaneguilds:item/'+item}},indent=2)+'\n')
