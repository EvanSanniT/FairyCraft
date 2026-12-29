# film15.py <out> <parts...>: every take of "Empty Seats"
import sys,random,json,math; sys.path.insert(0,"D:/FairyCraft/workshop/story12"); from lib import *; import lib
random.seed(15)
AX,AY,AZ=4000,150,4000; CX,CZ=AX+28,AZ+28; O="cmd execute in minecraft:overworld run "
FEED=["cmd effect clear @p minecraft:hunger","cmd effect give @p resistance infinite 4 true","cmd effect give @p saturation 1 20 true"]
S["es"]=("any","x",1,(AX+28,AY+2,AZ+19.5),0,1500,None)
def tidy(f): f.w("cmd kill @e[tag=foe]","cmd kill @e[type=arcaneguilds:story_mage]","cmd kill @e[type=item]","cmd kill @e[type=experience_orb]",*FEED)
def me(f,back=0,side=0,yaw=None): tidy(f); f.alone(back,side,yaw)
def mob(f,kind,fwd,side=0,up=0,scale=1,ai=False,yaw=180,tag="foe",extra=""):
    x,y,z=f.spot(fwd,side,up); f.w(O+f'summon arcaneguilds:{kind} {x} {y} {z} {{Tags:["foe","{tag}"],{"" if ai else "NoAI:1b,"}PersistenceRequired:1b,Silent:0b,Rotation:[{yaw}f,0f]{extra}}}',f"cmd execute as @e[tag={tag}] run attribute @s minecraft:generic.scale base set {scale}",f"cmd team join film @e[tag=foe]")
def kill(tag="foe"): return f"cmd execute as @e[tag={tag}] run damage @s 5000 minecraft:player_attack by @p"
def hush(on): return "cmd tag @p add quiet"
def arena(f):
    f.w("cmd gamemode spectator @p",O+f"tp @p {CX} {AY+12} {CZ} 0 0","wait 60",O+f"place template arcaneguilds:story/domus_flau_arena {AX} {AY} {AZ}","wait 20")
    # the way in: a dark arch through the seats, straight ahead of him
    b=lambda x1,y1,z1,x2,y2,z2,w:f.w(O+f"fill {AX+x1} {AY+y1} {AZ+z1} {AX+x2} {AY+y2} {AZ+z2} {w}")
    b(23,2,47,32,9,55,"polished_blackstone_bricks"); b(24,2,46,31,8,54,"air"); b(23,2,46,23,9,46,"polished_blackstone_bricks"); b(32,2,46,32,9,46,"polished_blackstone_bricks"); b(23,9,46,32,9,46,"gold_block"); b(24,2,54,31,8,54,"black_concrete"); b(24,1,46,31,1,54,"blackstone"); b(24,8,46,24,8,46,"polished_blackstone_bricks"); b(31,8,46,31,8,46,"polished_blackstone_bricks")
    f.w("wait 20","cmd gamemode survival @p","school sky_god_slayer","empty off",O+"gamerule mobGriefing false")
SEATS=[s for s in json.load(open("D:/FairyCraft/workshop/games/seats.json")) if s[1]>=3 and s[3]!="gold_block" and not (21<=s[0]<=34 and s[2]>44)]
def crowd(f,mood="DANCE",share=.62):
    f.w("cmd kill @e[tag=folk]","wait 3")
    for x,y,z,_,r in SEATS:
        if random.random()<share: f.w(f"folk {AX+x+.5+random.uniform(-.14,.14):.2f} {AY+y} {AZ+z+.5+random.uniform(-.14,.14):.2f} {math.degrees(math.atan2(-(CX-AX-x-.5),CZ-AZ-z-.5))+random.uniform(-9,9):.0f} {mood}")
    f.w("wait 10")
OPEN="cam me 110 -26 11.5 .5 72 4.4 -10 9.2 .5 72 4.4"
def t(f,n): f.w(f"cmd time set {n}")
def opening(f):
    t(f,1500); f.arrive(); me(f); f.w("face 0 -6"); f.rec("open",OPEN,"wait 104")
    f.rec("open2",f"fly 110 {CX-17} {AY+8} {CZ+14} {CX} {AY+3} {CZ-8} 66 {CX-9} {AY+6} {CZ+17} {CX} {AY+3} {CZ-8} 66","wait 104")
def day1(f):
    t(f,1200)
    def wolves(d=(23,24.5,24),ai=True):
        for i,(fw,sd) in enumerate(zip(d,(-1.6,.2,1.8))): mob(f,"dire_wolf",fw,sd,scale=1.7,ai=ai,tag=f"w{i}")
    me(f); wolves(); f.rec("d1gate",low(80,-14,-8,6.4,.4,66,2.4),"wait 74")
    me(f); wolves((17,18,16.5)); f.rec("d1run",f"cam {CX},{AY+2.4},{AZ+36} 60 20 6 .4 70 .2 34 6 .4 70 .2","wait 54")
    me(f); wolves((8,9.5,9)); f.rec("d1cast",view(70,-24,-14,7.2),"wait 1\ncast sky_gods_black_gale\nwait 9\n"+kill("w1")+"\nwait 54")
    me(f); wolves((5,30,4.6)); f.rec("d1hit",view(70,22,12,6.4),"wait 14\nlie on\nwait 50",1); f.w("lie off")
    me(f); f.w("face 0 0","lie on"); f.rec("d1down","cam me 90 -34 5.4 3.2 70 1.4 -24 5 3 70 1.4","wait 44\nlie off\nface 0 -14\nwait 40"); f.w("lie off")
    me(f); f.w("face 0 26"); f.rec("d1up",front(90,196,184,3.4,.1,54,.5),"wait 20\nface 0 -16\nwait 64")
def view(t,a=-14,b=-8,d=7,h=.8,f=72,up=3): return f"cam me {t} {a} {d*1.05:.2f} {h} {f} {up} {b} {d*.97:.2f} {h} {f} {up+.1}"
def side(t,a=-74,b=-66,d=9,h=1,f=66,up=2.4): return f"cam me {t} {a} {d} {h} {f} {up} {b} {d*.94:.2f} {h} {f} {up}"
def day3(f):
    t(f,5200)
    me(f); mob(f,"golem",9,scale=2.1,ai=True); f.rec("d3walk",low(80,-16,-10,6.4,.3,72,3.6),"wait 74")
    me(f); mob(f,"golem",4.4,scale=2.1,ai=True); f.rec("d3swing",view(80,24,14,8,.6,72,3.4),"wait 8\nkeys d sprint sneak\nwait 9\nhand off\nface -34 0\nwait 3\ncast sky_gods_feather\nwait 11\n"+kill()+"\nwait 40",1)
    me(f); mob(f,"golem",6,scale=2.1); f.rec("d3blade",side(80),"wait 3\ncast sky_gods_feather\nwait 11\n"+kill()+"\nwait 56")
    me(f); mob(f,"golem",6,scale=2.1); f.rec("d3blade2",view(80,-30,-18,8,.5,74,3.4),"wait 3\ncast sky_gods_feather\nwait 11\n"+kill()+"\nwait 56")
    me(f); mob(f,"golem",6,scale=2.1); f.rec("d3stand",front(90,160,176,4.4,.2,60,1.2),kill()+"\nwait 84")
def day6(f):
    t(f,11900)
    me(f); mob(f,"harpy",7,0,3.4,scale=1.9); f.rec("d6harpy",view(80,-26,-16,7.6,.2,76,4),"wait 3\ncast pool_b_sky_gods_black_rainsquall\nwait 13\n"+kill()+"\nwait 54")
    me(f); mob(f,"harpy",6,0,3.4,scale=1.9); f.rec("d6harpy2",side(80,-80,-70,9,.4,72,3.4),"wait 3\ncast pool_b_sky_gods_black_rainsquall\nwait 13\n"+kill()+"\nwait 54")
    me(f); mob(f,"ogre",4,scale=1.9); f.rec("d6ogre",side(80,-76,-64,10,.6,74,4),"wait 3\ncast heavenly_gods_dance\nwait 11\n"+kill()+"\nwait 56")
    me(f); mob(f,"ogre",4.6,scale=1.9); f.rec("d6ogre2",view(80,28,18,9.4,.4,78,4.6),"wait 3\ncast heavenly_gods_dance\nwait 11\n"+kill()+"\ncmd execute as @e[tag=foe] run data merge entity @s {Motion:[0d,1.1d,.5d]}\nwait 56")
    me(f); mob(f,"weretiger",7.5,0,scale=1.7,ai=True); f.rec("d6tiger",view(80,-24,-14,7,.4,74,3.2),"cast heavenly_gods_boreas\nwait 11\n"+kill()+"\nwait 56",1)
    me(f); mob(f,"weretiger",6.5,0,scale=1.7,ai=True); f.rec("d6tiger2",side(80,74,64,9,.8,68,2.6),"cast heavenly_gods_boreas\nwait 11\n"+kill()+"\nwait 56",1)
    me(f); mob(f,"gate_demon",7,scale=1.9); f.rec("d6demon",view(90,20,10,7.6,.4,74,3.8),"wait 14\ncast sky_gods_bellow\nwait 11\n"+kill()+"\nwait 58")
    me(f); mob(f,"gate_demon",6.5,scale=1.9); f.rec("d6demon2",side(90,-72,-62,9.4,.6,70,3),"wait 14\ncast sky_gods_bellow\nwait 11\n"+kill()+"\nwait 58")
    me(f); f.w("face 0 0"); f.rec("d6calm",front(90,166,182,3.4,.1,52,.4),"wait 84")
def fall(n,dy,dz): return "\n".join([f"cmd execute as @e[tag=foe] at @s run tp @s ~ ~{dy} ~{dz}\nwait 1"]*n)
def games(f):
    t(f,5200); f.arrive(); f.w(O+"kill @e[tag=folk]"); crowd(f); me(f); f.w("face 0 -6"); f.rec("gopen",OPEN,"wait 104")
    f.rec("gcrowd",f"fly 90 {CX+4} {AY+7.6} {CZ+14} {CX+17} {AY+7.4} {CZ+20} 58 {CX+1} {AY+7.6} {CZ+15.5} {CX+15} {AY+7.4} {CZ+22} 58","wait 84")
    me(f); mob(f,"wyvern",26,0,34,scale=4.2); f.w("mood CALM"); f.rec("gdive",low(90,-20,-12,6.6,.2,76,5),"wait 4\n"+fall(26,-1.05,-.62)+"\nwait 50")
    me(f); mob(f,"wyvern",9,0,7,scale=4.2); f.rec("gface",front(90,166,178,3.2,-.1,54,.5),fall(20,-.06,-.1)+"\nwait 60")
    for n,c in (("gwings",view(100,-26,-16,10,.4,78,5)),("gwings2",side(100,-78,-68,13,1.2,74,5)),("gwings3","cam me 100 28 15 6 70 3 20 14 6 70 3")):
        me(f); mob(f,"wyvern",10,0,8,scale=4.2); f.w("mood CALM"); f.rec(n,c,"wait 2\ncast item_sky_god_slayer_onyx_skyburst\n"+fall(12,-.3,-.18)+"\n"+kill()+"\nwait 10\nmood DANCE\nwait 64")
    me(f); f.w("mood DANCE","face 0 0"); f.rec("gwin",front(110,150,176,5.4,-.1,64,2.4),"wait 20\nface 0 -10\nwait 84")
    f.rec("gwin2","cam me 110 20 16 7 66 3 34 13 5 66 3","wait 104")
W="item_sky_god_slayer_onyx_skyburst"
def retakes(f):
    t(f,11900)
    for n,c,d in (("d6demon3",view(90,-24,-14,7.6,.4,74,3.8),7),("d6demon4",side(90,-74,-64,8.6,.6,70,3),6)):
        me(f); mob(f,"gate_demon",d,scale=1.9); f.rec(n,c,"wait 14\ncast sky_gods_bellow\nwait 11\ncmd kill @e[tag=foe]\nwait 58")
    t(f,5200); f.arrive(); f.w(O+"kill @e[tag=folk]"); crowd(f)
    for n,c in (("gwings4",view(100,-26,-16,7.4,.2,80,4.6)),("gwings5",side(100,-78,-68,11,1.2,74,4.6)),("gwings6","cam me 100 24 13 5.2 .1 78 4.4 17 5 .1 78 4.4"),("gwings7",front(100,150,164,5.6,-.3,78,3))):
        me(f); f.w("face 0 0",f"prepare {W}"); mob(f,"wyvern",8,0,8,scale=4.2); f.w("mood CALM"); f.rec(n,c,fall(6,-.35,-.1)+f"\ncast {W}\n"+fall(11,-.35,-.1)+"\ncmd kill @e[tag=foe]\nwait 10\nmood DANCE\nwait 64")
def ending(f):
    f.w("cmd kill @e[tag=folk]"); tidy(f); t(f,700); f.w("cmd gamemode spectator @p",O+f"tp @p {CX} {AY+20} {CZ} 0 40","wait 40")
    f.rec("end",f"fly 130 {CX-3} {AY+5.2} {CZ-19} {CX} {AY+5.6} {CZ+10} 70 {CX} {AY+4.4} {CZ-15} {CX} {AY+5.4} {CZ+10} 70","wait 124"); f.w("cmd gamemode survival @p")
TX,TZ=-437,862
def rocket(dx,dy,dz,c,shape="large_ball"): return f'cmd execute at @p run summon firework_rocket ~{dx} ~{dy} ~{dz} {{LifeTime:14,FireworksItem:{{id:"minecraft:firework_rocket",count:1,components:{{"minecraft:fireworks":{{flight_duration:1,explosions:[{{shape:"{shape}",colors:[I;{c}],has_trail:1b,has_twinkle:1b}}]}}}}}}}}'
def show(n,every=9):
    o=[]
    for i in range(n): o.append(rocket(random.randint(-16,16),random.randint(8,13),random.randint(-16,16),random.choice((16761904,16728128,5832704,9109759,16777215)))+f"\nwait {every}")
    return "\n".join(o)
def party(f):
    f.w("empty off","leave","cmd kill @e[tag=folk]","cmd time set 13700","cmd gamemode spectator @p",O+f"tp @p {TX} 90 {TZ} 0 30","wait 120","cmd fc town stop","wait 5","cmd fc town festival quest_village","wait 120","cmd gamemode survival @p",O+f"execute positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ 0 0","wait 20","where","school sky_god_slayer","clear")
    f.w("cmd kill @e[type=item]",*FEED,"aim me","free","face 0 0")
    for r,n in ((2.3,9),(3.5,15),(4.8,21),(6.2,26),(7.7,30)):
        for i in range(n):
            a=math.radians(360/n*i+random.uniform(-6,6)); rr=r+random.uniform(-.25,.25); x,z=TX+.5+math.sin(a)*rr,TZ+.5+math.cos(a)*rr
            if r<7 and abs(math.degrees(a)%360-0)<0: continue
            f.w(f"folk {x:.2f} top {z:.2f} {math.degrees(math.atan2(-(TX+.5-x),TZ+.5-z)):.0f} DANCE")
    f.w("wait 20")
    f.rec("p1","cam me 120 168 3.4 2.6 62 1.2 196 3.1 2.4 62 1.2",show(12))
    f.rec("p2","cam me 120 150 10.5 5.4 60 1.6 185 8.6 4.4 60 1.6",show(12))
    f.rec("p3","cam me 120 20 9 4 64 3.4 48 7.4 3.4 64 3.4","wait 6\ncast sky_gods_dark_breeze\n"+show(12))
    f.w("power sky_god_slayer","power god_slayer_state","wait 10"); f.rec("p4","cam me 120 176 4 2.9 60 1 160 3.6 2.7 60 1","jump 2\n"+show(5)+"\njump 2\n"+show(5)); f.w("clear")
    f.rec("p5","cam me 120 -140 13 7.5 58 2.4 -110 11 6.4 58 2.4","jump 2\n"+show(12))
    f.w("cmd kill @e[tag=folk]","cmd fc town stop")
def party2(f):
    f.w("empty off","leave","cmd kill @e[tag=folk]","cmd time set 13700","cmd gamemode spectator @p",O+f"tp @p {TX} 90 {TZ} 0 30","wait 100","cmd fc town stop","wait 5","cmd fc town festival quest_village","wait 100")
    f.o+=[f"fly 20 {TX-2} 100 {TZ+29} {TX-2} 66 {TZ+30} 80 {TX-2} 100 {TZ+29} {TX-2} 66 {TZ+30} 80","wait 3","still es-top2","wait 3"]
    f.w("cmd gamemode survival @p","school sky_god_slayer","clear","empty on","wait 10","empty off")
    for k,(dx,dz) in enumerate(((-2,30),(-2,30),(-1,17))):
        X,Z=TX+.5+dx,TZ+.5+dz; yw=(180,0,0)[k]   # his back to the stage's far side: he looks away from it
        f.w("cmd kill @e[tag=folk]","cmd kill @e[type=item]",*FEED,O+f"execute positioned {X} 0 {Z} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ {yw} 0","aim me","free",f"face {yw} 0","wait 6")
        for r,n in ((2.4,9),(3.6,15),(4.9,20)):
            for i in range(n):
                a=math.radians(360/n*i+random.uniform(-6,6)); x,z=X+math.sin(a)*r,Z+math.cos(a)*r
                f.w(f"folk {x:.2f} top {z:.2f} {math.degrees(math.atan2(-(X-x),Z-z)):.0f} DANCE")
        f.w("wait 16"); f.rec(f"r{k}","cam me 110 168 3.1 1.5 62 .8 190 2.9 1.4 62 .8","jump 2\n"+show(5)+"\njump 2\n"+show(6))
        f.rec(f"r{k}b","cam me 110 150 7.6 4.4 62 1.6 176 6.6 3.8 62 1.6","jump 2\n"+show(5)+"\njump 2\n"+show(6))
    f.w("cmd kill @e[tag=folk]","cmd fc town stop")
def party3(f):
    f.w("empty off","leave","cmd kill @e[tag=folk]","cmd time set 13700","cmd gamemode spectator @p",O+f"tp @p {TX-10} 80 {TZ+3} 90 20","wait 100","cmd fc town stop","wait 5","cmd fc town festival quest_village","wait 100")
    f.o+=[f"fly 20 {TX-12} 76 {TZ+3.5} {TX-28} 68 {TZ+3.5} 80 {TX-12} 76 {TZ+3.5} {TX-28} 68 {TZ+3.5} 80","wait 3","still es-stage","wait 3"]
    X,Z=TX-26.5,TZ+3.5
    f.w("cmd gamemode survival @p","school sky_god_slayer","clear",O+f"tp @p {X} 70 {Z} -90 0","aim me","free","face -90 0","wait 30","where")
    for r in range(6):
        for i in range(11):
            f.w(f"folk {X+5+r*1.25+random.uniform(-.2,.2):.2f} top {Z-6.5+i*1.3+random.uniform(-.25,.25):.2f} {90+random.uniform(-14,14):.0f} DANCE")
    f.w("wait 16")
    def far(n,every): return "\n".join(rocket(random.randint(8,26),random.randint(9,15),random.randint(-14,14),random.choice((16761904,16728128,5832704,9109759,16777215)))+f"\nwait {every}" for _ in range(n))
    f.rec("s0","cam me 120 -16 5.2 1 72 1.6 -6 4.6 .9 72 1.6","jump 2\n"+far(12,9))
    f.rec("s1","cam me 120 22 4 .7 70 1.4 10 3.7 .7 70 1.4","wait 6\ncast sky_gods_dark_breeze\n"+far(12,9))
    f.rec("s2","cam me 120 172 9 1.6 60 1.2 184 7.6 1.4 60 1.2","jump 2\nwait 30\njump 2\nwait 84")
    f.rec("s3","cam me 120 164 3.4 .1 56 .6 178 3.1 .1 56 .6","jump 2\nwait 30\njump 2\nwait 84")
    f.w("cmd kill @e[tag=folk]","cmd fc town stop")
def reopen(f):
    f.w("cmd kill @e[tag=folk]","cmd kill @e[tag=film]","empty on"); t(f,1500); f.arrive(); me(f); f.w("face 0 -6","wait 60"); f.rec("open3",OPEN,"wait 104"); f.rec("open4",OPEN,"wait 104"); f.w("cmd gamemode survival @p")
def saved(f): f.w("cmd save-all flush","wait 40")
if __name__=="__main__":
    f=Film("es"); f.key="es"; f.setup(); arena(f)
    for p in sys.argv[2:]: globals()[p](f)
    f.save("../games/"+sys.argv[1]); print(sys.argv[1],len(f.o),"lines")
