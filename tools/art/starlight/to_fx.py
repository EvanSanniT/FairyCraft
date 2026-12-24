# Turns the Starlight Lineup 1 kit (PR 185: CelestialModels.java + celestial.png) into StarlightModels.java.
# usage: python3 to_fx.py CelestialModels.java celestial.png common/src/main/java/com/arcaneguilds/magic/client/fx/StarlightModels.java
import re,sys
from PIL import Image
src=open(sys.argv[1]).read()
im=Image.open(sys.argv[2]).convert('RGB')
def cell(u,v):
    u0,v0=u//32*32,v//32*32;r=g=b=0
    for i in range(32):
        for j in range(32):
            p=im.getpixel((u0+i,v0+j));r+=p[0];g+=p[1];b+=p[2]
    return '%02X%02X%02X'%(r//1024,g//1024,b//1024)
cases=re.split(r'\n\s*case "(\w+)" -> \{',src)
out={}
for k in range(1,len(cases),2):
    name,body=cases[k],cases[k+1]
    parts=[]
    for m in re.finditer(r'addOrReplaceChild\("([\w-]+)",CubeListBuilder\.create\(\)(.*?),PartPose\.offset\(([^)]*)\)\)',body,re.S):
        pn,boxes,off=m.groups()
        bl=[]
        for b in re.finditer(r'texOffs\((\d+),(\d+)\)\.addBox\(([^)]*)\)',boxes):
            u,v=int(b.group(1)),int(b.group(2))
            nums=[float(x.rstrip('F')) for x in b.group(3).split(',')]
            bl.append(','.join('%g'%round(x,3) for x in nums[:6])+','+cell(u,v))
        o=','.join('%g'%float(x.rstrip('F')) for x in off.split(','))
        parts.append(pn+'|'+o+'|'+';'.join(bl))
    out[name]=parts
ids=["leo","aquarius","aries","taurus","gemini","cancer","virgo","libra","scorpio","sagittarius","capricorn","pisces","ophiuchus","lyra","pyxis","horologium"]
assert sorted(out)==sorted(ids),out.keys()
n=sum(len(p.split('|')[2].split(';')) for v in out.values() for p in v)
print('boxes',n,{k:sum(len(p.split('|')[2].split(';')) for p in v) for k,v in out.items()},file=sys.stderr)
J=['package com.arcaneguilds.magic.client.fx;','',
'/**',
' * The Starlight Lineup 1 companion bodies (tools/art/starlight, PR 185), as plain coloured boxes. Generated from',
' * tools/art/starlight/CelestialModels.java and celestial.png by tools/art/starlight/to_fx.py: do not edit by hand.',
' * Each model is a list of parts, "name|pivotX,pivotY,pivotZ|box;box;...", and each box',
' * "x,y,z,w,h,d,RRGGBB" in Minecraft model units (1/16 block, Y down, feet at Y 24, front towards -Z), the colour',
' * being the flat swatch of celestial.png the box\'s UV sat on.',
' */',
'public final class StarlightModels {','    private StarlightModels() {}','',
'    public static final String[] IDS = {'+', '.join('"%s"'%i for i in ids)+'};','',
'    static String[] raw(int id) {','        return switch (id) {']
for i,k in enumerate(ids):
    J.append('            case %d -> new String[] {  // %s'%(i,k))
    for p in out[k]:
        J.append('                "%s",'%p)
    J.append('            };')
J+=['            default -> new String[0];','        };','    }','}']
open(sys.argv[3],'w').write('\n'.join(J)+'\n')
