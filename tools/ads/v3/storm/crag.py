# the storm peak: a bare spire of rock high over the windmill, its foot lost in the rain
import math,random
random.seed(11); C=(-676,150,-250)
def build():
    o=[]; c=lambda s:o.append("cmd execute in minecraft:overworld run "+s); X,Y,Z=C
    for y in range(0,-46,-1):
        r=5.6+(-y)**1.12*.42
        for x in range(-int(r)-4,int(r)+5):
            def edge(s,k):
                v=r*r-x*x
                return None if v<0 else s*math.sqrt(v)+1.5*math.sin(x*.7+y*.5+k)+1.1*math.sin(y*.9+k*2+x*.23)
            a,b=edge(-1,1),edge(1,4)
            if a is None or b-a<1: continue
            c(f"fill {X+x} {Y+y} {Z+int(a)} {X+x} {Y+y} {Z+int(b)} minecraft:"+("stone" if y<0 else random.choice(("stone","andesite","stone","cobblestone"))))
    for i in range(70):
        x,z=random.randint(-5,5),random.randint(-5,5)
        if math.hypot(x,z)<5.6: c(f"execute if block {X+x} {Y} {Z+z} minecraft:stone run setblock {X+x} {Y} {Z+z} minecraft:"+random.choice(("tuff","gravel","mossy_cobblestone","andesite","deepslate")))
    for x,z,h in ((-6,3,2),(5,5,3),(6,-2,1),(-5,-5,1),(-4,6,4),(7,3,1)): c(f"fill {X+x} {Y-1} {Z+z} {X+x} {Y+h} {Z+z} minecraft:stone"); c(f"setblock {X+x} {Y+h+1} {Z+z} minecraft:lightning_rod") if h in(1,4) else c(f"setblock {X+x} {Y+h+1} {Z+z} minecraft:stone_slab")
    return o
