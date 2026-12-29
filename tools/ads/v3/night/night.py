# night.py <out> <story parts...>: the takes of the overnight stories
import sys; _a=sys.argv; sys.argv=["x","y"]; exec(open("D:/FairyCraft/workshop/games/film15.py",encoding="utf-8").read().split('if __name__=="__main__"')[0]); sys.argv=_a
class Night(Film):
    dim="minecraft:overworld"; partner=0; near=.8
    def rec(s,n,cam,body,pre=3):
        """A shot from the side with somebody in front of the hero: the camera looks at the middle between them, far enough back that both are in the upright cut."""
        import re; body=re.sub(r"(?m)^shake ([\d.]+)",lambda m:"shake %.2f"%(float(m[1])*.2),body)    # a nudge, not a jump
        c=cam.split()
        if c[:2]==["cam","me"] and s.partner>1.6 and len(c)>=13 and 45<=abs(float(c[3]))<=135:
            h=min(s.partner,9)/2; x,y,z=s.spot(h); need=(h+.55)/(math.tan(math.radians(float(c[6])/2))*.5625*.95); k=min(1.4,max(1,need/float(c[4]))); c[1]=f"{x},{y+1},{z}"
            for i in (4,9): c[i]=f"{float(c[i])*k:.2f}"
            cam=" ".join(c)
        elif c[:2]==["cam","me"] and len(c)>=13 and abs(float(c[3]))<45 and 5.4<float(c[4])<11 and s.near:    # from behind: close enough to see him
            for i in (4,9): c[i]=f"{float(c[i])*s.near:.2f}"
            cam=" ".join(c)
        c=cam.split()
        if c[:2]==["cam","me"] and len(c)>=13 and float(c[4])>=4 and float(c[7])<7:    # keep the hero inside the upright cut
            for i in (3,8):
                d,fov,lift=float(c[i+1]),float(c[i+3]),float(c[i+4]); d0=d; room=lambda:fov/2-math.degrees(math.atan2(lift,d)); need=lambda:math.degrees(math.atan2(1.1,d))*.8
                while room()<need() and d<d0*1.45: d*=1.04
                while room()<need() and lift>.5: lift*=.94
                c[i+1],c[i+4]=f"{d:.2f}",f"{lift:.2f}"
            cam=" ".join(c)
        super().rec(n,cam,body,pre)
    def w(s,*l): super().w(*[t.replace("minecraft:overworld",s.dim) for t in l])
    def start(s,key,at,yaw,time,school,dim="minecraft:overworld"):
        s.w("leave","cmd kill @e[tag=foe]","cmd kill @e[tag=film]","cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]","carry off","travel off","cmd effect clear @p levitation","cmd attribute @p minecraft:generic.gravity base set 0.08","clear"); s.dim=dim; s.key=key; s.at,s.yaw,s.time=at,yaw,time
        s.w("empty on","cmd weather clear","cmd gamemode survival @p"); s.arrive(); s.w(f"school {school}","exceed off","wait 6")
_mob=mob
def mob(f,kind,fwd,side=0,*a,**k): f.partner=f.partner or (fwd if abs(side)<2.3 else 0); _mob(f,kind,fwd,side,*a,**k)
S["n"]=("any","x",1,(0,70,0),0,1500,None); S["n01"]=("any","Wandering Colossus",3.4,(282.5,65,-372.5),0,2300,0)
def npc(f,tag,look,fwd,side=0,yaw=None,scale=1,up=0,kind="story_mage",ai=False):
    f.partner=f.partner or (fwd if abs(side)<2.3 and fwd>0 else 0); x,y,z=f.spot(fwd,side,up); f.w(O+f'summon arcaneguilds:{kind} {x} {y} {z} {{{"" if ai else "NoAI:1b,"}Silent:1b,PersistenceRequired:1b,look:"{look}",Tags:["film","foe","{tag}"],Rotation:[{(f.yaw+180 if yaw is None else yaw)%360}f,0f]}}',f"cmd execute as @e[tag={tag}] run attribute @s minecraft:generic.scale base set {scale}","cmd team join film @e[tag=foe]")
def gone(f): f.partner=0; f.w("cmd execute as @e[tag=foe] at @s run tp @s ~ 400 ~","cmd execute as @e[tag=film] at @s run tp @s ~ 400 ~","wait 1","cmd kill @e[tag=foe]","cmd kill @e[tag=film]","cmd kill @e[type=item]","cmd kill @e[type=experience_orb]","lie off","sneak off",*FEED)
def solo(f,back=0,side=0,yaw=None): gone(f); f.alone(back,side,yaw)
def big(f,d=10,**k): gone(f); f.w(*FEED); f.boss(d,**k); f.partner=d; f.w("face %g -6"%f.yaw,"free","wait 2")
def play(tag,move,wind=12,rel=10,size=1.2,at=""): return f"npc {tag} {move} windup {wind} {size} {at}\nwait {wind}\nnpc {tag} {move} release {rel} {size} {at}\nwait {max(2,rel//2)}\nnpc {tag} {move} impact 12 {size} {at}"
def smash(move="giant_clap",size=1.6): return f"foecast {move} windup 14 {size}\nwait 14\nfoecast {move} release 12 {size}\nwait 5\nfoecast {move} impact 12 {size}\nshake 1.4"
KILL="cmd kill @e[tag=foe]"
def yaws(f,n): return (f.yaw+n)%360
# ---- 1 Wrong Animal
def n01(f):
    f.start("n01",(282.5,65,-372.5),0,2300,"animal_soul"); f.mow(16)
    def as_(m,yaw=0,time=2300): solo(f); f.w("school animal_soul"); t(f,time); f.w(f"face {yaw} 0",f"prepare {m}_full","wait 4",f"cast {m}_full","wait 44")
    solo(f); npc(f,"g","soul_griffin",7,2.4,yaw=150,scale=1.3); f.w("face -16 -4"); f.rec("want","cam me 100 24 4.6 .5 58 1.2 14 4.2 .5 58 1.2","wait 94")
    solo(f); npc(f,"g","soul_griffin",7,2.4,yaw=150,scale=1.3); f.w("face -16 -4"); f.rec("want2",front(100,150,170,3.6,.1,56,.5),"wait 30\nface -16 -16\nwait 64")
    solo(f); f.w("face 0 0","prepare goat_full","wait 6"); f.rec("goat",front(100,150,176,4.6,.1,56,.5),"wait 8\ncast goat_full\nwait 50\nlook 30 0\nwait 8\nlook -46 6\nwait 28")
    for m,y,tm,act in (("crab",70,3500,"keys a\nwait 12\nkeys d\nwait 12\nkeys a\nwait 14\nhand off\nwait 40"),("frog",-80,5000,"jump 2\nwait 18\njump 2\nwait 18\njump 2\nwait 40"),("pig",180,6500,"wait 20\nlook 24 0\nwait 14\nlook -40 0\nwait 44"),("duck",120,4200,"wait 20\nlook 24 0\nwait 14\nlook -40 0\nwait 44")):
        as_(m,y,tm); f.rec(m,front(80,y+158,y+176,4,.1,56,.5),act)
    f.w("cmd time set 2300"); big(f,17,scale=4.4); f.w("prepare pig_full","wait 4","cast pig_full","wait 44"); f.rec("pigvs",low(90,-16,-8,5.4,.1,72,5),"wait 84")
    f.rec("pigface",front(80,166,178,2.9,0,50,.3),"wait 74")
    f.w("bossfront 24"); f.rec("pigrun",low(80,-20,-14,5.4,.1,74,5),"wait 10\nkeys w sprint\nwait 54",1)
    f.w("wait 4"); f.place(0); f.w("bossfront 7","wait 4"); f.partner=7; f.rec("pigstomp",side(90,-70,-60,11,1.6,72,4),smash("giant_stomp",2)+"\nlie on\nwait 50",1)
    f.rec("pigflat","cam me 80 -30 3.6 2 60 .6 -22 3.3 1.9 60 .6","wait 74"); f.w("lie off")
    solo(f); t(f,17500); f.block("chest[facing=north]",2.2); f.block("lantern",2,2); f.block("lantern",3,-2); f.w("school animal_soul","face 0 34","sneak on"); f.rec("chest",front(90,196,176,3.2,.4,56,.5),"wait 84")
    f.rec("chest2","cam me 90 -30 4.2 1.6 58 .6 -18 3.8 1.5 58 .6","wait 84"); f.w("sneak off"); f.block("air",2.2); f.block("air",2,2); f.block("air",3,-2)
    solo(f); t(f,23300); f.w("face 0 -4","prepare griffin_full","wait 6"); f.rec("grif",front(110,150,178,4.8,-.3,62,1.2),"wait 6\ncast griffin_full\nwait 98")
    t(f,1000); big(f,15,scale=4.4); f.w("prepare griffin_full","wait 4","cast griffin_full","wait 44","cmd effect give @p levitation 4 5 true","wait 34","cmd effect give @p levitation 30 255 true"); 
    f.rec("fly",low(100,-24,-10,6.4,.2,74,1),"wait 94"); f.rec("flyup",front(100,150,176,4.6,-.6,66,.8),"wait 94")
    f.rec("flyhit",side(100,-74,-60,13,.4,72,.6),"wait 6\ncast griffin_full_storm_talons\nwait 10\nhurt .5\nwait 14\ncast griffin_full_sun_screech\nwait 10\nslay\nwait 50"); f.w("cmd effect clear @p levitation")
    solo(f); t(f,12300); f.w("cmd gamemode spectator @p",f"cmd tp @p {f.at[0]} {f.at[1]+4} {f.at[2]-14}"); npc(f,"p","soul_pig",3,0,yaw=30); x,y,z=f.spot(3); f.rec("pigend",f"cam {x},{y+.9},{z} 110 160 4.6 .1 54 .6 178 4.2 .1 54 .6","wait 104"); f.w("cmd gamemode survival @p")
def n01x(f):
    """What he dreams of (his own griffin form, low sun behind it), and an ordinary pig for the last line."""
    f.start("n01",(282.5,65,-372.5),0,12600,"animal_soul"); f.mow(16)
    solo(f); f.w("face 0 -6","prepare griffin_full","wait 4","cast griffin_full","wait 44"); f.rec("dream",front(100,152,176,4.4,-.4,58,1.2),"wait 94"); f.rec("dream2",side(100,-64,-50,5.4,.2,60,1.2),"wait 84")
    solo(f); t(f,2300); f.w("cmd gamemode spectator @p",f"cmd tp @p {f.at[0]} {f.at[1]+4} {f.at[2]-14}"); x,y,z=f.spot(3)
    f.w(f'cmd summon minecraft:pig {x} {y} {z} {{NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["film","p"],Rotation:[30f,0f]}}',"wait 6"); f.rec("pigend2",f"cam {x},{y+.5},{z} 110 166 3.2 .1 50 .4 184 2.8 .1 50 .4","wait 104"); f.w("cmd gamemode survival @p")
def n01y(f):
    """The giant again, this time with its name, so the empty world keeps it."""
    f.start("n01",(282.5,65,-372.5),0,2300,"animal_soul"); f.name="Wandering Colossus"; f.mow(20)
    def form(m): f.w("school animal_soul",f"prepare {m}_full","wait 4",f"cast {m}_full","wait 44")
    big(f,13,scale=4.4); form("pig"); f.rec("pigvs2",view(90,-26,-16,6.4,.8,76,4.6),"wait 84"); f.w("bossfront 9"); f.partner=9; f.rec("pigvs3",side(90,-68,-58,11,1.4,72,3.6),"wait 84")
    form("pig"); f.w("bossfront 7","wait 4"); f.partner=7; f.rec("pigstomp2",side(90,-70,-60,11,1.6,72,4),smash("giant_stomp",2)+"\nlie on\nwait 50",1); f.rec("pigflat2","cam me 80 -30 3.8 2.2 62 .6 -22 3.5 2.1 62 .6","wait 74"); f.w("lie off")
    solo(f); form("pig"); f.w("wait 20"); f.rec("pig2",front(80,160,180,3.6,.1,54,.5),"wait 74")
    t(f,1000); big(f,13,scale=4.4); form("griffin"); f.w("cmd effect give @p levitation 4 5 true","wait 34","cmd effect give @p levitation 30 255 true"); f.w("face 0 -4"); f.rec("fly2",view(100,-26,-14,6.6,.5,76,1.4),"wait 94"); f.rec("flyup2",front(100,150,176,4.6,-.4,66,.8),"wait 94")
    f.w("prepare griffin_full_storm_talons","prepare griffin_full_sun_screech"); f.rec("flyhit2",side(100,-74,-60,13,.4,72,.6),"wait 6\ncast griffin_full_storm_talons\nwait 10\nhurt .5\nwait 14\ncast griffin_full_sun_screech\nwait 10\nslay\nwait 50"); f.w("cmd effect clear @p levitation")
def n01z(f):
    """The griffin in the air: no gravity, so it hovers where it is put."""
    f.start("n01",(282.5,65,-372.5),0,1000,"animal_soul"); f.name="Wandering Colossus"; f.mow(20); x,y,z=f.at
    def up(d):
        big(f,d,scale=4.4); f.w("school animal_soul","prepare griffin_full","wait 4","cast griffin_full","wait 44","cmd attribute @p minecraft:generic.gravity base set 0",O+f"tp @p {x} {y+6.5} {z} 0 0","wait 6","where","face 0 4")
    up(13); f.rec("fly3",view(100,-26,-14,6.6,.3,76,1.2),"wait 84"); f.rec("flyup3",front(100,150,176,4.4,-.3,62,.8),"wait 84")
    f.w("prepare griffin_full_storm_talons","prepare griffin_full_sun_screech")
    f.rec("flyhit3",f"cam me 100 -74 12 -.6 74 .2 -60 11 -.6 74 .2","wait 6\ncast griffin_full_storm_talons\nwait 10\nhurt .5\nwait 14\ncast griffin_full_sun_screech\nwait 10\nslay\nwait 50")
    up(11); f.w("prepare griffin_full_sun_screech"); f.rec("flyhit4",view(100,-28,-16,7.4,.6,78,1.4),"wait 6\ncast griffin_full_sun_screech\nwait 12\nslay\nwait 60")
    f.w("cmd attribute @p minecraft:generic.gravity base set 0.08","wait 10")
# ---- 2 Pick a Number
PX,PY,PZ=4400,150,4000
def n02(f):
    f.w("cmd gamemode spectator @p",O+f"tp @p {PX+31} {PY+20} {PZ-30} 0 20","wait 60",O+f"forceload add {PX-16} {PZ-16} {PX+80} {PZ+96}","wait 100",O+f"place template arcaneguilds:story/pandemonium {PX} {PY} {PZ}","wait 60",O+f"place template arcaneguilds:story/pandemonium {PX} {PY} {PZ}","wait 40")
    f.start("n02",(PX+31.5,PY+2,PZ+22.5),0,18000,"fire_dragon_slayer")
    f.w("cmd gamemode spectator @p"); f.rec("out",f"fly 110 {PX-26} {PY+30} {PZ-44} {PX+31} {PY+10} {PZ+30} 70 {PX-8} {PY+24} {PZ-40} {PX+31} {PY+10} {PZ+30} 70","wait 104"); f.w("cmd gamemode survival @p")
    solo(f); npc(f,"k","pandemonium_keeper",2.6); f.rec("ask",side(100,-66,-56,5.6,.5,58,.8),"wait 94"); f.rec("ask2","cam me 90 24 3.6 .6 56 .8 18 3.4 .6 56 .8","wait 84")
    solo(f); f.w("face 0 0"); f.rec("all",front(80,166,180,2.8,.2,50,.5),"wait 24\nface 0 16\nwait 7\nface 0 0\nwait 7\nface 0 14\nwait 7\nface 0 0\nwait 30")
    KINDS=[("goblin",1.4),("lizardman",1.4),("dire_wolf",1.5),("vulcan",1.4),("ogre",1.5),("weretiger",1.5),("golem",1.5),("giant_scorpion",1.4)]
    def ring(rs,ai=False,tagged=True):
        k=0
        for r,n in rs:
            for i in range(n):
                a=360/n*i+random.uniform(-7,7); q=math.radians(a); kind,sc=KINDS[k%len(KINDS)]; k+=1
                mob(f,kind,math.cos(q)*r,math.sin(q)*r,scale=sc,ai=ai,yaw=(a+180)%360,tag=f"r{k}")
    solo(f); ring(((6,9),(8.6,14),(11.4,18))); f.rec("many","cam me 110 -30 13 9 72 1 -12 9 5.4 72 1","wait 104"); f.rec("many2",low(90,-20,-12,5.4,.3,74,2),"wait 84"); f.rec("many3",front(90,160,176,3.4,.1,62,.6),"wait 84")
    for n,mv,c in (("f1","fire_dragons_roar",view(80,-26,-16,7,.6,74,2)),("f2","fire_dragons_wing_attack",side(80,-70,-60,8.6,1,70,1.6)),("f3","crimson_lotus_exploding_flame_blade",view(80,26,16,7.6,.8,76,2.4)),("f4","fire_dragons_iron_fist",side(80,72,62,7.4,.6,68,1.6)),("f5","fire_dragons_sword_horn",view(80,-30,-18,7,.6,74,2))):
        solo(f); f.w(f"prepare {mv}")
        for i in range(7): mob(f,*[(KINDS[(i+len(n)*3+ord(n[1]))%8][0]),4.2+1.5*(i%3),(i-3)*1.5],scale=1.5,tag=f"q{i}",yaw=180+(i-3)*8)
        f.rec(n,c,f"wait 3\ncast {mv}\nwait 11\n{KILL}\nwait 56")
    solo(f); f.w("face 0 26","sneak on"); f.rec("tired",front(90,196,182,3.2,.1,54,.5),"wait 84"); f.w("sneak off")
    solo(f); npc(f,"last","pandemonium_monster",16,0,kind="story_beast",scale=1.5); f.rec("last",low(90,-18,-10,5.6,.3,72,3),"wait 84"); f.rec("last2",side(90,-70,-62,15,1.6,70,3),"wait 84")
    solo(f); npc(f,"last","pandemonium_monster",9,0,kind="story_beast",scale=1.5); f.w("face 0 0"); f.rec("king",front(110,160,178,3.6,-.1,58,.8),"wait 26\npower fire_dragon_king_mode\nwait 78")
    f.rec("king2",view(90,-24,-14,6.6,.4,72,2.6),"wait 84")
    for n,mv,c in (("fin","hidden_fire_form_crimson_lotus_phoenix_blade",view(100,-26,-14,8,.6,76,3)),("fin2","crimson_lotus_fire_dragons_fist",side(100,-72,-60,11,1,72,2.4))):
        solo(f); npc(f,"last","pandemonium_monster",7,0,kind="story_beast",scale=1.5); f.w("power fire_dragon_king_mode","wait 40",f"prepare {mv}"); f.rec(n,c,f"wait 4\ncast {mv}\nwait 12\n{KILL}\nwait 78")
    solo(f); f.w("face 180 0"); f.rec("done",front(100,-10,10,5,-.1,60,1.4),"wait 94")
def n02x(f):
    """The hall from above, for the first line."""
    f.start("n02",(PX+31.5,PY+2,PZ+22.5),0,18000,"fire_dragon_slayer"); solo(f); npc(f,"k","pandemonium_keeper",8)
    f.rec("hall",f"fly 110 {PX+22} {PY+15} {PZ+8} {PX+32} {PY+5} {PZ+36} 74 {PX+27} {PY+8} {PZ+12} {PX+32} {PY+5} {PZ+36} 74","wait 104")
    f.rec("hall2",f"fly 110 {PX+31.5} {PY+4} {PZ+15} {PX+31.5} {PY+7} {PZ+40} 78 {PX+31.5} {PY+3.4} {PZ+18} {PX+31.5} {PY+6} {PZ+40} 74","wait 104")
def n02y(f):
    """The last one in the building: a real giant, and Dragon Force (King Mode is still locked in the game)."""
    f.start("n02",(PX+31.5,PY+2,PZ+16.5),0,18000,"fire_dragon_slayer"); B=lambda d:npc(f,"last","ice_demon",d,0,kind="story_beast",scale=1.5)
    solo(f); B(17); f.rec("last3",low(90,-20,-12,5.4,.3,76,3.4),"wait 84"); f.rec("last4",f"fly 110 {PX+25} {PY+4} {PZ+20} {PX+31.5} {PY+7} {PZ+33.5} 74 {PX+27} {PY+3.4} {PZ+22} {PX+31.5} {PY+8} {PZ+33.5} 70","wait 104")
    solo(f); f.w("school fire_dragon_slayer"); B(12); f.w("face 0 0"); f.rec("king3",front(110,160,178,3.4,-.1,58,.6),"wait 26\npower dragon_force\nwait 78"); f.rec("king4",view(90,-26,-14,6.6,.4,76,3.4),"wait 84")
    for n,mv,c in (("fin3","hidden_fire_form_crimson_lotus_phoenix_blade",view(100,-28,-14,8,.8,78,3.8)),("fin4","crimson_lotus_fire_dragons_fist",side(100,-72,-60,13,1.4,72,3.4)),("fin5","fire_dragons_roar",view(100,28,14,8,.8,78,3.8))):
        solo(f); f.w("school fire_dragon_slayer"); B(9); f.w("power dragon_force","wait 40",f"prepare {mv}"); f.rec(n,c,f"wait 4\ncast {mv}\nwait 12\n{KILL}\nwait 78")
def n02z(f):
    """The demon again, a real giant this time."""
    f.start("n02",(PX+31.5,PY+2,PZ+16.5),0,18000,"fire_dragon_slayer"); B=lambda d:npc(f,"last","ice_demon",d,0,kind="story_beast",scale=3.6)
    solo(f); B(16); f.rec("last5",low(90,-20,-12,5.8,.3,78,5),"wait 84"); f.rec("last6",f"fly 110 {PX+26} {PY+3} {PZ+21} {PX+31.5} {PY+9} {PZ+32.5} 80 {PX+28} {PY+2.6} {PZ+22.5} {PX+31.5} {PY+10} {PZ+32.5} 76","wait 104")
    for n,mv,c in (("fin6","hidden_fire_form_crimson_lotus_phoenix_blade",view(100,-28,-14,9.4,.8,80,5)),("fin7","fire_dragons_roar",view(100,28,14,9.4,.8,80,5)),("fin8","crimson_lotus_exploding_flame_blade",view(100,-28,-14,9.4,.8,80,5))):
        solo(f); f.w("school fire_dragon_slayer"); B(8.5); f.w("power dragon_force","wait 40",f"prepare {mv}"); f.rec(n,c,f"wait 4\ncast {mv}\nwait 14\n{KILL}\nwait 76")
# ---- 6 It Noticed
def n06(f):
    f.start("n01",(-723.5,67,642.5),0,2300,"titan"); f.key="n06"; f.name="Wandering Colossus"; f.mow(18)
    big(f,16,scale=6); f.rec("see",low(90,-16,-8,5.6,.2,74,8),"wait 84")
    for n,tm,c,d in (("step1",2300,side(100,-72,-62,13,1.8,74,5),7),("step2",7800,"cam me 100 28 10 1 76 6 18 9.4 1 76 6",7),("step3",11800,view(100,-34,-24,10,.6,76,6),6.5)):
        t(f,tm); big(f,d,scale=6); f.rec(n,c,"wait 8\n"+smash("giant_stomp",2.4)+"\nlie on\nwait 60",1)
        f.rec(n+"b","cam me 80 -28 4.4 2.4 62 .6 -20 4 2.3 62 .6","wait 74"); f.w("lie off")
    t(f,4000); big(f,8,scale=6); f.w("prepare giant_fist"); f.rec("hit",view(100,-28,-18,9,.6,76,5),"wait 6\ncast giant_fist\nwait 12\nhurt .01\nwait 70"); f.rec("hit2",side(100,70,60,12,1.4,72,4),"wait 6\ncast giant_knuckle_rain\nwait 12\nhurt .01\nwait 70"); f.rec("scratch",front(90,172,182,3,-.2,56,2.4),"wait 40\nface 0 30\nwait 44")
    solo(f); t(f,18000); f.w("face 0 -30"); f.rec("night",front(100,196,176,3.6,.2,56,.8),"wait 94"); f.w("face 0 0","prepare giant_shadow"); f.rec("learn",front(100,150,172,4.6,-.1,60,1.4),"wait 8\ncast giant_shadow\nwait 84")
    t(f,1200); big(f,17,scale=4.6); f.w("face 0 -4"); f.rec("grow",front(130,150,174,6.4,-.9,66,2.4),"wait 8\ntravel on\nwait 114"); f.rec("grown",low(90,-20,-12,9.5,-.2,74,4),"wait 84"); f.rec("grown2",side(90,-74,-64,16,.6,70,3),"wait 84")
    f.w("bossfront 8.5"); f.partner=8.5; f.rec("notice",side(90,-70,-60,13,.6,68,3),"wait 84")
    f.w("prepare giant_hammer_fist","prepare item_titan_colossus_uppercut")
    f.rec("punch",side(110,-72,-60,15,.4,72,3.4),"wait 6\ncast giant_hammer_fist\nwait 12\nhurt .4\nwait 14\ncast item_titan_colossus_uppercut\nwait 12\nslay\nwait 60")
    big(f,8.5,scale=4.6); f.w("travel on","wait 70","prepare giant_palm"); f.rec("punch2",view(110,-26,-14,12,0,76,4.4),"wait 6\ncast giant_palm\nwait 12\nhurt .5\nwait 14\ncast giant_fist\nwait 12\nslay\nwait 60"); f.w("travel off")
def n06x(f):
    """The stepping on, with him well inside the upright cut and a foot worth being stepped on by."""
    f.start("n06",(-723.5,67,642.5),0,2300,"titan"); f.name="Wandering Colossus"; f.near=1; f.mow(18)
    big(f,15,scale=5); f.rec("see2",view(90,-20,-12,8.6,.5,78,3.6),"wait 84")
    for n,tm,a,b in (("stepa",2300,-26,-20),("stepb",7800,24,18),("stepc",11800,-14,-20)):
        t(f,tm); big(f,8.5,scale=5); f.rec(n,view(100,a,b,8.8,1.6,78,3),"wait 8\n"+smash("giant_stomp",6)+"\nlie on\nwait 60",1); f.w("lie off")
    t(f,4000); big(f,8.5,scale=5); f.w("prepare giant_knuckle_rain"); f.rec("hit3",view(100,-26,-16,8.8,.8,78,3),"wait 6\ncast giant_knuckle_rain\nwait 12\nhurt .01\nwait 70")
def n06w(f):
    f.start("n06",(-723.5,67,642.5),0,2300,"titan"); f.name="Wandering Colossus"; f.near=1; f.mow(18)
    for n,tm,a,b in (("stepd",2300,-26,-20),("stepe",7800,24,18)):
        t(f,tm); big(f,8.5,scale=5); f.rec(n,view(100,a,b,8.8,1.6,78,3),"wait 8\n"+smash("giant_stomp",6)+"\nlie on\nwait 60",1); f.w("lie off")
def n01w(f):
    f.start("n01",(282.5,65,-372.5),0,2300,"animal_soul"); f.name="Wandering Colossus"; f.mow(20)
    big(f,13,scale=4.4); f.w("school animal_soul","prepare pig_full","wait 4","cast pig_full","wait 44"); f.w("bossfront 7","wait 4"); f.partner=7
    f.rec("pigstomp3",side(90,-70,-60,11,1.6,72,4),smash("giant_stomp",2)+"\nlie on\nwait 50",1); f.w("lie off")
def n06y(f):
    """Eye to eye: the Titan and a giant he can look in the face."""
    f.start("n06",(-723.5,67,642.5),0,1200,"titan"); f.name="Wandering Colossus"; f.near=1; f.mow(18)
    def st(d): big(f,d,scale=2.5); f.w("face 0 -6","travel on","wait 70"); f.partner=0
    x,y,z=f.at
    st(11); f.rec("grown3",view(90,-22,-14,11,.6,74,3),"wait 84"); f.rec("notice2",f"cam {x},{y+3},{z+5.5} 90 -74 14.5 .4 66 .6 -62 13 .4 66 .6","wait 84"); f.rec("notice3",f"cam {x},{y+4.6},{z+11} 90 -28 6.4 .2 60 .4 -16 5.8 .2 60 .4","wait 84")
    for n,m1,m2,c in (("punch3","giant_hammer_fist","item_titan_colossus_uppercut",f"cam {x},{y+3},{z+4} 110 -74 14 .4 70 .8 -60 13 .4 70 .8"),("punch4","giant_palm","giant_fist",view(110,-28,-16,12,.8,76,3))):
        st(7.5); f.w(f"prepare {m1}",f"prepare {m2}"); f.rec(n,c,f"wait 6\ncast {m1}\nwait 12\nhurt .4\nwait 14\ncast {m2}\nwait 12\nslay\nwait 60")
    f.w("travel off"); solo(f); t(f,4000); f.w("face 0 20"); f.rec("scratch2",front(90,166,180,3.2,.1,54,.4),"wait 40\nface 0 34\nwait 44")
def n06z(f):
    """The punch, thrown while he is still a Titan: spells ready first, then grow, then hit before the mana runs out."""
    f.start("n06",(-723.5,67,642.5),0,1200,"titan"); f.name="Wandering Colossus"; f.near=1; f.mow(18); x,y,z=f.at
    for n,m1,c in (("punch5","giant_fist",f"cam {x},{y+2.6},{z+3} 110 -74 11.5 .4 70 .8 -62 10.8 .4 70 .8"),("punch6","giant_hammer_fist",f"cam {x},{y+2.6},{z+3} 110 74 11.5 .4 70 .8 62 10.8 .4 70 .8"),("punch7","giant_palm",view(110,-30,-18,9.4,.6,78,2.4)),("punch8","item_titan_colossus_uppercut",f"cam {x},{y+2.6},{z+3} 110 -60 11 .4 70 .8 -48 10.4 .4 70 .8")):
        big(f,6.6,scale=2.5); f.w("face 0 -6","school titan",f"prepare {m1}","wait 4","school titan","wait 2","travel on","wait 16"); f.partner=0; f.rec(n,c,f"wait 6\ncast {m1}\nwait 12\nhurt .4\nwait 6\nslay\nwait 60"); f.w("travel off")
# ---- 7 Free Bread
def crowdat(f,pts,mood="TALK"):
    for x,z,y in pts: f.w(f"folk {x:.2f} top {z:.2f} {y:.0f} {mood}")
def n07x(f):
    f.w("cmd fc town stop"); f.start("n07",(TX+.5,66,TZ+.5),0,600,"heavenly_body"); f.w(O+f"execute positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ 0 0","wait 10","where")
    here=O.replace("run ",f"positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run ")
    def me_(yaw=0,back=0,side=0): gone(f); f.w("clear","aim me",O+f"execute positioned {TX+.5+side} 0 {TZ+.5+back} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ {yaw} 0",f"face {yaw} 0","wait 6")
    def near_(tag,look,dx,dz,yaw,extra="",kind="story_mage"): f.partner=f.partner or (dz if abs(dx)<1 else 0); f.w(O+f'execute positioned {TX+.5+dx} 0 {TZ+.5+dz} positioned over motion_blocking_no_leaves run summon arcaneguilds:{kind} ~ ~ ~ {{NoAI:1b,Silent:1b,PersistenceRequired:1b,look:"{look}",Tags:["film","foe","{tag}"],Rotation:[{yaw}f,0f]{extra}}}',"cmd team join film @e[tag=foe]")
    BAKER="balsam_tea_master"
    t(f,13400); f.w("mood CALM"); R=[(sx,sz) for sz in (13,15,17) for sx in (-5,-2.6,0,2.6,5)]
    def raid(z=0):
        for i,(sx,sz) in enumerate(R): near_(f"r{i}",("dark_guild_brawler","cult_raider","eisenwald_grunt","phantom_raider")[i%4],sx,sz+z,180)
        near_("cap","purgatory_captain",0,10.6+z,180)
    me_(); f.w("cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]","empty on"); raid(-1.5); f.w("face 0 0","wait 50"); f.rec("stand",low(100,-14,-8,4.6,.2,70,1.6),"wait 94"); f.rec("stand2",front(90,166,180,3,.1,54,.4),"wait 84")
    for n,mv,c in (("h1","grand_chariot",view(100,-26,-14,8.4,1,78,3.8)),("h2","altairis",side(100,-70,-58,10,1.4,76,2.6)),("h3","pleiades",view(100,26,14,7.4,.8,76,3)),("h4","pool_b_heavenly_body_sema",view(110,-20,-10,10,1.2,82,5))):
        me_(); raid(-4); f.w("face 0 0",f"prepare {mv}"); f.rec(n,c,f"wait 4\ncast {mv}\nwait 14\n{KILL}\nwait 78")
    t(f,23800); me_(); f.w("face 0 20"); f.rec("dawn",front(110,190,174,3.6,.1,56,.6),"wait 30\nface 0 -6\nwait 74"); f.rec("dawn2","cam me 110 -20 7 1.2 64 1.4 -10 6 1.2 64 1.4","wait 104")
def n07(f):
    f.w("cmd fc town stop"); f.start("n07",(TX+.5,66,TZ+.5),0,600,"heavenly_body"); f.w(O+f"execute positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ 0 0","wait 10","where")
    here=O.replace("run ",f"positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run ")
    def me_(yaw=0,back=0,side=0): gone(f); f.w("clear","aim me",O+f"execute positioned {TX+.5+side} 0 {TZ+.5+back} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ {yaw} 0",f"face {yaw} 0","wait 6")
    def near_(tag,look,dx,dz,yaw,extra="",kind="story_mage"): f.partner=f.partner or (dz if abs(dx)<1 else 0); f.w(O+f'execute positioned {TX+.5+dx} 0 {TZ+.5+dz} positioned over motion_blocking_no_leaves run summon arcaneguilds:{kind} ~ ~ ~ {{NoAI:1b,Silent:1b,PersistenceRequired:1b,look:"{look}",Tags:["film","foe","{tag}"],Rotation:[{yaw}f,0f]{extra}}}',"cmd team join film @e[tag=foe]")
    BAKER="balsam_tea_master"
    for n,tm in (("bread",700),("bread2",9800)):
        t(f,tm); me_(); near_("b",BAKER,0,2.1,180); f.w("cmd item replace entity @e[tag=b] weapon.mainhand with minecraft:bread"); f.rec(n,side(100,-68,-56,4.6,.5,56,.6),"wait 30\nswing\ncmd item replace entity @e[tag=b] weapon.mainhand with minecraft:air\ncmd item replace entity @p weapon.mainhand with minecraft:bread\nwait 64"); f.w("cmd clear @p")
    t(f,1500); me_(); near_("b",BAKER,0,2.1,180); f.rec("shrug","cam me 90 26 3.4 .6 54 .8 18 3.2 .6 54 .8","wait 20\nface 0 22\nwait 16\nface 0 0\nwait 40"); 
    t(f,13400); me_(); f.w("empty on","mood CALM"); R=[(sx,sz) for sz in (13,15,17) for sx in (-5,-2.6,0,2.6,5)]
    def raid(z=0):
        for i,(sx,sz) in enumerate(R): near_(f"r{i}",("dark_guild_brawler","cult_raider","eisenwald_grunt","phantom_raider")[i%4],sx,sz+z,180)
        near_("cap","purgatory_captain",0,10.6+z,180)
    raid(3); f.rec("come","cam me 100 -24 6 1 66 2 -16 5.6 1 66 2","wait 94"); f.rec("come2",f"fly 100 {TX+5} 71 {TZ+3} {TX} 68 {TZ+16} 62 {TX+2.6} 70 {TZ+4} {TX} 68 {TZ+16} 58","wait 94")
    me_(); raid(3)
    for i in range(12): f.w(f"folk {TX+random.uniform(-6,6):.2f} top {TZ+random.uniform(-2,7):.2f} {random.uniform(-60,60)+180:.0f} FLEE")
    f.rec("flee",f"fly 80 {TX-7} 72 {TZ-7} {TX+1} 67 {TZ+4} 72 {TX-5} 71 {TZ-6} {TX+1} 67 {TZ+4} 72","wait 74"); f.w("cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]")
    me_(); raid(0); f.w("face 0 0"); f.rec("stand",low(100,-14,-8,4.6,.2,70,1.6),"wait 94"); f.rec("stand2",front(90,166,180,3,.1,54,.4),"wait 84")
    for n,mv,c in (("h1","grand_chariot",view(100,-26,-14,8.4,1,78,4.4)),("h2","altairis",side(100,-70,-58,10,1.4,76,2.6)),("h3","pleiades",view(100,26,14,7.4,.8,76,3.4)),("h4","pool_b_heavenly_body_sema",view(110,-20,-10,10,1.2,82,6))):
        me_(); raid(-4); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 4\ncast {mv}\nwait 14\n{KILL}\nwait 78")
    t(f,23000); me_(); f.w("face 0 20"); f.rec("dawn",front(110,190,174,3.6,.1,56,.6),"wait 30\nface 0 -6\nwait 74"); f.rec("dawn2","cam me 110 -20 7 1.2 64 1.4 -10 6 1.2 64 1.4","wait 104")
    t(f,900); me_(); near_("b",BAKER,0,2.2,180)
    for i in range(26):
        a=math.radians(-100+200/25*i); r=random.uniform(3.4,5.6); x,z=TX+.5+math.sin(a)*r,TZ+.5+math.cos(a)*r; f.w(f"folk {x:.2f} top {z:.2f} {math.degrees(math.atan2(-(TX+.5-x),TZ+.5-z)):.0f} DANCE")
    f.rec("thanks","cam me 120 158 5.4 1.8 60 1 178 4.8 1.7 60 1","jump 2\nwait 114"); f.rec("thanks2",side(110,-60,-46,6.4,1.6,62,.8),"wait 104"); f.w("cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]")
# ---- 8 No Sword
def n08x(f):
    f.w("empty on","cmd fc town stop","cmd gamemode spectator @p",O+f"tp @p {TX} 80 {TZ} 0 30","wait 60"); f.start("n08",(TX+.5,66,TZ+.5),0,11700,"sword_magic")
    f.w(O+f"execute positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ 0 0","wait 10","where","empty on")
    OUT="@e[type=arcaneguilds:townsperson,tag=!folk,distance=..60]"; f.w(f"cmd execute at @p as {OUT} run data merge entity @s {{NoAI:1b,Invulnerable:1b,NoGravity:1b}}",f"cmd execute at @p as {OUT} at @s run tp @s ~ ~-45 ~","wait 10")
    cx,cz=TX+.5,TZ+2.5
    for r,n in ((7.6,26),(8.9,30)):
        for i in range(n):
            a=360/n*i+random.uniform(-4,4)
            if 226<a%360<316 or 150<a%360<210: continue      # where the cameras stand: beside them and behind him
            q=math.radians(a); x,z=cx+math.sin(q)*r,cz+math.cos(q)*r; f.w(f"folk {x:.2f} top {z:.2f} {math.degrees(math.atan2(-(cx-x),cz-z)):.0f} TALK")
    def rival(d=3.8,**k): npc(f,"r","crimson_duelist",d,**k); f.w("cmd item replace entity @e[tag=r] weapon.mainhand with minecraft:netherite_sword[enchantment_glint_override=true]")
    def st(d=3.8): solo(f); f.w("cmd clear @p","face 0 0"); rival(d)
    st(); f.rec("wait2",side(100,-64,-54,4.9,.4,58,.8),"wait 20\nface 0 18\nwait 10\nface 0 0\nwait 64")
    st(); f.rec("wait3",view(100,-30,-20,4.6,.4,64,1),"wait 20\nface 0 18\nwait 10\nface 0 0\nwait 64"); f.w("cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]")
def n08(f):
    f.w("empty on","cmd fc town stop","cmd gamemode spectator @p",O+f"tp @p {TX} 80 {TZ} 0 30","wait 60"); f.start("n08",(TX+.5,66,TZ+.5),0,11700,"sword_magic")
    f.w(O+f"execute positioned {TX+.5} 0 {TZ+.5} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ 0 0","wait 10","where","empty on")
    OUT="@e[type=arcaneguilds:townsperson,tag=!folk,distance=..60]"; f.w(f"cmd execute at @p as {OUT} run data merge entity @s {{NoAI:1b,Invulnerable:1b,NoGravity:1b}}",f"cmd execute at @p as {OUT} at @s run tp @s ~ ~-45 ~","wait 10")
    cx,cz=TX+.5,TZ+2.5
    for r,n in ((7.6,26),(8.9,30)):
        for i in range(n):
            a=360/n*i+random.uniform(-4,4)
            if 226<a%360<316 or 150<a%360<210: continue      # where the cameras stand: beside them and behind him
            q=math.radians(a); x,z=cx+math.sin(q)*r,cz+math.cos(q)*r; f.w(f"folk {x:.2f} top {z:.2f} {math.degrees(math.atan2(-(cx-x),cz-z)):.0f} TALK")
    def rival(d=3.8,**k): npc(f,"r","crimson_duelist",d,**k); f.w("cmd item replace entity @e[tag=r] weapon.mainhand with minecraft:netherite_sword[enchantment_glint_override=true]")
    def st(d=3.8): solo(f); f.w("cmd clear @p","face 0 0"); rival(d)
    st(); f.rec("meet",side(100,-72,-60,7.4,.6,60,1),"wait 94"); f.rec("empty",front(90,166,182,2.8,-.2,52,.1),"wait 84")
    x,y,z=f.spot(3.8); f.rec("sword",f"cam {x},{y+1.1},{z} 90 -24 2.8 .1 52 .2 -12 2.5 .1 52 .2","wait 84"); f.rec("wait",side(90,-50,-40,6.4,.5,58,.9),"wait 20\nface 0 18\nwait 10\nface 0 0\nwait 54")
    f.rec("few",front(90,172,184,2.4,.2,48,.4),"wait 84")
    for n,mv,c in (("s1","requip_sword_storm",view(110,-36,-24,5.6,.4,74,2)),("s2","pool_b_requip_falling_arsenal",view(110,-24,-12,7.4,.6,78,3.4)),("s3","requip_blade_wheel",side(110,-78,-64,6.6,.7,70,1.8)),("s4","heavens_wheel_circle_sword",view(110,24,12,7,.6,78,3)),("s5","heavens_wheel_pentagram_sword",side(110,-70,-60,9,1,72,2)),("s6","requip_spear_rain",side(110,-80,-70,9,1,72,2.4))):
        st(4.1); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 98")
    st(3.8); f.w("prepare pool_b_requip_greatsword_descent"); f.rec("lose",side(100,-74,-62,7.4,.7,64,1.4),"wait 6\ncast pool_b_requip_greatsword_descent\nwait 12\ncmd item replace entity @e[tag=r] weapon.mainhand with minecraft:air\ncmd kill @e[tag=r]\nwait 76")
    st(2.3); f.w("cmd item replace entity @e[tag=r] weapon.mainhand with minecraft:air","cmd item replace entity @p weapon.mainhand with minecraft:netherite_sword[enchantment_glint_override=true]"); f.rec("give",side(100,-66,-54,4.6,.5,56,.6),"wait 34\nswing\nwait 2\ncmd item replace entity @p weapon.mainhand with minecraft:air\ncmd item replace entity @e[tag=r] weapon.mainhand with minecraft:netherite_sword[enchantment_glint_override=true]\nwait 58"); f.w("mood DANCE"); f.rec("bye",front(100,150,174,4.4,0,60,1),"wait 94"); f.w("cmd clear @p","cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]")
# ---- 12 Level 1
def n12(f):
    f.start("n12",(-781.5,66,-1407.5),270,10800,"lightning_god_slayer"); f.mow(12)
    solo(f); f.w("face 270 0"); f.rec("calm",front(100,160,178,3.4,.1,54,.5),"wait 94"); f.rec("walk",front(110,170,184,4.6,.2,60,.8),"walk 100\nwait 104")
    solo(f); f.w("power god_slayer_state","wait 10"); f.rec("hundred",front(100,150,172,4.4,-.4,60,1),"wait 94"); f.w("clear"); f.rec("reset",front(100,166,180,3.6,0,56,.6),"entrance arcaneguilds:prestige\nwait 94")
    for n,mv,tm,c,k in (("up1","black_lightning_ball",3000,view(70,-24,-14,6.6,.5,72,2),"goblin"),("up2","lightning_gods_bellow",6500,side(70,-70,-60,8.6,.9,70,1.8),"lizardman"),("up3","lightning_gods_charged_particle_cannon",12500,view(70,24,14,7,.6,74,2.4),"ogre")):
        t(f,tm); solo(f); f.w("face 270 0",f"prepare {mv}")
        for i in range(3): mob(f,k,5+i%2,(i-1)*1.9,scale=1.5,tag=f"q{i}",yaw=90)
        f.rec(n,c,f"wait 3\ncast {mv}\nwait 12\n{KILL}\nwait 48")
    t(f,12600); B3=(("b0","ogre_bruiser",-2.2,1.35),("b1","blade_assassin",0,1.1),("b2","hammer_hunter",2.2,1.2))
    def three(d=6):
        solo(f); f.w("face 270 0")
        for tg,l,sd,sc in B3: npc(f,tg,l,d+(sd==0)*.8,sd,scale=sc)
    three(9); f.rec("three",low(100,-18,-10,4.8,.2,70,1.8),"wait 94"); f.rec("three2",front(100,166,182,3.4,.1,56,.5),"wait 94")
    x,y,z=f.spot(9.6); f.rec("three3",f"cam {x},{y+1.2},{z} 90 -18 4.8 -.2 58 .2 -8 4.4 -.2 58 .2","wait 84")
    for n,c in (("boom",view(120,-24,-12,8,.7,80,3.6)),("boom2",side(120,-72,-60,10.4,1.2,76,3)),("boom3",front(120,150,172,5.4,-.5,72,2))):
        three(5.6); f.w("prepare black_lightning_cannon_120mm"); f.rec(n,c,f"wait 8\npower god_slayer_state\nwait 26\ncast black_lightning_cannon_120mm\nwait 14\n{KILL}\nwait 62")
    three(5); f.w("cmd kill @e[tag=foe]","wait 20"); f.rec("on",'cam me 110 -20 6 .8 64 1 -8 7.4 .9 64 1.2',"walk 100\nwait 104")
# ---- 14 Ten Seconds
def n14(f):
    f.start("n14",(617.5,64,240.5),90,11200,"arc_of_time"); f.mow(10); f.w(*["cmd execute at @p run fill ~-20 ~-2 ~-20 ~20 ~4 ~20 air replace %s"%c for c in ("cake","candle_cake","#minecraft:candle_cakes")])
    def st(d=5,s=0,yaw=None): solo(f); f.w("face 90 0"); npc(f,"g","hammer_hunter",d,s,scale=2.2,yaw=yaw); f.w("cmd item replace entity @e[tag=g] weapon.mainhand with minecraft:mace")
    st(6); f.rec("face","cam me 100 -26 5.6 .4 66 2.2 -16 5.2 .4 66 2.2","wait 94")
    st(4.6); f.rec("ham1",side(90,-72,-62,8,.8,68,1.8),play("g","requip_hammer_fall",10,8,1.3)+"\nshake 1.2\nlie on\nwait 60",1); f.w("lie off")
    st(4.6); f.w("prepare arc_of_time_rewind_strike"); f.rec("back1",front(90,160,176,3.4,.1,56,.6),"wait 6\ncast restore\nwait 80")
    st(4.6); f.w("prepare flash_forward"); f.rec("dodge",side(90,-72,-62,8,.8,68,1.8),"npc g requip_hammer_fall windup 10 1.3\nkeys d sprint\nwait 10\nhand off\nnpc g requip_hammer_fall release 8 1.3\nwait 5\nnpc g requip_hammer_fall impact 10 1.3\nshake 1\nwait 12\n"+play("g","giant_stomp",8,8,1.3)+"\nlie on\nshake 1.2\nwait 40",1); f.w("lie off")
    for n,mv,c in (("back2","last_ages",front(100,196,178,3.8,.1,60,.8)),("back3","second_origin_release",front(100,150,172,4.2,-.1,62,1)),("back4","arc_of_time_stop",view(100,-24,-14,6.4,.5,72,2)),("back5","infinite_sphere",view(100,24,14,6.4,.5,72,2))):
        st(5.4); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 88")
    st(5); f.rec("study",front(90,170,182,2.4,.2,48,.4),"wait 84")
    st(4.4); f.rec("moved",view(90,-30,-20,7,.6,72,2),"wait 6\nkeys d sprint\nnpc g requip_hammer_fall windup 10 1.3\nwait 12\nhand off\nnpc g requip_hammer_fall release 8 1.3\nwait 5\nnpc g requip_hammer_fall impact 10 1.3\nshake 1\nwait 54",1)
    st(-2.2,0,yaw=90); f.w("face 270 0"); f.rec("behind",side(90,-60,-48,6.4,.7,64,1.6),"wait 40\ncmd execute as @e[tag=g] at @s run tp @s ~ ~ ~ 270 0\nwait 44")
    for n,mv,c in (("fin","parallel_worlds",view(110,-24,-12,7.4,.6,78,3)),("fin2","arc_of_time_rewind_strike",side(110,-70,-58,8.6,.8,72,2.2)),("fin3","luminous_minutes",view(110,26,14,7.4,.6,78,3))):
        st(5); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 14\n{KILL}\nwait 78")
    solo(f); t(f,12200); f.w("face 90 0"); f.rec("walk",front(110,168,184,4.6,.2,60,.8),"walk 100\nwait 104")
def n14x(f):
    """The big rewind from farther back: the clocks around him instead of through the camera."""
    f.start("n14",(617.5,64,240.5),90,11200,"arc_of_time"); f.mow(10); f.w(*["cmd execute at @p run fill ~-20 ~-2 ~-20 ~20 ~4 ~20 air replace %s"%c for c in ("cake","candle_cake","#minecraft:candle_cakes")])
    for n,d,h in (("back6",9,.8),("back7",12.5,1.2)): solo(f); f.w("face 90 0","prepare last_ages"); f.rec(n,front(100,194,178,d,h,60,1.4),"wait 6\ncast last_ages\nwait 88")
def sleep_(f,tag,fwd=0,side=0,up=0): return f"down {tag} on"
# ---- 3 Forty Ties
def n03y(f):
    f.start("n03",(861.5,68,-257.5),90,12000,"white_dragon_slayer"); f.mow(10); x,y,z=f.at; f.w(O+f"fill {math.floor(x)-16} {math.floor(y)} {math.floor(z)-11} {math.floor(x)+10} {math.floor(y)+8} {math.floor(z)+11} air")
    TOUGH="cmd effect give @e[tag=r] minecraft:resistance infinite 4 true"
    def riv(d=5,s=0,yaw=None): npc(f,"r","shadow_twin_dragon",d,s,yaw=yaw); f.w(TOUGH)
    def drg(d=13,scale=2.6,up=0): npc(f,"boss","eclipse_dragon",d,0,kind="story_beast",scale=scale,up=up)
    solo(f); riv(6); f.rec("stand",side(100,-72,-60,10,.6,62,1.2),"wait 94")
    t(f,12300); solo(f); riv(2.4); f.w(sleep_(f,"r"),"lie on","wait 6"); f.rec("both","cam me 90 -40 6.4 3.6 64 .4 -30 6 3.4 64 .4","wait 84"); f.w("lie off")
    t(f,13200); solo(f); npc(f,"r","shadow_twin_dragon",.4,2.2,yaw=90); f.w(TOUGH); drg(9,3); f.w("lie on"); f.rec("flat2",view(100,28,18,9,.8,76,4),play("boss","fire_blast",10,8,3,"r")+"\n"+sleep_(f,"r")+"\nshake 1.2\nwait 60",1); f.w("lie off")
def n03x(f):
    f.start("n03",(861.5,68,-257.5),90,12000,"white_dragon_slayer"); f.mow(10); x,y,z=f.at; f.w(O+f"fill {math.floor(x)-16} {math.floor(y)} {math.floor(z)-11} {math.floor(x)+10} {math.floor(y)+8} {math.floor(z)+11} air")
    TOUGH="cmd effect give @e[tag=r] minecraft:resistance infinite 4 true"
    def riv(d=5,s=0,yaw=None): npc(f,"r","shadow_twin_dragon",d,s,yaw=yaw); f.w(TOUGH)
    def drg(d=13,scale=2.6,up=0): npc(f,"boss","eclipse_dragon",d,0,kind="story_beast",scale=scale,up=up)
    t(f,12300); solo(f); riv(8); f.w("face 90 0"); f.rec("whiteface",front(90,164,176,3,.1,52,.4),"wait 84")
    solo(f); riv(8); x,y,z=f.spot(8); f.rec("shadowface",f"cam {x},{y+1.2},{z} 90 -14 3 .1 52 .2 -4 2.8 .1 52 .2","wait 84")
def n03(f):
    f.start("n03",(861.5,68,-257.5),90,12000,"white_dragon_slayer"); f.mow(10); x,y,z=f.at; f.w(O+f"fill {math.floor(x)-16} {math.floor(y)} {math.floor(z)-11} {math.floor(x)+10} {math.floor(y)+8} {math.floor(z)+11} air")
    TOUGH="cmd effect give @e[tag=r] minecraft:resistance infinite 4 true"
    def riv(d=5,s=0,yaw=None): npc(f,"r","shadow_twin_dragon",d,s,yaw=yaw); f.w(TOUGH)
    def drg(d=13,scale=2.6,up=0): npc(f,"boss","eclipse_dragon",d,0,kind="story_beast",scale=scale,up=up)
    solo(f); riv(6.5); f.rec("stand",side(100,-72,-60,8,.6,62,1.2),"wait 94"); f.w("prepare white_dragons_roar")
    for n,mv,sv,tm,c in (("tie1","white_dragons_roar","shadow_dragons_roar",2300,side(90,-72,-62,10,1,72,1.8)),("tie2","white_dragons_iron_fist","shadow_dragons_slash",6000,view(90,-28,-18,7,.6,72,2)),("tie3","white_dragons_claw","shadow_dragons_dark_claw",17800,side(90,70,60,9,.8,70,1.8)),("tie4","holy_ray","shadow_dragons_eclipse",12700,view(90,26,16,7.4,.8,74,2.6))):
        t(f,tm); solo(f); riv(6); f.w("face 90 0",f"prepare {mv}"); f.rec(n,c,f"npc r {sv} windup 8 1.2\nwait 4\ncast {mv}\nwait 6\nnpc r {sv} release 10 1.2\nwait 5\nnpc r {sv} impact 12 1.2\nshake .8\nwait 60")
    t(f,12300); solo(f); riv(2.2); f.w(sleep_(f,"r",2)); f.w("lie on"); f.rec("both","cam me 90 -40 5.4 3.4 64 .4 -30 5 3.2 64 .4","wait 84"); f.w("lie off")
    solo(f); riv(2.4); f.rec("whiteface",front(90,168,180,2.8,.1,52,.4),"wait 84"); x,y,z=f.spot(2.4); f.rec("shadowface",f"cam {x},{y+1.2},{z} 90 -14 2.8 .1 52 .2 -4 2.6 .1 52 .2","wait 84")
    t(f,13200); solo(f); npc(f,"r","shadow_twin_dragon",.4,2.2,yaw=90); drg(15,3,up=26); f.w("face 90 -10"); f.rec("land",low(110,-22,-12,6.4,.2,76,5),"wait 6\n"+"\n".join(["cmd execute as @e[tag=boss] at @s run tp @s ~ ~-1.3 ~\nwait 1"]*20)+"\nshake 1.6\nwait 70")
    solo(f); npc(f,"r","shadow_twin_dragon",.4,2.2,yaw=90); drg(9,3); f.rec("flat1",view(100,-28,-18,9,.8,76,4),play("boss","fire_blast",10,8,3)+"\nlie on\nshake 1.2\nwait 60",1); f.w("lie off")
    solo(f); npc(f,"r","shadow_twin_dragon",.4,2.2,yaw=90); drg(9,3); f.rec("flat2",view(100,28,18,9,.8,76,4),play("boss","fire_blast",10,8,3,"r")+"\n"+sleep_(f,"r",-.6,2.2)+"\nshake 1.2\nwait 60",1)
    for n,c in (("both1",view(110,-24,-14,9,.8,78,4)),("both2",side(110,-68,-56,12,1.2,74,3)),("both3",front(110,156,172,5.6,-.4,72,2.4))):
        solo(f); npc(f,"r","shadow_twin_dragon",0,2.2,yaw=90); drg(10,3); f.w("prepare white_dragons_roar"); f.rec(n,c,f"npc r shadow_dragons_roar windup 10 1.6 boss\nwait 6\ncast white_dragons_roar\nwait 6\nnpc r shadow_dragons_roar release 10 1.6 boss\nunison LANE white_dragon_slayer shadow_dragon_slayer 1.6 FFF1BA 8A57B9 r boss\nwait 12\nshake 1.6\nwait 4\n{KILL.replace('foe]','boss]')}\nwait 74")
    solo(f); npc(f,"r","shadow_twin_dragon",0,2.2,yaw=90); drg(9,3); f.w("prepare holy_nova"); f.rec("both4",view(100,-20,-12,9.4,1,78,4.6),"npc r shadow_dragons_eclipse windup 10 1.6 boss\nwait 6\ncast holy_nova\nwait 5\nnpc r shadow_dragons_eclipse release 12 1.6 boss\nwait 5\nnpc r shadow_dragons_eclipse impact 14 2 boss\nwait 4\ncmd kill @e[tag=boss]\nwait 74")
    t(f,23600); solo(f); npc(f,"r","shadow_twin_dragon",0,2,yaw=0); f.w("face 180 0"); f.rec("notfriends",f"cam me 110 96 6 .4 58 .9 84 5.4 .4 58 .9","wait 104")
# ---- 5 The Cat
def n05w(f):
    f.start("n05",(286.5,65,-438.5),180,2600,"fire_dragon_slayer"); f.mow(12); fx,fy,fz=[math.floor(v) for v in f.at]
    for q in ("#minecraft:flowers","#minecraft:tall_flowers","minecraft:pink_petals","minecraft:pitcher_plant","minecraft:flowering_azalea_leaves","minecraft:azalea_leaves"): f.w(O+f"fill {fx-9} {fy-1} {fz-11} {fx+9} {fy+4} {fz+9} air replace {q}")
    f.w("catlook tint_coat=8 tint_belly=2 pattern=stripes tint_marking=7 tint_eyes=13 outfit=waistcoat tint_clothes=15 neck=scarf")
    def cat(fwd=2,side=1.2,sleep=True,yaw=None,coat=2): 
        x,y,z=f.spot(fwd,side); f.w(O+f'summon arcaneguilds:exceed_citizen {x} {y} {z} {{NoAI:1b,Silent:1b,PersistenceRequired:1b,coat:{coat},Tags:["film","foe","cat"],Rotation:[{yaws(f,180) if yaw is None else yaw}f,0f]}}',"cmd team join film @e[tag=foe]")
        if sleep: f.w(sleep_(f,"cat",fwd,side),"wait 6")
    TURN="look .3 0\nwait 1\n"
    t(f,2600); solo(f); H=f.at; G=lambda v: f"cmd attribute @p minecraft:generic.gravity base set {v}"
    for n,c in (("catch","cam me 120 -34 6 2 78 -.4 -14 6 1.2 78 -.2"),("catch2",front(120,150,172,5,.6,72,-.2))):
        f.w(G(0),O+f"tp @p {H[0]} {H[1]+70} {H[2]} 180 30","face 180 20","wait 30"); f.rec(n,c,G(.04)+f"\nwait 22\ncarry on\n{G(.08)}\nface 180 -6\n"+(TURN*90).rstrip()); f.w("carry off",O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
    f.w(G(.08))
    t(f,12000)
    for n,c in (("fly","cam me 120 -28 6 1.4 72 .4 -10 5.4 1 72 .4"),("fly2",front(120,146,170,5,.4,66,.3))):
        f.w(O+f"tp @p {H[0]} {H[1]+60} {H[2]} 180 0","face 180 0","wait 4","carry on","wait 14"); f.rec(n,c,"face 180 -4\n"+(TURN*114).rstrip()); f.w("carry off",O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
def n05x(f):
    f.start("n05",(286.5,65,-438.5),180,2600,"fire_dragon_slayer"); f.mow(12); fx,fy,fz=[math.floor(v) for v in f.at]
    for q in ("#minecraft:flowers","#minecraft:tall_flowers","minecraft:pink_petals","minecraft:pitcher_plant","minecraft:flowering_azalea_leaves","minecraft:azalea_leaves"): f.w(O+f"fill {fx-9} {fy-1} {fz-11} {fx+9} {fy+4} {fz+9} air replace {q}")
    f.w("catlook tint_coat=8 tint_belly=2 pattern=stripes tint_marking=7 tint_eyes=13 outfit=waistcoat tint_clothes=15 neck=scarf")
    def cat(fwd=2,side=1.2,sleep=True,yaw=None,coat=2): 
        x,y,z=f.spot(fwd,side); f.w(O+f'summon arcaneguilds:exceed_citizen {x} {y} {z} {{NoAI:1b,Silent:1b,PersistenceRequired:1b,coat:{coat},Tags:["film","foe","cat"],Rotation:[{yaws(f,180) if yaw is None else yaw}f,0f]}}',"cmd team join film @e[tag=foe]")
        if sleep: f.w(sleep_(f,"cat",fwd,side),"wait 6")
    x,y,z=f.spot(1.2,1.8); C=lambda a,b: f"cam {x-.35},{y+.5},{z} 90 {a} 4.2 .9 70 1 {b} 3.9 .9 70 1"
    def sleeper(): solo(f,back=-5,side=1); cat(1.2,1.8)
    sleeper(); [mob(f,"dire_wolf",8.6+i%2,-.6+i*1.3,scale=1.6,tag=f"w{i}",yaw=0) for i in range(3)]; f.w("prepare fire_dragons_roar"); f.rec("wolves",C(-14,-5),f"wait 4\ncast fire_dragons_roar\nwait 12\n{KILL.replace('tag=foe','type=arcaneguilds:dire_wolf')}\nwait 64")
    t(f,6500); sleeper(); mob(f,"golem",9.8,1.2,scale=2.4,tag="g",yaw=0); f.w("prepare crimson_lotus_fire_dragons_fist"); f.rec("giant",C(12,4),"wait 4\ncast crimson_lotus_fire_dragons_fist\nwait 12\ncmd kill @e[tag=g]\nshake 1\nwait 64")
    t(f,11500); sleeper(); f.rec("nap",f"cam {x-.5},{y+.3},{z} 100 -24 2.5 .6 50 .15 -10 2.3 .6 50 .15","wait 94")
    t(f,2600); solo(f); H=f.at; G=lambda v: f"cmd attribute @p minecraft:generic.gravity base set {v}"
    for n,c in (("fall",front(100,150,168,5,.8,74,-.9)),("fall2","cam me 100 -30 5.4 3.4 78 -2.4 -20 5.4 3.4 78 -2.4"),("fall3",side(100,-70,-60,6,.4,72,-.6))):
        f.w(G(0),O+f"tp @p {H[0]} {H[1]+90} {H[2]} 180 30","face 180 30","wait 30"); f.rec(n,c,G(.04)+"\nwait 70"); f.w(G(.08),O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
    for n,c in (("catch","cam me 120 -34 6 2 78 -.4 -14 6 1.2 78 -.2"),("catch2",front(120,150,172,5,.6,72,-.2))):
        f.w(G(0),O+f"tp @p {H[0]} {H[1]+70} {H[2]} 180 30","face 180 20","wait 30"); f.rec(n,c,G(.04)+f"\nwait 22\ncarry on\n{G(.08)}\nface 180 -6\nwait 90"); f.w("carry off",O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
    f.w(G(.08))
def n05(f):
    f.start("n05",(286.5,65,-438.5),180,2600,"fire_dragon_slayer"); f.mow(12); fx,fy,fz=[math.floor(v) for v in f.at]
    for q in ("#minecraft:flowers","#minecraft:tall_flowers","minecraft:pink_petals","minecraft:pitcher_plant","minecraft:flowering_azalea_leaves","minecraft:azalea_leaves"): f.w(O+f"fill {fx-9} {fy-1} {fz-11} {fx+9} {fy+4} {fz+9} air replace {q}")
    f.w("catlook tint_coat=8 tint_belly=2 pattern=stripes tint_marking=7 tint_eyes=13 outfit=waistcoat tint_clothes=15 neck=scarf")
    def cat(fwd=2,side=1.2,sleep=True,yaw=None,coat=2): 
        x,y,z=f.spot(fwd,side); f.w(O+f'summon arcaneguilds:exceed_citizen {x} {y} {z} {{NoAI:1b,Silent:1b,PersistenceRequired:1b,coat:{coat},Tags:["film","foe","cat"],Rotation:[{yaws(f,180) if yaw is None else yaw}f,0f]}}',"cmd team join film @e[tag=foe]")
        if sleep: f.w(sleep_(f,"cat",fwd,side),"wait 6")
    solo(f); f.w("exceed on","wait 40"); f.rec("float",front(100,160,176,3.6,.1,56,.7),"wait 94"); f.rec("float2","cam me 100 24 4.4 .6 58 1 14 4 .6 58 1","wait 94"); f.w("exceed off")
    solo(f); cat(2,0,False); f.rec("meet",side(100,-68,-56,4,.2,54,.4),"wait 24\nface 180 30\nwait 20\n"+sleep_(f,"cat",2,0)+"\nwait 50")
    x,y,z=f.spot(1.2,1.8); C=lambda a,b: f"cam {x},{y+.5},{z} 90 {a} 2.6 .1 66 1.2 {b} 2.4 .1 66 1.2"
    def sleeper(): solo(f,back=-5,side=-1); cat(1.2,1.8)
    sleeper(); [mob(f,"dire_wolf",8.6+i%2,-2.4+i*1.3,scale=1.6,tag=f"w{i}",yaw=0) for i in range(3)]; f.w("prepare fire_dragons_roar"); f.rec("wolves",C(-24,-14),f"wait 4\ncast fire_dragons_roar\nwait 12\n{KILL.replace('tag=foe','type=arcaneguilds:dire_wolf')}\nwait 64")
    t(f,6500); sleeper(); mob(f,"golem",9.4,-1,scale=2.4,tag="g",yaw=0); f.w("prepare crimson_lotus_fire_dragons_fist"); f.rec("giant",C(24,14),"wait 4\ncast crimson_lotus_fire_dragons_fist\nwait 12\ncmd kill @e[tag=g]\nshake 1\nwait 64")
    t(f,11500); sleeper(); f.rec("nap",f"cam {x},{y+.3},{z} 100 -30 1.9 .4 50 .1 -14 1.7 .4 50 .1","wait 94")
    solo(f); cat(1.2,1.8,False); f.rec("wash",f"cam {x},{y+.5},{z} 90 -160 2.2 .2 50 .1 -174 2 .2 50 .1","wait 50\n"+sleep_(f,"cat",1.2,1.8)+"\nwait 34")
    solo(f); cat(1.6,1); npc(f,"a","guild_mage",3,-1.6); npc(f,"b","barkeep",3.6,.4); npc(f,"c","ranger",3,2.4); f.rec("told",side(100,-60,-48,6,.8,60,.8),"face 200 0\nwait 20\nface 160 14\nwait 12\nface 200 0\nwait 62")
    # the fall
    t(f,2600); solo(f); H=f.at
    for n,c in (("fall",front(100,150,168,4.6,1.2,74,-.6)),("fall2","cam me 100 -30 5 4 78 -6 -20 5 4 78 -6"),("fall3",low(100,-70,-60,7,-1.6,74,1.5))):
        f.w(O+f"tp @p {H[0]} {H[1]+110} {H[2]} 180 40","face 180 40","cmd effect give @p slow_falling 3 0 true","wait 10","cmd effect clear @p slow_falling"); f.rec(n,c,"wait 62"); f.w(O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
    for n,c in (("catch","cam me 120 -34 6 2.4 78 0 -14 6.4 1.4 78 0"),("catch2",front(120,150,172,5,.6,72,0))):
        f.w(O+f"tp @p {H[0]} {H[1]+75} {H[2]} 180 30","face 180 20","wait 8"); f.rec(n,c,"wait 14\ncarry on\nface 180 -6\nwait 94"); f.w("carry off",O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
    t(f,12000)
    for n,c in (("fly","cam me 120 -28 6 1.4 72 .4 -10 5.4 1 72 .4"),("fly2",front(120,146,170,5,.4,66,.3))):
        f.w(O+f"tp @p {H[0]} {H[1]+60} {H[2]} 180 0","face 180 0","wait 4","carry on","wait 14"); f.rec(n,c,"face 180 -4\nwait 114"); f.w("carry off",O+f"tp @p {H[0]} {H[1]} {H[2]} 180 0","wait 6")
# ---- 13 Falling Star
def n13(f):
    f.start("n13",(-872.5,67,-186.5),180,15500,"ice_make"); f.mow(12); f.w("empty on")
    x,y,z=f.at; STAR="amethyst_block"
    def star(dx,dy,dz,s=3): return O+f'summon block_display {x+dx} {y+dy} {z+dz} {{Tags:["film","star"],teleport_duration:2,brightness:{{sky:15,block:15}},block_state:{{Name:"minecraft:{STAR}"}},transformation:{{left_rotation:[.3f,.4f,.1f,.86f],right_rotation:[0f,0f,0f,1f],translation:[{-s/2}f,0f,{-s/2}f],scale:[{s}f,{s}f,{s}f]}}}}'
    step=lambda a,b,c: f"cmd execute as @e[tag=star] at @s run tp @s ~{a} ~{b} ~{c}\ncmd execute at @e[tag=star] run particle minecraft:end_rod ~ ~1 ~ 1 1 1 .06 26 force\ncmd execute at @e[tag=star] run particle minecraft:dragon_breath ~ ~2 ~ 1.2 1.2 1.2 .03 40 force\nwait 1"
    fx,fy,fz=[math.floor(v) for v in f.at]; f.w(O+f"fill {fx-5} {fy} {fz-11} {fx+5} {fy+7} {fz-1} air")
    def crowd():
        for k in range(16): f.w(f"folk {x+random.choice((-1,1))*random.uniform(2.6,7):.2f} {y} {z-random.uniform(1,11):.2f} {random.uniform(-12,12):.0f} FLEE")
    bye=("cmd execute as @e[tag=folk] at @s run tp @s ~ 400 ~","wait 2","cmd kill @e[tag=folk]","cmd kill @e[tag=star]")
    RUN="cmd execute as @e[tag=folk] at @s run tp @s ^ ^ ^.17"
    F2="\n".join([RUN+"\n"+step(.4,-.92,0)]*42)+"\nshake 1\n"+"\n".join([RUN+"\nwait 1"]*40)
    solo(f); f.w("cmd kill @e[tag=star]",star(-17,39,-8,4),"face 180 -30","wait 4"); f.rec("star",view(110,-18,-10,8,.2,86,6),"\n".join([step(.4,-.92,0)]*42)+"\nshake 1\nwait 54"); f.w(*bye)
    solo(f); crowd(); f.w(star(-17,39,-8,4),"face 180 -20","wait 8"); f.rec("star2",view(110,24,14,9,.6,84,5.4),F2); f.w(*bye)
    solo(f); crowd(); f.w(star(0,.4,-8,4),"face 180 0","wait 8"); f.rec("run",front(100,150,166,5.4,.4,70,1),"walk 50\n"+"\n".join([RUN+"\nwait 1"]*84)); f.w(*bye)
    solo(f); crowd(); f.w(star(0,.4,-8,4),"face 180 0","wait 8"); f.rec("run2",low(100,-16,-8,6,.4,72,1.6),"walk 60\n"+"\n".join([RUN+"\nwait 1"]*84)); f.w(*bye)
    # the crater
    solo(f); 
    for dx,dy,dz,b in [(math.cos(a)*r,-1,math.sin(a)*r-8,m) for r,m in ((0,"amethyst_block"),(2,"amethyst_block"),(3.4,"crying_obsidian"),(4.6,"smooth_basalt")) for a in [2*math.pi*k/max(1,round(r*5)) for k in range(max(1,round(r*5)))]]: f.w(O+f"setblock {math.floor(x+dx)} {math.floor(y+dy)} {math.floor(z+dz)} {b}")
    def egg(s=4): f.w(star(0,-.6,-8,s).replace(STAR,"budding_amethyst"),star(1.5,-.4,-7,s*.6))
    egg(); f.rec("crater",low(100,-18,-8,5.6,.2,72,2),"wait 94"); f.rec("crater2",f"cam {x},{y+1.6},{z-8} 100 -34 8 1 64 .4 -20 7.2 1 64 .4","\n".join(["cmd execute at @e[tag=star] run particle minecraft:end_rod ~ ~1.4 ~ 1.2 1 1.2 .05 14 force\nwait 8"]*12))
    def mites(n=14,near=4): 
        for i in range(n): mob(f,"lacrima_mite",near+random.uniform(0,6),random.uniform(-5,5),scale=3.4,tag=f"q{i}",yaw=0)
        mob(f,"crystal_beetle",near+4,-2.6,scale=1.8,tag="b1",yaw=0); mob(f,"crystal_beetle",near+4.6,2.6,scale=1.8,tag="b2",yaw=0)
        mob(f,"crystal_beetle",near+2,-4.4,scale=1.5,tag="b3",yaw=20); mob(f,"crystal_beetle",near+2.4,4.4,scale=1.5,tag="b4",yaw=-20)
    solo(f); egg(); mites(18,5); f.rec("hatch",low(100,-20,-10,5.6,.2,74,2),"wait 94"); f.rec("hatch2",f"cam {x},{y+1},{z-6} 100 -58 7.4 1.4 66 .6 -44 6.8 1.4 66 .6","wait 94")
    for n,mv,c in (("m1","ice_make_ice_geyser",view(80,-26,-16,7.4,.8,76,2.6)),("m2","ice_make_snow_dragon",side(80,-70,-60,9,1,72,2.2)),("m3","ice_make_hammer",view(80,26,16,7,.6,76,2.8)),("m4","ice_make_battle_axe",side(80,70,60,8.4,.8,72,2))):
        solo(f); egg(); mites(12,3.4); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 3\ncast {mv}\nwait 13\n{KILL}\nwait 58")
    solo(f); egg(); mites(22,4); f.w("sneak on","face 180 20"); f.rec("low",front(100,196,178,3.4,.1,60,.6),"wait 60\nsneak off\nface 0 0\nwait 34"); f.w("sneak off")
    A=(("a0","guild_mage",-4,2.6),("a1","rune_bound_mate",-2.6,1.6),("a2","sailor",-1.3,2.8),("a3","island_warrior",1.3,2.8),("a4","ribbon_mage",2.6,1.6),("a5","ranger",4,2.6),("a6","lightning_heir",-3.4,4.4),("a7","iron_dragon_mage",3.4,4.4),("a8","guild_master",0,4.6))
    def all_(b=1.6): 
        for tg,l,s_,b_ in A: npc(f,tg,l,-b_-b,s_,yaw=180)
    solo(f); all_(); f.w("face 0 0"); f.rec("all",front(110,-10,8,4.6,.2,64,.9),"wait 104"); f.w("face 180 0"); f.rec("all2",front(110,158,176,4.4,.4,66,.9),"wait 104")
    solo(f); all_(.4); egg(); mites(20,6); M=("fire_blast","water_slicer","iron_dragons_roar","lightning_magic_chain_bolt","storm_shred","shadow_dragons_roar","raging_bolt","iron_dragons_lance","holy_ray"); f.w("prepare ice_make_ice_geyser")
    for n,c in (("charge",view(120,-22,-10,10,1.6,78,2.6)),("charge2",front(120,150,170,6,.6,74,1.6)),("charge3",f"fly 120 {x+13} {y+6} {z+5} {x} {y+1} {z-7} 74 {x+11} {y+5} {z+1} {x} {y+1} {z-7} 74")):
        if n!="charge": solo(f); all_(.4); egg(); mites(20,6)
        f.rec(n,c,"wait 4\n"+"\n".join(f"npc a{i} {m} windup 8 1.2 b{1+i%2}" for i,m in enumerate(M))+"\nwait 4\ncast ice_make_ice_geyser\nwait 4\n"+"\n".join(f"npc a{i} {m} release 10 1.3 b{1+i%2}" for i,m in enumerate(M))+"\nwait 5\n"+"\n".join(f"npc a{i} {m} impact 12 1.3 b{1+i%2}" for i,m in enumerate(M[:5]))+"\nshake 1\nwait 5\n"+"\n".join(f"cmd kill @e[tag=q{i}]" for i in range(20))+"\ncmd kill @e[tag=b1]\ncmd kill @e[tag=b2]\ncmd kill @e[tag=b3]\ncmd kill @e[tag=b4]\nwait 84")
    solo(f); f.w("cmd kill @e[tag=star]")
def demon(f,kind,fwd,side=0,scale=1.4,tag="boss",yaw=None):
    f.partner=f.partner or fwd; x,y,z=f.spot(fwd,side); f.w(f"demon {kind} {x} {y} {z} {yaws(f,180) if yaw is None else yaw} {scale} {tag}","wait 2","cmd team join film @e[tag=foe]")
def build(f,name,x,y,z,ex,ey,ez): f.dim="minecraft:overworld"; f.w("cmd gamemode spectator @p",O+f"tp @p {ex} {ey} {ez} 0 20","wait 70",O+f"forceload add {x-16} {z-16} {x+128} {z+128}","wait 100",O+f"place template arcaneguilds:story/{name} {x} {y} {z}","wait 60",O+f"place template arcaneguilds:story/{name} {x} {y} {z}","wait 40","cmd gamemode survival @p")
E1,TA,SW="arcaneguilds:edolas","arcaneguilds:tartaros","arcaneguilds:spirit_world"
# ---- 4 The Other You
def n04y(f):
    # his own magic only answers in Edolas with an X-Ball
    PL=(960.5,66,1007.5); f.start("n04",PL,180,3600,"fire_dragon_slayer",E1); XB="cmd effect give @p arcaneguilds:x_ball 900 0 true"
    def dbl(d=5): f.partner=d; x,y,z=f.spot(d); f.w(f"double {x} {y} {z} {yaws(f,180)}","wait 2","cmd team join film @e[tag=foe]")
    def two(d=5): solo(f); f.w("face 180 0"); dbl(d); f.w(XB,"wait 2")
    f.w("cmd gamemode survival @p")
    for n,mv,c in (("hit","crimson_lotus_fire_dragons_fist",side(100,-66,-54,7,.7,70,1.7)),("hit2","fire_dragons_roar",view(100,-26,-14,6.6,.6,74,2)),("hit3","fire_dragons_iron_fist",side(100,66,54,6.6,.7,70,1.6))):
        two(4); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 11\n"+sleep_(f,"double",5)+"\nshake 1\nwait 70")
    for n,d in (("lost",3.2),("lost2",4.2)):
        solo(f); dbl(4); f.w(sleep_(f,"double",4)); x,y,z=f.spot(d); f.rec(n,f"cam {x},{y+.4},{z} 90 -40 4.6 1.7 56 .3 -26 4.2 1.5 56 .3","wait 84")
def n04x(f):
    # Edolas
    def ed(at,yaw,time,school="fire_dragon_slayer"): f.start("n04",at,yaw,time,school,E1); f.w(f"cmd execute in {E1} positioned {at[0]} 0 {at[2]} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ {yaw} 0","wait 20","where")
    ed((960.5,66,1008.5),180,4000); f.w("cmd gamemode spectator @p")
    for n,a,b_ in (("world",(960,150,1262,960,98,1056),(960,122,1206,960,98,1056)),("world2",(930,316,1150,960,288,1056),(946,300,1112,960,288,1056)),("world3",(820,138,1300,980,212,1000),(850,142,1262,980,212,1000)),("world4",(960,69,1096,960,86,976),(960,69,1072,960,86,976))):
        f.w(f"cmd execute in {E1} run tp @p {a[0]} {a[1]} {a[2]} 180 20","wait 130"); f.rec(n,"fly 120 "+" ".join(map(str,a))+" 72 "+" ".join(map(str,b_))+" 72","wait 114")
    f.w("cmd gamemode survival @p")
    PL=(960.5,66,1007.5)
    ed(PL,180,3600)
    def dbl(d=5,s=0,yaw=None): f.partner=d; x,y,z=f.spot(d,s); f.w(f"double {x} {y} {z} {yaws(f,180) if yaw is None else yaw}","wait 2","cmd team join film @e[tag=foe]")
    def two(d=5): solo(f); f.w("face 180 0"); dbl(d)
    solo(f); f.rec("look",front(100,150,174,4,.1,60,.8),"wait 20\nface 220 -10\nwait 24\nface 150 -12\nwait 54")
    two(6); f.rec("met",side(110,-72,-58,8,.5,60,1.1),"wait 104"); f.rec("metme",front(90,168,180,2.6,.1,50,.4),"wait 84"); x,y,z=f.spot(6); f.rec("metyou",f"cam {x},{y+1.2},{z} 90 -12 2.6 .1 50 .2 0 2.4 .1 50 .2","wait 84")
    DN="ice_make_lance"
    for i,(mv,c) in enumerate((("water_slicer",side(90,-72,-62,7.4,.7,70,1.4)),("ice_make_eagle",view(90,-28,-18,6.6,.5,72,1.8)),("ice_make_hammer",side(90,70,60,7.6,.7,70,1.8)))):
        two(4.6); f.rec(f"down{i}",c,play("double",mv,8,8,1.3)+"\nlie on\nshake .8\nwait 60",1)
        f.w("lie on"); f.rec(f"up{i}","cam me 90 -34 4.6 2 62 1 -22 4.2 1.2 62 1","wait 30\nlie off\nwait 54"); f.w("lie off")
    two(4); f.w("prepare fire_dragons_iron_fist"); f.rec("hit",side(100,-70,-58,7,.6,68,1.4),"wait 6\ncast fire_dragons_iron_fist\nwait 11\n"+sleep_(f,"double",5)+"\nshake 1\nwait 70")
    two(4); f.w("prepare fire_dragons_roar"); f.rec("hit2",view(100,-26,-14,6.6,.6,74,2),"wait 6\ncast fire_dragons_roar\nwait 11\n"+sleep_(f,"double",5)+"\nshake 1\nwait 70")
    x,y,z=f.spot(5); f.rec("lost",f"cam {x},{y+.4},{z} 90 -40 3.6 1.4 58 .2 -26 3.3 1.2 58 .2","wait 84")
    two(2.2); f.w(sleep_(f,"double",2.2)); f.rec("hand",side(110,-64,-50,5.4,.8,58,.4),"wait 30\nswing\nwait 74"); solo(f); dbl(2.2); f.rec("friends","cam me 110 150 5 .6 56 .6 172 4.6 .6 56 .6","face 180 0\nwait 104")
def n04(f):
    # the ring they jump through, in our world
    f.start("n04",(-723.5,67,642.5),0,12200,"fire"); f.mow(14); x,y,z=f.at; RZ=z+12
    for k in range(40):
        a=2*math.pi*k/40; f.w(O+f"setblock {math.floor(x+math.cos(a)*5)} {math.floor(y+5+math.sin(a)*5)} {math.floor(RZ)} chiseled_deepslate")
    swirl="\n".join([f"cmd execute in minecraft:overworld run particle minecraft:dust{{color:[0.55,0.95,0.35],scale:3}} {x} {y+5} {RZ} 1.9 1.9 .1 0 60 force\ncmd execute in minecraft:overworld run particle minecraft:end_rod {x} {y+5} {RZ} 1.6 1.6 .1 .05 10 force\nwait 2"]*48)
    f.w("cmd weather clear"); solo(f); f.w("face 0 -6"); f.rec("ring",low(100,-14,-6,5.6,.3,72,2.6),"keys w sprint\n"+"\n".join(swirl.split("\n")[:42])+"\nhand off\n"+"\n".join(swirl.split("\n")[:102]),1); f.rec("ring2",f"fly 100 {x-8} {y+1.4} {z-6} {x} {y+4.4} {RZ} 72 {x-3} {y+1.4} {z-2} {x} {y+4.8} {RZ} 72",swirl)
    # Edolas
    def ed(at,yaw,time,school="fire_dragon_slayer"): f.start("n04",at,yaw,time,school,E1); f.w(f"cmd execute in {E1} positioned {at[0]} 0 {at[2]} positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ {yaw} 0","wait 20","where")
    ed((320.5,69,-400.5),180,3000); f.w("cmd gamemode spectator @p")
    for n,a in (("world",(320,150,-330,320,100,-560)),("world2",(200,110,-440,330,80,-590)),("world3",(-560,120,-470,-640,80,-590))):
        f.w(f"cmd execute in {E1} run tp @p {a[0]} {a[1]} {a[2]} 180 20","wait 90"); f.rec(n,f"fly 110 {a[0]} {a[1]} {a[2]} {a[3]} {a[4]} {a[5]} 72 {a[0]+(a[3]-a[0])*.14:.0f} {a[1]-6} {a[2]+(a[5]-a[2])*.14:.0f} {a[3]} {a[4]} {a[5]} 72","wait 104")
    f.w("cmd gamemode survival @p")
    PL=(320.5,69,-556.5)
    ed(PL,0,3600)
    def dbl(d=5,s=0,yaw=None): f.partner=d; x,y,z=f.spot(d,s); f.w(f"double {x} {y} {z} {yaws(f,180) if yaw is None else yaw}","wait 2","cmd team join film @e[tag=foe]")
    def two(d=5): solo(f); f.w("face 0 0"); dbl(d)
    solo(f); f.rec("look",front(100,150,174,4,.1,60,.8),"wait 20\nface 40 -10\nwait 24\nface -30 -12\nwait 54")
    two(6); f.rec("met",side(110,-72,-58,8,.5,60,1.1),"wait 104"); f.rec("metme",front(90,168,180,2.6,.1,50,.4),"wait 84"); x,y,z=f.spot(6); f.rec("metyou",f"cam {x},{y+1.2},{z} 90 -12 2.6 .1 50 .2 0 2.4 .1 50 .2","wait 84")
    DN="ice_make_lance"
    for i,(mv,c) in enumerate((("water_slicer",side(90,-72,-62,7.4,.7,70,1.4)),("ice_make_eagle",view(90,-28,-18,6.6,.5,72,1.8)),("ice_make_hammer",side(90,70,60,7.6,.7,70,1.8)))):
        two(4.6); f.rec(f"down{i}",c,play("double",mv,8,8,1.3)+"\nlie on\nshake .8\nwait 60",1)
        f.w("lie on"); f.rec(f"up{i}","cam me 90 -34 4.6 2 62 1 -22 4.2 1.2 62 1","wait 30\nlie off\nwait 54"); f.w("lie off")
    two(4); f.w("prepare fire_dragons_iron_fist"); f.rec("hit",side(100,-70,-58,7,.6,68,1.4),"wait 6\ncast fire_dragons_iron_fist\nwait 11\n"+sleep_(f,"double",5)+"\nshake 1\nwait 70")
    two(4); f.w("prepare fire_dragons_roar"); f.rec("hit2",view(100,-26,-14,6.6,.6,74,2),"wait 6\ncast fire_dragons_roar\nwait 11\n"+sleep_(f,"double",5)+"\nshake 1\nwait 70")
    x,y,z=f.spot(5); f.rec("lost",f"cam {x},{y+.4},{z} 90 -40 3.6 1.4 58 .2 -26 3.3 1.2 58 .2","wait 84")
    two(2.2); f.w(sleep_(f,"double",2.2)); f.rec("hand",side(110,-64,-50,5.4,.8,58,.4),"wait 30\nswing\nwait 74"); solo(f); dbl(2.2); f.rec("friends","cam me 110 150 5 .6 56 .6 172 4.6 .6 56 .6","face 0 0\nwait 104")
# ---- 9 The Eighth Door
LX,LY,LZ=5200,150,4000
def n09x(f):
    def isle(x,z,y=21,yaw=0,time=6000): f.at=(LX+x+.5,LY+y,LZ+z+.5); f.yaw=yaw; t(f,time); f.w("cmd gamemode survival @p"); f.place(); f.w("wait 20")
    f.start("n09",(LX+48.5,LY+21,LZ+48.5),0,1500,"high_speed"); isle(48,50,21,180,1500); A=("townsfolk","guild_mage","ranger","sailor","guild_clerk","ribbon_mage","village_elder")
    solo(f); [npc(f,f"a{i}",l,2.6+abs(i-3)*.12,(i-3)*1.15,yaw=(i-3)*14) for i,l in enumerate(A)]; f.w("face 180 0"); f.rec("ask",side(110,-60,-44,6.8,1,62,.8),"wait 104"); f.rec("ask2","cam me 110 20 5 1 62 1 6 4.6 1 62 1","wait 104")
def n09y(f):
    f.at=(LX+48.5,LY+21,LZ+50.5); f.yaw=180
    f.start("n09",f.at,180,1500,"high_speed"); f.w("cmd gamemode survival @p"); f.place(); solo(f); f.w("face 180 0","wait 80")
    for n in ("tell","tell2"): f.rec(n,front(100,164,178,2.6,.1,50,.4),"wait 94")
def n09(f):
    build(f,"labyrinth",LX,LY,LZ,LX+48,LY+50,LZ-20)
    def isle(x,z,y=21,yaw=0,time=6000): f.at=(LX+x+.5,LY+y,LZ+z+.5); f.yaw=yaw; t(f,time); f.w("cmd gamemode survival @p"); f.place(); f.w("wait 20")
    f.start("n09",(LX+48.5,LY+21,LZ+48.5),0,6000,"high_speed")
    f.w("cmd gamemode spectator @p"); f.rec("maze",f"fly 120 {LX-30} {LY+58} {LZ-34} {LX+48} {LY+20} {LZ+48} 70 {LX-8} {LY+50} {LZ-30} {LX+48} {LY+20} {LZ+48} 70","wait 114"); f.rec("maze2",f"fly 120 {LX+48} {LY+34} {LZ-40} {LX+48} {LY+22} {LZ+48} 74 {LX+48} {LY+30} {LZ-16} {LX+48} {LY+22} {LZ+48} 74","wait 114"); f.w("cmd gamemode survival @p")
    # three doors on the hall
    isle(48,44)
    for dx in (-5,0,5):
        X,Z=LX+48+dx,LZ+55
        f.w(O+f"fill {X-2} {LY+21} {Z} {X+2} {LY+26} {Z} quartz_bricks",O+f"fill {X-1} {LY+21} {Z} {X+1} {LY+24} {Z} black_concrete",O+f"setblock {X} {LY+25} {Z} gold_block",O+f"setblock {X-2} {LY+25} {Z-1} soul_lantern",O+f"setblock {X+2} {LY+25} {Z-1} soul_lantern")
    solo(f); f.w("face 0 0"); f.rec("doors",low(110,-14,-4,5.4,.2,74,1.4),"wait 30\nface -28 0\nwait 24\nface 28 0\nwait 24\nface 0 0\nwait 26"); f.rec("doors2",f"fly 100 {LX+48.5} {LY+25} {LZ+34} {LX+48.5} {LY+23.4} {LZ+55} 72 {LX+48.5} {LY+23.6} {LZ+39} {LX+48.5} {LY+23.4} {LZ+55} 72","wait 94")
    f.rec("choose",front(100,166,180,3,.1,54,.4),"wait 20\nface 26 0\nwait 20\nface -26 0\nwait 20\nface 0 0\nwait 34"); f.rec("enter",low(90,-10,-4,4.6,.2,70,1),"keys w\nwait 74\nhand off\nwait 10",1); isle(48,44)
    for n,(ix,iz,tm,kind,sc,mv,c) in dict(r1=(16,16,2000,"dire_wolf",1.6,"high_speed_kick_barrage",view(80,-26,-16,7,.6,74,2)),r2=(16,80,5200,"horned_toad",2.6,"high_speed_comet_drop",side(80,-70,-60,9,.9,72,2)),r3=(48,16,9500,"golem",2.2,"falcon_heavenward",view(80,26,16,7.6,.7,76,3)),r4=(80,48,11900,"giant_scorpion",2.4,"high_speed_whirlwind_kick",side(80,70,60,9,.9,72,2)),r5=(80,80,12800,"weretiger",1.9,"high_speed_sonic_heel",view(80,-28,-18,7,.6,76,2.4)),r6=(48,80,13800,"sand_beast",2.4,"high_speed_rush",side(80,-70,-58,9,.9,72,2)),r7=(16,48,15500,"ogre",2.4,"high_speed_gale_strike",view(80,24,14,7.6,.6,76,3))).items():
        isle(ix,iz-4,31 if n=="r7" else 21,0,tm); solo(f); f.w("face 0 0"); [mob(f,kind,5+k%2,(k-1)*2.2,scale=sc,tag=f"q{k}") for k in ((1,) if sc>2 else (0,1,2))]; f.w(f"prepare {mv}"); f.rec(n,c,f"wait 3\ncast {mv}\nwait 12\n{KILL}\nwait 58")
    isle(48,44,21,0,17800); solo(f); f.w("face 0 10","sneak on"); f.rec("shouldgo",front(100,192,176,3.2,.1,54,.5),"wait 94"); f.w("sneak off")
    for dx in (-5,5): X,Z=LX+48+dx,LZ+55; f.w(O+f"fill {X-2} {LY+21} {Z-1} {X+2} {LY+26} {Z} air")
    solo(f); f.w("face 0 0"); f.rec("eighth",low(110,-10,-3,5,.2,72,1.4),"wait 50\nkeys w\nwait 54",1); isle(48,44,21,0,17800); f.rec("eighth2",f"fly 110 {LX+48.5} {LY+23} {LZ+46} {LX+48.5} {LY+23.2} {LZ+55} 66 {LX+48.5} {LY+23} {LZ+53.4} {LX+48.5} {LY+23.2} {LZ+55} 66","wait 104")
    isle(16,76,21,0,18200)
    for n,l,k in (("keep1","dorma_anim","story_beast"),("keep2","lullaby_demon","story_beast")):
        solo(f); npc(f,"boss",l,13,0,kind=k,scale=2.2); f.w("face 0 -8"); f.rec(n,low(110,-16,-8,5.2,.1,76,5),"wait 104")
    t(f,1500); isle(48,40,21,180,1500); A=("townsfolk","guild_mage","ranger","sailor","guild_clerk","ribbon_mage","village_elder")
    solo(f); [npc(f,f"a{i}",l,2.4+abs(i-3)*.12,(i-3)*1.15,yaw=(i-3)*14) for i,l in enumerate(A)]; f.w("face 180 0"); f.rec("ask",side(110,-60,-44,6.6,1,62,.8),"wait 104"); f.rec("ask2","cam me 110 20 5 1 62 1 6 4.6 1 62 1","wait 104"); f.rec("tell",front(100,164,178,2.6,.1,50,.4),"wait 94")
# ---- 10 Three Friends
FR=(("a","lightning_heir",-1.7),("b","rival_ice_mage",1.7),("c","iron_dragon_mage",-3.2))
def n10x(f):
    # open floors floating in front of the cube, bright enough to see everyone
    T=f"cmd execute in {TA} run "; X,Y,Z=0,112,44
    f.start("n10",(X+.5,Y,Z+.5),180,18000,"demon",TA); f.w("cmd gamemode spectator @p",T+f"tp @p {X} {Y+6} {Z} 180 10","wait 60")
    def floor(a,b,rim,lamp,post):
        f.w(T+f"fill {X-24} {Y-3} {Z-24} {X+24} {Y+12} {Z+24} air")
        for r,y,m in ((22,Y-1,a),(19,Y-2,a),(14,Y-3,a)): f.w(T+f"fill {X-r} {y} {Z-r} {X+r} {y} {Z+r} {m}")
        for r in (22,16,10,4): f.w(T+f"fill {X-r} {Y-1} {Z-r} {X+r} {Y-1} {Z+r} {rim if r==22 else b} outline" if False else T+f"fill {X-r} {Y-1} {Z-r} {X+r} {Y-1} {Z-r} {rim if r==22 else b}",T+f"fill {X-r} {Y-1} {Z+r} {X+r} {Y-1} {Z+r} {rim if r==22 else b}",T+f"fill {X-r} {Y-1} {Z-r} {X-r} {Y-1} {Z+r} {rim if r==22 else b}",T+f"fill {X+r} {Y-1} {Z-r} {X+r} {Y-1} {Z+r} {rim if r==22 else b}")
        for k,(dx,dz) in enumerate(((-20,-20),(20,-20),(-20,-7),(20,-7),(-20,7),(20,7),(-20,20),(20,20))):
            h=(9,8,5,7,8,4,6,9)[k]; f.w(T+f"fill {X+dx-1} {Y} {Z+dz-1} {X+dx+1} {Y+h-2} {Z+dz+1} {post}",T+f"fill {X+dx} {Y+h-1} {Z+dz} {X+dx} {Y+h} {Z+dz} {lamp}")
        f.w(T+f"fill {X-18} {Y+10} {Z-18} {X+18} {Y+10} {Z+18} light[level=15] replace air",T+f"fill {X-18} {Y+4} {Z-18} {X+18} {Y+4} {Z+18} light[level=12] replace air","wait 30")
    def at(z=0): f.at=(X+.5,Y,Z+z+.5); f.yaw=180; f.w("cmd gamemode survival @p"); f.place(); f.w("wait 20")
    def team(n=3,back=0): [npc(f,tg,l,-back-.3*(i==2),s,yaw=f.yaw) for i,(tg,l,s) in enumerate(FR[:n])]
    floor("polished_blackstone_bricks","gilded_blackstone","chiseled_polished_blackstone","shroomlight","polished_basalt")
    at(6); solo(f); team(); f.rec("four",view(100,-14,-6,6.4,.5,72,2),"wait 94"); f.rec("four2",front(100,164,180,4.6,0,62,.6),"wait 94")
    looks=dict(one=("red_nether_bricks","magma_block","chiseled_nether_bricks","shroomlight","nether_bricks"),two=("packed_ice","blue_ice","polished_diorite","sea_lantern","prismarine_bricks"),three=("polished_deepslate","iron_block","chiseled_deepslate","ochre_froglight","deepslate_bricks"))
    for n,(k,left,who,mv) in dict(one=(0,3,"a","thunder_palace"),two=(1,2,"b","ice_make_snow_dragon"),three=(4,1,"c","iron_dragons_roar")).items():
        floor(*looks[n]); at(5); solo(f); demon(f,k,10,scale=1.7); team(left); f.rec(n+"boss",view(100,-24,-14,6.4,.5,74,2),"wait 94")
        solo(f); demon(f,k,8,scale=1.7); l=dict((a,b) for a,b,_ in FR)[who]; npc(f,who,l,2.4,0,yaw=f.yaw); f.rec(n+"hold",view(100,-30,-20,7,.8,72,1.9),f"npc {who} {mv} windup 10 1.4 boss\nwait 6\nkeys d sprint\nwait 6\nnpc {who} {mv} release 12 1.5 boss\nwait 6\nnpc {who} {mv} impact 12 1.5 boss\nshake 1\nwait 66",1)
        at(5); solo(f); npc(f,who,l,2.4,0,yaw=f.yaw); x,y,z=f.spot(2.4); f.w(f"cmd tp @p {X+.5} {Y} {Z+21.5} 180 0"); f.rec(n+"go",f"cam {x},{y+1.2},{z} 100 168 3.6 .1 60 .6 180 3.3 .1 60 .6",f"cmd execute as @e[tag={who}] at @s run tp @s ~ ~ ~ {yaws(f,180)} 0\nwait 40\ncmd execute as @e[tag={who}] at @s run tp @s ~ ~ ~ {f.yaw} 0\nwait 54")
    floor("obsidian","crying_obsidian","gold_block","pearlescent_froglight","purpur_pillar"); at(6)
    solo(f); f.w("face 180 -4"); f.rec("alone",front(100,192,176,3.4,.1,58,.6),"wait 94")
    solo(f); demon(f,5,15,scale=2.1); f.rec("king",view(120,-24,-14,6.8,.5,76,3),"wait 114"); demon(f,5,15,scale=2.1)
    solo(f); demon(f,5,9,scale=2.1); f.rec("kinghit",side(100,-70,-60,11,1.2,72,2.8),play("boss","fire_blast",10,8,2.6)+"\nlie on\nshake 1.4\nwait 60",1); f.w("lie off")
    solo(f); f.w("lie on","wait 4"); f.rec("downup",front(110,196,178,3.2,.4,56,.4),"wait 40\nlie off\nface 180 24\nwait 64"); f.w("lie off")
    for p,sch in (("demonization","demon"),):
        solo(f); demon(f,5,9,scale=2.1); f.w("face 180 6"); f.rec("turn",front(130,156,176,3.6,-.1,60,.9),f"wait 20\npower {p}\nwait 24\nface 180 -6\nwait 80"); f.rec("turned",view(110,-26,-16,6.4,.5,76,2.8),"wait 104")
    for n,mv,c in (("fin","soul_extinctor",view(120,-26,-14,8,.6,78,3)),("fin2","evil_explosion",side(120,-70,-58,11,1.2,74,2.8)),("fin3","darkness_stream",view(120,24,12,8,.6,78,3))):
        solo(f); demon(f,5,7.6,scale=2.1); f.w("power demonization","wait 40",f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 13\nshake 1.4\n{KILL}\nwait 94")
    solo(f); f.w("power demonization","wait 40"); team(3,back=5); f.w("face 180 0"); f.rec("behind",f"cam me 130 150 4.6 .5 62 .7 176 4.2 .4 62 .7","wait 50\nface 0 0\nwait 74"); f.w("clear")
    solo(f); team(3); f.w("face 180 0"); f.rec("together",front(110,164,182,4.4,0,60,.7),"wait 104")
def n10z(f):
    # the four of them close together, so the upright cut holds everyone
    X,Y,Z=0,112,44; T=f"cmd execute in {TA} run "; FULL="satan_soul_full"
    TEAM=(("a","lightning_heir",-1.05,0),("b","rival_ice_mage",1.05,0),("c","iron_dragon_mage",2.05,-.25))
    f.start("n10",(X+.5,Y,Z+6.5),180,18000,"demon",TA); f.w("cmd gamemode survival @p"); f.place(); f.w("wait 40")
    def team(back=0,yaw=None): [npc(f,t_,l,-back+d,s_,yaw=f.yaw if yaw is None else yaw) for t_,l,s_,d in TEAM]
    def mid(n,t_,a,b,d,h,fov,up,act,mouse=0): x,y,z=f.spot(0,.5); f.rec(n,f"cam {x},{y+1.1},{z} {t_} {a} {d} {h} {fov} {up} {b} {d*.92:.2f} {h} {fov} {up}",act)
    solo(f); team(); f.w("face 180 0"); mid("four",100,-14,-6,8.4,.5,56,1.5,"wait 94"); mid("four2",100,168,182,7.4,-.1,50,.5,"wait 94"); mid("together",110,170,182,7,-.1,50,.6,"wait 104")
    solo(f); f.w("face 180 0",f"prepare {FULL}",f"cast {FULL}","wait 50"); team(back=4.5); f.rec("behind","cam me 130 158 5.6 .6 58 .7 176 5.2 .5 58 .7","wait 50\nface 0 0\nwait 74"); f.w("clear")
def n10y(f):
    # he turns into a demon himself to beat the king
    X,Y,Z=0,112,44; FULL="satan_soul_full"
    f.start("n10",(X+.5,Y,Z+6.5),180,18000,"demon",TA); f.w("cmd gamemode survival @p"); f.place(); f.w("wait 40")
    solo(f); demon(f,5,9,scale=2.1); f.w("face 180 6",f"prepare {FULL}"); f.rec("turn",front(130,156,176,3.8,-.1,62,.9),f"wait 16\ncast {FULL}\nwait 24\nface 180 -6\nwait 84"); f.rec("turned",view(110,-26,-16,6.4,.5,76,2.6),"wait 104"); f.w("clear")
    for n,mv,c in (("fin","soul_extinctor",view(120,-24,-12,7,.6,78,2.8)),("fin2","evil_explosion",side(120,-62,-50,9,1,76,2.8)),("fin3","darkness_stream",view(120,24,12,7,.6,78,2.8))):
        solo(f); f.w(f"prepare {FULL}",f"cast {FULL}","wait 50"); demon(f,5,7,scale=2.1); f.w("face 180 0",f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 13\nshake 1.4\n{KILL}\nwait 94"); f.w("clear")
def n10w(f):
    # his friends show on both sides of his wings
    X,Y,Z=0,112,44; FULL="satan_soul_full"
    f.start("n10",(X+.5,Y,Z+1.5),180,18000,"demon",TA); f.w("cmd gamemode survival @p"); f.place(); f.w("wait 40")
    for n,h,d,sides in (("behind",2.3,6.4,(-2.3,2.1,3.1)),("behind2",3.2,7,(-1.9,.2,2))):
        solo(f); f.w("face 180 0","school demon",f"prepare {FULL}",f"cast {FULL}","wait 50"); [npc(f,t_,l,-4,sd,yaw=180) for (t_,l),sd in zip((("a","lightning_heir"),("b","rival_ice_mage"),("c","iron_dragon_mage")),sides)]
        f.rec(n,f"cam me 130 166 {d} {h} 58 .7 178 {d*.94:.2f} {h} 58 .7","wait 50\nface 0 0\nwait 74"); f.w("clear")
def n10(f):
    f.start("n10",(0.5,101,-30.5),180,18000,"demon",TA)
    f.w("cmd gamemode spectator @p"); f.rec("cube","fly 120 -70 128 60 0 120 -69 72 -52 122 40 0 120 -69 72","wait 114"); f.rec("cube2","fly 120 60 106 40 0 124 -69 72 44 104 26 0 126 -69 72","wait 114"); f.w("cmd gamemode survival @p")
    def at(x,y,z,yaw=180): f.at=(x+.5,y,z+.5); f.yaw=yaw; f.place(); f.w("wait 20")
    def team(n=3,back=0): [npc(f,tg,l,-back-.3*(i==2),s,yaw=f.yaw) for i,(tg,l,s) in enumerate(FR[:n])]
    at(0,101,-22); solo(f); team(); f.rec("four",low(100,-14,-6,5.6,.1,72,2.4),"wait 94"); f.rec("four2",front(100,164,180,4.6,0,62,.6),"wait 94")
    at(0,101,-70); solo(f); team(); f.rec("hall",view(100,-16,-8,7,.6,76,2),"wait 94")
    for n,(p,k,left,who,mv) in dict(one=((0,102,-79),0,3,"a","thunder_palace"),two=((0,111,-69),1,2,"b","ice_make_snow_dragon"),three=((0,132,-70),4,1,"c","iron_dragons_roar")).items():
        at(*p); solo(f); demon(f,k,10,scale=1.5); team(left); f.rec(n+"boss",low(100,-18,-10,6,.1,76,3.4),"wait 94")
        solo(f); demon(f,k,8,scale=1.5); l=dict((a,b) for a,b,_ in FR)[who]; npc(f,who,l,2.4,0,yaw=f.yaw); f.rec(n+"hold",view(100,-28,-18,7,.6,74,2.4),f"npc {who} {mv} windup 10 1.4 boss\nwait 6\nkeys d sprint\nwait 6\nnpc {who} {mv} release 12 1.5 boss\nwait 6\nnpc {who} {mv} impact 12 1.5 boss\nshake 1\nwait 66",1)
        x,y,z=f.spot(2.4); f.rec(n+"go",f"cam {x},{y+1.2},{z} 100 168 3.6 .1 60 .6 180 3.3 .1 60 .6",f"cmd execute as @e[tag={who}] at @s run tp @s ~ ~ ~ {yaws(f,180)} 0\nwait 40\ncmd execute as @e[tag={who}] at @s run tp @s ~ ~ ~ {f.yaw} 0\nwait 54")
    at(0,157,-50); solo(f); f.w("face 180 -4"); f.rec("alone",front(100,192,176,3.4,.1,58,.6),"wait 94")
    solo(f); demon(f,5,15,scale=2.1); f.rec("king",low(120,-18,-8,5.6,.1,76,4.4),"wait 114"); demon(f,5,15,scale=2.1)
    solo(f); demon(f,5,9,scale=2.1); f.rec("kinghit",side(100,-70,-60,11,1.2,72,2.8),play("boss","fire_blast",10,8,2.6)+"\nlie on\nshake 1.4\nwait 60",1); f.w("lie off")
    solo(f); f.w("lie on","wait 4"); f.rec("downup",front(110,196,178,3.2,.4,56,.4),"wait 40\nlie off\nface 180 24\nwait 64"); f.w("lie off")
    for p,sch in (("demonization","demon"),):
        solo(f); demon(f,5,9,scale=2.1); f.w("face 180 6"); f.rec("turn",front(130,156,176,3.6,-.1,60,.9),f"wait 20\npower {p}\nwait 24\nface 180 -6\nwait 80"); f.rec("turned",low(110,-22,-12,5.4,.1,76,3.6),"wait 104")
    for n,mv,c in (("fin","soul_extinctor",view(120,-26,-14,8,.6,78,3.8)),("fin2","evil_explosion",side(120,-70,-58,11,1.2,74,2.8)),("fin3","darkness_stream",view(120,24,12,8,.6,78,3.8))):
        solo(f); demon(f,5,7.6,scale=2.1); f.w("power demonization","wait 40",f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 13\nshake 1.4\n{KILL}\nwait 94")
    solo(f); f.w("power demonization","wait 40"); team(3,back=5); f.w("face 180 0"); f.rec("behind",f"cam me 130 150 4.6 .5 62 .7 176 4.2 .4 62 .7","wait 50\nface 0 0\nwait 74"); f.w("clear")
    solo(f); team(3); f.w("face 180 0"); f.rec("together",front(110,164,182,4.4,0,60,.7),"wait 104")
# ---- 11 Twelve Keys
def n11y(f):
    # every star outfit again with full magic, so none of them runs out before the camera rolls
    f.start("n11",(286.5,65,-438.5),180,12500,"celestial_spirit")
    def dress(s_): f.w("school celestial_spirit","wait 4",f"power star_dress_{s_}","wait 30")
    for i,s_ in enumerate("aries taurus gemini cancer leo virgo libra scorpio sagittarius capricorn aquarius pisces".split()):
        solo(f); t(f,12300+i*15); f.w("face 180 0"); dress(s_); f.rec("d"+s_[:4],front(50,166,176,3.6,0,56,.4),"swing\nwait 40"); f.w("clear")
    for n,s_,mv,c in (("w1","leo","pool_b_lion_maiden",view(110,-26,-14,7.6,.7,76,2.8)),("w2","sagittarius","star_shot",side(110,-64,-52,8.6,1,74,2.6)),("w3","aquarius","urano_metria",view(120,24,12,8,.8,78,3.2))):
        t(f,12900); solo(f); npc(f,"boss","dorma_anim",7,0,kind="story_beast",scale=2); dress(s_); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 16\n{KILL}\nshake 1.2\nwait 84"); f.w("clear")
def n11z(f):
    # the hall with twelve of them lined up along the carpet, waiting
    f.start("n11",(0.5,101,-66.5),180,18000,"celestial_spirit",SW); solo(f)
    for i in range(12): npc(f,f"s{i}","lion_spirit" if i in (0,1) else "spirit_herald" if i%4<2 else "celestial_mage" if False else "lion_spirit",20+(i//2)*3,(-3.4 if i%2 else 3.4),yaw=305 if i%2 else 55)
    f.w("wait 10"); f.rec("hall3","fly 120 0.5 107 -76 0.5 103.5 -108 64 0.5 104.5 -83 0.5 103 -108 64","wait 114"); f.rec("hall4","fly 120 0.5 103.4 -80 0.5 103.6 -108 66 0.5 103.2 -86 0.5 103.4 -108 66","wait 114")
def n11w(f):
    f.start("n11",(286.5,65,-438.5),180,13200,"celestial_spirit"); solo(f); npc(f,"leo","lion_spirit",4,0,yaw=180); npc(f,"boss","dorma_anim",12,0,kind="story_beast",scale=2); f.w(sleep_(f,"leo",4),"wait 10")
    for n,a,b in (("fallen",4.6,.9),("fallen2",4.6,-.9)): x,y,z=f.spot(a,b); f.rec(n,f"cam {x},{y+.4},{z} 100 30 4.6 1.5 60 .7 16 4.2 1.3 60 .7","wait 94")
def n11(f):
    f.start("n11",(286.5,65,-438.5),180,12000,"celestial_spirit"); f.mow(14)
    solo(f); f.w("cmd item replace entity @p weapon.mainhand with arcaneguilds:key_leo"); f.rec("keys",front(100,164,180,2.8,0,52,.1),"wait 94"); f.w("cmd clear @p")
    for n,mv,k,tm,c in (("c1","open_gate_taurus","ogre",3000,view(100,-26,-14,8,.8,74,2.6)),("c2","open_gate_leo","weretiger",6000,side(100,-70,-58,9,.9,70,1.8)),("c3","open_gate_aquarius","golem",12300,view(100,26,14,8,.8,76,2.8))):
        t(f,tm); solo(f); mob(f,k,7,0,scale=1.9,yaw=0); f.w(f"prepare {mv}"); f.rec(n,c,f"wait 4\ncast {mv}\nwait 30\n{KILL}\nwait 64")
    t(f,13200); solo(f); npc(f,"leo","lion_spirit",4,0,yaw=180); npc(f,"boss","dorma_anim",12,0,kind="story_beast",scale=2); f.rec("falls",view(110,-24,-14,8,.6,76,3.8),play("boss","fire_blast",12,8,3,"leo")+"\n"+sleep_(f,"leo",4)+"\nshake 1.4\nwait 74")
    x,y,z=f.spot(4); f.rec("fallen",f"cam {x},{y+.4},{z} 100 30 4 1.4 60 .4 16 3.6 1.2 60 .4","wait 94"); f.rec("decide",front(100,190,176,3,.1,54,.4),"wait 40\nface 180 -8\nwait 54")
    solo(f); f.w("face 180 0"); f.rec("borrow",front(130,150,176,3.8,-.1,60,.8),"wait 14\npower star_dress_leo\nwait 104"); f.w("clear")
    D="aries taurus gemini cancer leo virgo libra scorpio sagittarius capricorn aquarius pisces".split()
    for i,s_ in enumerate(D): solo(f); t(f,12900+i*20); f.w("face 180 0",f"power star_dress_{s_}","wait 44"); f.rec("d"+s_[:4],front(50,160,172,3.4,0,56,.5),"swing\nwait 40"); f.w("clear")
    for n,s_,mv,c in (("w1","leo","pool_b_lion_maiden",view(110,-26,-14,8,.7,78,3.4)),("w2","sagittarius","star_shot",side(110,-70,-58,10,1,72,2.4)),("w3","aquarius","urano_metria",view(120,24,12,8.4,.8,80,4))):
        solo(f); npc(f,"boss","dorma_anim",8,0,kind="story_beast",scale=2); f.w(f"power star_dress_{s_}","wait 40",f"prepare {mv}"); f.rec(n,c,f"wait 6\ncast {mv}\nwait 16\n{KILL}\nshake 1.2\nwait 84"); f.w("clear")
    # the spirit world, where they wait
    f.start("n11",(0.5,101,-66.5),180,18000,"celestial_spirit",SW); [npc(f,f"s{i}",l,14+abs(i-3)*1.4,(i-3)*2.4) for i,l in enumerate(("lion_spirit","spirit_herald","saint","spirit_herald","lion_spirit","spirit_herald","lion_spirit")) if l!="saint"]
    f.rec("hall",low(120,-12,-4,5.6,.2,74,2),"wait 114"); f.rec("hall2","fly 120 0 112 -64 0 108 -120 72 0 107 -84 0 108 -124 72","wait 114")
def saved(f): f.w("wait 10")
if __name__=="__main__":
    f=Night("n"); f.setup()
    for p in sys.argv[2:]: globals()[p](f)
    f.save("../games/"+sys.argv[1]); print(sys.argv[1],len(f.o),"lines",sum(l.startswith("rec ") for l in f.o),"takes")
