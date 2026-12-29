# the dragon's cave: a hall under the windmill fields, carved out of deepslate with rough walls, crystal and glowing veins
import math,random
random.seed(7); C=(-676,-24,-134); RX,RY,RZ=26,13,30
def build():
    o=[]; c=lambda s:o.append("cmd execute in minecraft:overworld run "+s); X,Y,Z=C
    for y0 in range(Y-17,Y+19,6):
        for x0 in range(X-32,X+32,32):
            for z0 in range(Z-36,Z+36,36): c(f"fill {x0} {y0} {z0} {x0+31} {min(y0+5,Y+19)} {z0+35} minecraft:deepslate")
    def n(a,b,k): return math.sin(a*.31+k)*.5+math.sin(b*.27+k*2.1)*.5+math.sin((a+b)*.17+k*3.7)*.6
    for y in range(-9,RY+1):
        for x in range(-RX,RX+1):
            v=1-(x/RX)**2-(max(y,0)/RY)**2
            if v<=0: continue
            hz=RZ*math.sqrt(v); a=int(-hz*(1+.10*n(x,y,1)))+random.choice((0,0,1)); b=int(hz*(1+.10*n(x,y,4)))-random.choice((0,0,1))
            f=-7+int(1.1*n(x,0,2)+1) if abs(x)>9 else -7
            if y<f or b-a<3: continue
            c(f"fill {X+x} {Y+y} {Z+a} {X+x} {Y+y} {Z+b} minecraft:air")
    F=Y-8
    for i in range(420):
        x,z=random.randint(-24,24),random.randint(-28,28); c(f"execute if block {X+x} {F} {Z+z} minecraft:deepslate if block {X+x} {F+1} {Z+z} minecraft:air run setblock {X+x} {F} {Z+z} minecraft:"+random.choice(("tuff","cobbled_deepslate","smooth_basalt","tuff","blackstone")))
    # stone teeth from floor and roof, along the sides
    for i in range(46):
        s=random.choice((-1,1)); x=s*random.randint(11,22); z=random.randint(-25,25); h=random.randint(2,6)
        for r,hh in ((1,h//2),(0,h)): c(f"fill {X+x-r} {F} {Z+z-r} {X+x+r} {F+hh} {Z+z+r} minecraft:"+random.choice(("deepslate","tuff")))
        x=random.randint(-20,20); z=random.randint(-25,25); h=random.randint(2,5); top=Y+int(RY*math.sqrt(max(.02,1-(x/RX)**2-(z/RZ)**2)))+1
        c(f"fill {X+x-1} {top-h//2} {Z+z-1} {X+x+1} {top+2} {Z+z+1} minecraft:deepslate"); c(f"fill {X+x} {top-h} {Z+z} {X+x} {top+2} {Z+z} minecraft:tuff")
    # crystals and veins of light that run towards the dragon
    for i in range(26):
        s=random.choice((-1,1)); x=s*random.randint(10,21); z=random.randint(-22,24)
        c(f"setblock {X+x} {F} {Z+z} minecraft:amethyst_block"); c(f"execute if block {X+x} {F+1} {Z+z} minecraft:air run setblock {X+x} {F+1} {Z+z} minecraft:amethyst_cluster")
    for k in range(5):
        x,z=random.randint(-18,18),-26
        while z<16:
            c(f"execute unless block {X+x} {F} {Z+z} minecraft:air run setblock {X+x} {F} {Z+z} minecraft:"+random.choice(("ochre_froglight","ochre_froglight","raw_gold_block")))
            if random.random()<.55: x+=(1 if x<0 else -1) if random.random()<.75 else random.choice((-1,1))
            else: z+=1
    for i in range(12): c(f"setblock {X+random.randint(-16,16)} {F+random.randint(5,9)} {Z+random.randint(-18,20)} minecraft:light[level=6] keep")
    c("kill @e[type=item]"); return o
