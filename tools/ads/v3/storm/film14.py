# film14.py <out> <parts...>: every take of "The Storm Eater"
import sys,random; sys.path.insert(0,"D:/FairyCraft/workshop/story12"); import lib,cave,crag; from lib import *
FEED=["cmd effect clear @p minecraft:hunger","cmd effect give @p resistance infinite 4 true","cmd effect give @p saturation 1 20 true"]    # an empty stomach makes him flash red every four seconds
_boss,_alone=Film.boss,Film.alone
def boss(s,*a,**k): s.w(*FEED); _boss(s,*a,**k)
def alone(s,*a,**k): s.w(*FEED); _alone(s,*a,**k)
Film.boss,Film.alone=boss,alone
S["w14"]=("clover_hills","Thunderhoof",3.6,(-676.5,69,-138.5),0,2300,0)
BOLT="cmd execute at @p run summon minecraft:lightning_bolt ~ ~ ~"
def spark(n=4,every=3): return "\n".join(["cmd execute at @p run particle minecraft:electric_spark ^-.35 ^.95 ^.35 .08 .1 .08 .25 7 force\nwait %d"%every]*n)
def pops(n,every=4): return "\n".join(["cmd execute at @p run particle minecraft:electric_spark ~ ~1 ~ .4 .6 .4 .5 16 force\nwait %d"%every]*n)
def field(f):
    X,Y,Z=-676,69,-126; f.arrive()
    for dx in range(-17,18):
        h=int((17*17-dx*dx)**.5)+random.choice((-1,0,0,1))
        if h<1: continue
        for b in "wheat hay_block carved_pumpkin jack_o_lantern pumpkin oak_fence spruce_fence oak_fence_gate spruce_fence_gate poppy dandelion cornflower oxeye_daisy azure_bluet tall_grass short_grass grass_block_x".split()[:-1]:
            f.w(f"cmd execute in minecraft:overworld run fill {X+dx} {Y-1} {Z-h} {X+dx} {Y+6} {Z+h} air replace minecraft:{b}")
        f.w(f"cmd execute in minecraft:overworld run fill {X+dx} {Y-2} {Z-h} {X+dx} {Y} {Z+h} grass_block replace minecraft:farmland")
        f.w(f"cmd execute in minecraft:overworld run fill {X+dx} {Y-2} {Z-h} {X+dx} {Y} {Z+h} grass_block replace minecraft:water")
    for i in range(90): f.w(f"cmd execute in minecraft:overworld run setblock {X+random.randint(-11,11)} {Y-2} {Z+random.randint(-11,11)} "+random.choice(("coarse_dirt","dirt_path","coarse_dirt","rooted_dirt"))+" replace")
    f.w("cmd kill @e[type=item]","wait 40")
def build(f):
    f.w("cmd gamerule doFireTick false","cmd gamemode spectator @p")
    x,y,z=cave.C; f.w(f"cmd execute in minecraft:overworld run tp @p {x} {y} {z}","wait 60"); f.w(*cave.build()); f.w("wait 40")
    x,y,z=crag.C; f.w(f"cmd execute in minecraft:overworld run tp @p {x} {y+3} {z}","wait 60"); f.w(*crag.build()); f.w("wait 40","cmd gamemode survival @p"); field(f)
def storm(f,on=True): f.w("cmd weather "+("thunder 100000" if on else "clear"),"cmd time set "+("7200" if on else str(f.time)),"wait 70")
def dragon(f,back=0,state=0,at=4.5,scale=2.0):
    x,y,z=cave.C; f.at=(x+.5,y-7,z-19.5); f.yaw=0
    f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]","wait 2",f"cmd execute in minecraft:overworld run tp @p {x+.5} {y-7} {z+at} 0 0","face 0 0","wait 4","cmd fc teacher spawn lightning_dragon","wait 2",f"cmd execute at @p run attribute @e[type=arcaneguilds:dragon_teacher,limit=1,sort=nearest] minecraft:generic.scale base set {scale}","cmd execute at @p run tag @e[type=arcaneguilds:dragon_teacher,limit=1,sort=nearest] add film","cmd execute as @e[type=arcaneguilds:dragon_teacher] at @s run tp @s ~ ~ ~ 180 0","cmd execute at @p run data merge entity @e[type=arcaneguilds:dragon_teacher,limit=1,sort=nearest] {NoAI:1b,Rotation:[180f,0f]}",*FEED)
    f.place(back); f.w("aim me","free","face 0 -12","wait 12",f"teacher {state}","wait 4",f"teacher {state}")
def peak(f): x,y,z=crag.C; f.at=(x+.5,y+1,z+.5); f.yaw=0
def patch(f):
    X,Y,Z=-676,69,-126; f.w("cmd weather clear")
    for b in "coarse_dirt dirt_path rooted_dirt dirt".split(): f.w(f"cmd execute in minecraft:overworld run fill {X-12} {Y-1} {Z-12} {X+12} {Y-1} {Z+12} air replace minecraft:{b}")
    for i in range(80): f.w(f"cmd execute in minecraft:overworld run setblock {X+random.randint(-11,11)} {Y-2} {Z+random.randint(-11,11)} "+random.choice(("coarse_dirt","dirt_path","coarse_dirt","rooted_dirt"))+" replace")
    x,y,z=cave.C
    for dz in range(-30,31):
        if random.random()<.72: f.w(f"cmd execute in minecraft:overworld run fill {x-20} {y-8} {z+dz} {x+20} {y-8} {z+dz} minecraft:raw_gold_block replace minecraft:ochre_froglight")
    x,y,z=crag.C; f.w(f"cmd execute in minecraft:overworld run fill {x-7} {y} {z-7} {x+7} {y} {z+7} minecraft:stone replace minecraft:cobblestone")
def saved(f): f.w("cmd save-all flush","wait 40")
def dodge(): return "keys d sprint\nwait 18\nkeys a sprint jump\nwait 22\nkeys d sprint\nwait 22\nkeys s sprint jump\nwait 18\nhand off"
def patch2(f):
    for b in "wheat tall_grass short_grass farmland poppy dandelion".split(): f.w(f"cmd execute in minecraft:overworld run fill -685 68 -156 -668 72 -142 "+("air" if b!="farmland" else "grass_block")+f" replace minecraft:{b}")
    f.w("cmd execute in minecraft:overworld run fill -685 67 -156 -668 67 -142 grass_block replace minecraft:farmland","cmd execute in minecraft:overworld run fill -686 68 -146 -667 69 -140 air replace minecraft:mossy_cobblestone_wall","cmd execute in minecraft:overworld run fill -686 68 -146 -667 69 -140 air replace minecraft:cobblestone_wall")
def view(t,a=-14,b=-8,d=8.6,h=1.6,f=74,up=3.6): return f"cam me {t} {a} {d*1.05:.2f} {h} {f} {up} {b} {d*.97:.2f} {h} {f} {up+.1}"
def down(t,a=-60,b=-52,d=4.4,h=.9,f=64,up=1.6): return f"cam me {t} {a} {d} {h} {f} {up} {b} {d*.92:.2f} {h} {f} {up}"
def turn(yaw): return f"cmd execute at @p as {B} at @s run tp @s ~ ~ ~ {yaw} 0"
def day(f):
    f.arrive(); f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]","wait 20","cmd weather clear","cmd time set 2300"); f.school("lightning")
    f.boss(10); f.rec("open",view(90),"wait 4\ncast lightning_magic_chain_bolt\nwait 26\ncast bolt_spear\nwait 60")
    f.boss(10); f.rec("open2",low(80,14,8,6,.4,70,2.9),"wait 3\ncast bolt_spear\nwait 24\ncast lightning_magic_chain_bolt\nwait 50")
    f.boss(10); f.rec("grin",front(80,166,184,4),"wait 6\ncast lightning_magic_chain_bolt\nwait 74")
    f.boss(10); f.rec("chew",tower(90,12,-12,8,-2.4,54,1.2),"\n".join([f"cmd execute at @p at {B} run particle minecraft:electric_spark ^ ^9 ^1.6 1 .8 .6 .3 14 force\nwait 6"]*4)+"\nwait 66")
    f.boss(9,ai=True); f.rec("hit1",view(110),"wait 104",1)
    f.boss(9,ai=True); f.rec("hit2",low(110,16,8,6,.6,70,2.9),"wait 104",1)
    f.boss(7); f.w("face 0 0","lie on"); f.rec("lost",down(90),"wait 84"); f.w("lie off")
    f.boss(11,ai=True,back=3); f.rec("fast",view(110,-12,0,9.6),"keys d sprint\nwait 20\nkeys a sprint jump\nwait 24\nkeys d sprint\nwait 24\nkeys a sprint\nwait 30",1)
    f.boss(7); f.w(turn(0),"wait 3"); f.rec("behind",view(100,-18,-10,7.4),"wait 6\ncast bolt_spear\nwait 22\n"+turn(180)+"\nbossai on\nwait 66")
    f.boss(7); f.w("face 0 0","lie on"); f.rec("lost2","cam me 80 208 3.6 1.7 58 .2 198 3.3 1.7 58 .2","wait 74"); f.w("lie off")
    f.boss(9); f.w("face 0 34"); f.rec("fizz",front(100,160,172,3.2,.5,52,.3),"wait 6\nswing\n"+spark(4)+"\nwait 14\nface 0 60\nwait 60")
    f.boss(9); f.rec("fizz2",view(90,-20,-12,7),"wait 6\nswing\n"+spark(4)+"\nwait 60")
    f.w("cmd time set 18000"); f.boss(13); f.rec("night",front(100,150,166,4.6,.5,60,1.2),"keys w sneak\nwait 90")
    f.boss(13); f.rec("night2",view(110,-14,-8,8),"keys w sneak\nwait 44\nhand off\nbossai on\nwait 56")
    f.boss(7); f.w("face 0 0","lie on"); f.rec("lost3",down(80,-70,-60,4.2,.7,66,1.8),"wait 74"); f.w("lie off")
    f.w("leave","cmd time set 12700"); f.alone(); f.w("face 0 0","lie on"); f.rec("sky","cam me 100 185 3.2 3.4 56 -.2 170 4.4 4.6 56 -.2","wait 94"); f.w("lie off")
ZAP=f"cmd execute at @p at {B} run summon minecraft:lightning_bolt ^ ^ ^"
def mown(f):
    for b in "wheat tall_grass short_grass fern large_fern sweet_berry_bush potatoes carrots beetroots sunflower peony rose_bush lilac oak_leaves azalea oak_sapling".split(): f.w(f"cmd execute in minecraft:overworld run fill -688 68 -158 -664 73 -136 air replace minecraft:{b}")
def day2(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]","cmd weather clear","cmd time set 2300","wait 20"); mown(f); f.school("lightning")
    f.boss(10); f.rec("open",view(100,-22,-10,5.6,.7,78,3.7),"wait 3\ncast storm_cell\nwait 13\n"+ZAP+"\nwait 20\ncast thunder_palace\nwait 12\n"+ZAP+"\nwait 40")
    f.boss(8); f.rec("open2",view(90,20,12,6,.6,78,3.8),"wait 3\ncast thunder_palace\nwait 10\n"+ZAP+"\nwait 60")
    f.boss(9); f.rec("open3","cam me 90 -74 12 2 66 3.4 -66 11.4 2 66 3.4","wait 3\ncast storm_cell\nwait 13\n"+ZAP+"\nwait 60")
    f.boss(9,ai=True); f.rec("hit1",view(110,-14,-8,7.4),"wait 104",1)
    f.boss(7); f.w("face 0 0","lie on"); f.rec("lost","cam me 90 -34 5 3.1 78 1.5 -26 4.7 3.0 78 1.5","wait 84"); f.w("lie off")
    f.w("cmd time set 18000"); f.boss(7); f.w("face 0 0","lie on"); f.rec("lost3","cam me 80 30 5 3.1 78 1.5 22 4.7 3.0 78 1.5","wait 74"); f.w("lie off","leave")
def rain2(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]"); storm(f); mown(f); f.school("lightning_dragon_slayer")
    near=lambda t,a,b:view(t,a,b,5.4,.6,80,3.7)
    f.boss(9,ai=True,side=3); f.rec("rf1",near(100,-16,-10),"keys a sprint\nwait 14\nkeys a sprint jump\nwait 20\nkeys a sprint\nwait 10\nkeys w sprint jump\nwait 16\nhand off\nwait 34",1)
    f.boss(6.6); f.rec("rf2","cam me 80 -80 9 1.2 72 3.2 -70 8.4 1.2 72 3.2","wait 3\ncast lightning_dragons_thunder_claw\nwait 9\nhurt .2\nwait 60")
    f.boss(9); f.rec("rf3",near(90,-20,-10),"wait 3\ncast lightning_dragons_roar\nwait 11\nhurt .2\n"+ZAP+"\nwait 66")
    f.boss(7); f.rec("rf5",near(90,24,12),"wait 3\ncast roaring_thunder\nwait 11\nhurt .2\n"+ZAP+"\nwait 66")
    f.boss(6.6); f.rec("rf6","cam me 80 78 9 1 72 3.2 68 8.4 1 72 3.2","wait 3\nkeys w sprint jump\nwait 3\nhand off\ncast pool_b_lightning_dragons_tempest_ascent\nwait 11\nhurt .2\nwait 60")
    f.boss(8); f.rec("rf7",front(80,162,174,4.2,.3,62,1.2),"wait 3\ncast lightning_dragons_roar\nwait 74")
def extra(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); f.w("cmd weather clear","cmd time set 2300","wait 40"); f.school("lightning")
    f.boss(11); f.rec("chew",tower(110,19,16,6,-1,56,3),"\n".join([f"cmd execute at @p at {B} run particle minecraft:electric_spark ^ ^10 ^1.6 1 .8 .6 .3 14 force\nwait 6"]*3)+"\nwait 86")
    f.boss(11); f.rec("chew2",tower(110,14,-22,-12,3,50,6),"wait 104")
def climax(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); storm(f); f.school("lightning_dragon_slayer")
    for n,c in (("rbolt5",view(110,-18,-10,5.4,.6,80,3.7)),):
        f.boss(8); f.w("cmd effect give @p hunger 5 255 true","wait 40","face 0 -40"); f.rec(n,c,"wait 12\n"+BOLT+"\nwait 6\n"+pops(14)+"\nwait 24")
    f.boss(8,ai=True); f.rec("rcharge",view(90,-14,-8,5.4,.6,80,3.7),"wait 84",1)
def far(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); storm(f); f.school("lightning_dragon_slayer")
    for n,c in (("rfar","cam me 110 62 30 13 50 4 66 28 12 50 4"),("rfar2","cam me 110 80 58 30 44 4 84 55 29 44 4")):
        f.boss(6.6); f.w("power dragon_force","wait 45"); f.rec(n,c,f"wait 4\ncast lightning_dragons_breakdown_fist\nwait 10\ncmd execute at @p at {B} run summon minecraft:lightning_bolt ~ ~ ~\nwait 1\nslay\nwait 88")
def again(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); storm(f); f.school("lightning_dragon_slayer")
    f.alone(); f.w("power dragon_force","wait 45"); f.rec("rwin",front(90,162,178,4.4,.2,58,.9),"wait 84")
    f.w("cmd weather clear","cmd time set 1500","wait 60","clear")
    f.alone(); f.w("face 0 -48"); f.rec("mlook",front(100,150,164,3.8,-.2,60,1),"wait 60\nface 0 20\nwait 34")
    f.alone(); f.w("face 0 -42"); f.rec("mlook2",back(100,-18,-8,5.4,-.2,74,3.6),"wait 94")
def den2(f):
    f.w("cmd clear @p","cmd weather clear","cmd time set 18000"); f.school("lightning")
    dragon(f,at=6); f.rec("wface",front(70,160,174,3.4,.6,58,.6),"keys w\n"+spark(14)+"\nwait 20")
    dragon(f,at=-7,state=1); f.rec("talk","cam boss 110 20 12 1.5 54 6.6 12 11 1.5 54 6.8","wait 104")
    dragon(f,at=-7,state=1); f.w("face 0 -38"); f.rec("upface",front(90,158,170,2.9,-.2,54,.5),"wait 84")
    f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]")
def den3(f):
    f.w("cmd clear @p","cmd weather clear","cmd time set 18000"); f.school("lightning"); f.w("clear")
    dragon(f,at=-7,state=1); f.rec("talk","cam boss 110 24 18 3 50 8.6 14 16 3 50 9","wait 104")
    f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]")
def den(f):
    f.w("cmd weather clear","cmd time set 18000"); f.school("lightning")
    dragon(f,at=6); f.rec("walk",back(110,-14,-6,7,1.6,68,3),"keys w\n"+spark(8)+"\nwait 80")
    dragon(f,at=6); f.rec("wface",front(90,160,176,3.4,.6,58,.6),"keys w\n"+spark(18)+"\nwait 30")
    dragon(f,at=-7); f.rec("asleep",back(90,-20,-12,5.4,.8,72,3.6),spark(6)+"\nwait 66")
    dragon(f,at=-7,state=1); f.w("face 0 -40"); f.rec("awake",back(110,-16,-10,5.2,-.2,76,4.6),"wait 104")
    dragon(f,at=-7,state=1); f.rec("talk","cam boss 110 24 13 -2 56 2 14 12 -2 56 2.4","wait 104")
    dragon(f,at=-7,state=1); f.w("face 0 -38"); f.rec("upface",front(90,158,170,2.9,-.2,54,.5),"wait 84")
    dragon(f,at=-7,state=2); f.rec("duel1",view(110,-18,-8,8.6,1,76,3.4),"keys d sprint\nwait 20\n"+BOLT+"\nkeys s\nwait 6\nhand off\nlie on\nwait 70"); f.w("lie off")
    f.school("lightning_dragon_slayer"); dragon(f,at=-8,state=2); f.rec("duel2",view(100,16,8,8.2,1,76,3.4),"wait 4\ncast lightning_dragons_roar\nwait 80")
    dragon(f,at=-9,state=2); f.rec("duel3",view(100,-16,-24,7,.8,76,3.6),"wait 3\ncast raging_bolt\nwait 24\ncast roaring_thunder\nwait 60")
    dragon(f,at=-13,state=0); f.w("teacher 0"); f.rec("bow",back(110,-34,-22,6,1.2,66,1.8),"wait 104")
    f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]")
def crown(f):
    storm(f); f.school("lightning"); peak(f)
    f.place(); f.w("face 0 -20","wait 60")
    f.rec("wide","cam me 120 24 40 13 60 1 12 30 9 60 1","wait 114")
    f.w("face 0 -45"); f.rec("stand",back(90,-26,-14,6.4,.4,72,3.2),"wait 84")
    f.rec("b1","cam me 80 -40 7 1.6 66 1.4 -34 6.6 1.6 66 1.4","wait 14\n"+BOLT+"\nwait 3\nlie on\nwait 56"); f.w("lie off","wait 6")
    f.rec("b2","cam me 80 150 6 .6 66 1.6 158 5.6 .6 66 1.6","wait 12\n"+BOLT+"\nwait 3\nlie on\nwait 56"); f.w("lie off","wait 6")
    f.rec("b3","cam me 80 60 9 5 62 .6 66 8.4 5 62 .6","wait 10\n"+BOLT+"\nwait 3\nlie on\nwait 56"); f.w("lie off","wait 6")
    f.w("lie on","wait 4"); f.rec("flat",down(80,-70,-60,3.8,.9,60,.4),"wait 74"); f.w("lie off")
    f.school("lightning_dragon_slayer"); f.w("cmd effect give @p hunger 5 255 true","wait 60","face 0 -30")
    f.rec("eat",front(110,160,174,4.6,.5,60,1.2),"wait 14\n"+BOLT+"\nwait 8\n"+pops(12)+"\nwait 30")
    f.w("cmd effect give @p hunger 5 255 true","wait 30"); f.rec("eat2","cam me 100 -38 7 1.4 66 1.6 -30 6.4 1.4 66 1.6","wait 12\n"+BOLT+"\nwait 6\n"+pops(12)+"\nwait 24")
    f.w("face 0 0"); f.rec("yum",front(90,168,184,2.6,.35,50,.4),pops(4)+"\nface 18 6\nwait 16\nface -16 4\nwait 16\nface 0 0\nwait 34")
def rain(f):
    f.at=S["w14"][3]; f.yaw=0; f.arrive(); f.w("cmd kill @e[type=arcaneguilds:dragon_teacher]","wait 20"); storm(f); f.school("lightning_dragon_slayer")
    f.boss(18); f.rec("rwalk",view(100,-12,-6,7,1,66),"keys w\nwait 90")
    f.boss(18); f.rec("rface",front(90,164,178,3,.4,52,.4),"keys w\nwait 80")
    f.boss(10,ai=True); f.rec("rf1",view(120,-10,8,9.6),dodge()+"\nwait 24",1)
    f.boss(6.4); f.rec("rf2",view(80,16,8,7.4),"wait 3\ncast lightning_dragons_thunder_claw\nwait 10\nhurt .2\nwait 60")
    f.boss(9); f.rec("rf3",view(90,-16,-6),"wait 3\ncast lightning_dragons_roar\nwait 12\nhurt .2\nwait 66")
    f.boss(9,ai=True); f.rec("rf4",low(110,14,4,6,.6,70,2.9),"wait 10\n"+dodge(),1)
    f.boss(9); f.rec("rf5",view(90,22,12),"wait 3\ncast raging_bolt\nwait 14\nhurt .2\nwait 66")
    f.boss(9); f.w("face 0 34"); f.rec("rfizz",front(100,160,172,3.2,.5,52,.3),"wait 6\nswing\n"+spark(4)+"\nwait 14\nface 0 50\nwait 60")
    f.boss(17,ai=True); f.rec("rcharge",low(90,-12,-6,5.6,.4,70,2.9),"wait 84",1)
    f.boss(14); f.rec("rlow",tower(80,11,-10,-2,-4,60,1.6),"wait 74")
    for n,c in (("rbolt",view(110,-16,-10,9.4)),("rbolt2",front(110,160,172,4.4,.5,60,1.2)),("rbolt3","cam me 110 -70 11 2.4 60 2.6 -62 10 2.4 60 2.6")):
        f.boss(12); f.w("cmd effect give @p hunger 5 255 true","wait 40","face 0 -40"); f.rec(n,c,"wait 12\n"+BOLT+"\nwait 6\n"+pops(14)+"\nwait 24")
    f.boss(12); f.w("power dragon_force","wait 45"); f.rec("reyes",front(90,168,182,2.9,.35,52,.5),"wait 84")
    f.boss(6.6); f.w("power dragon_force","wait 45"); f.rec("rpunch",view(110,-22,-12,8),"wait 4\ncast lightning_dragons_breakdown_fist\nwait 11\nslay\nwait 88")
    f.boss(6.6); f.w("power dragon_force","wait 45"); f.rec("rpunch2","cam me 110 -84 10 1.6 62 3 -78 9.4 1.6 62 3","wait 4\ncast lightning_dragons_breakdown_fist\nwait 11\nslay\n"+f"cmd execute at @p at {B} run summon minecraft:lightning_bolt ~ ~ ~"+"\nwait 88")
    f.boss(6.6); f.w("power dragon_force","wait 45"); f.rec("rfar","cam me 110 -52 34 9 50 4 -48 32 9 50 4",f"wait 4\ncast lightning_dragons_breakdown_fist\nwait 10\ncmd execute at @p at {B} run summon minecraft:lightning_bolt ~ ~ ~\nwait 1\nslay\nwait 88")
    f.alone(); f.w("power dragon_force","wait 45"); f.rec("rwin",front(90,162,178,4.4,.2,58,.9),"wait 84")
def morning(f):
    f.at=S["w14"][3]; f.yaw=0; f.w("cmd weather clear","cmd time set 1500","wait 60"); f.school("lightning_dragon_slayer")
    f.alone(); f.w("face 0 -48"); f.rec("mlook",front(100,150,164,3.8,-.2,60,1),"wait 60\nface 0 20\nwait 34")
    f.alone(); f.w("face 0 -42"); f.rec("mlook2",back(100,-18,-8,5.4,-.2,74,3.6),"wait 94")
    for i,(land,name,sc) in enumerate((("any","Wandering Colossus",3),("hakobe_snowfields","Old Frostback",3.4),("clover_hills","Thunderhoof",3.6))):
        f.land,f.name=land,name; f.boss(12,scale=sc); f.w("cmd weather rain","wait 26")
        step=f"cmd execute at @p as {B} at @s run tp @s ^ ^ ^-.14"
        f.rec(f"mpeek{i}","cam boss 110 -14 15 -1.4 56 1.4 -6 15 -1.4 56 1.4","wait 34\n"+"\n".join([step+"\nwait 1"]*66)); f.w("cmd weather clear","leave","wait 20")
def tests3(f):
    f.w("cmd time set 18000"); f.school("lightning"); dragon(f,at=-7,state=1); f.still("t-d5",back(20,-16,-15,5.2,-.2,76,4.6)); dragon(f,at=-7); f.still("t-d6",back(20,-20,-19,5.4,.8,72,3.6))
def tests2(f):
    f.school("lightning"); f.w("cmd time set 2300"); f.boss(9); f.still("t-field",back(20,-14,-13,8.6,1.6,70,3.6)); f.w("face 0 0","lie on","wait 6"); f.still("t-lie","cam me 20 -60 4.6 .9 64 1.8 -59 4.6 .9 64 1.8"); f.still("t-lie2","cam me 20 200 3.4 1.6 60 .2 201 3.4 1.6 60 .2"); f.w("lie off","leave")
    f.w("cmd time set 18000"); dragon(f); f.w("wait 40"); f.still("t-d1",back(20,-10,-9,7,2,66,3)); f.still("t-d2","cam me 20 -24 5 4 80 6 -23 5 4 80 6")
    f.w("teacher 1","wait 5"); f.still("t-d3",back(20,-14,-13,6,.6,72,6)); f.w("teacher 2","wait 5"); f.still("t-d4",back(20,-14,-13,8,.6,74,6))
def tests(f):
    f.school("lightning"); f.boss(10); f.still("t-field",back(20,-14,-13,8.4,2.1,62,2.7)); f.boss(9); f.w("lie on","wait 4"); f.still("t-lie",at((-676.5,69.4,-138.5),20,-150,-149,5,1.0,62,2.6)); f.w("lie off")
    f.w("cmd time set 18000"); f.boss(9); f.still("t-night",back(20,-14,-13,8.4,2.1,62,2.7))
    storm(f); f.school("lightning_dragon_slayer"); f.boss(10); f.still("t-storm",back(20,-14,-13,8.4,2.1,62,2.7)); f.w("cmd execute at @p run summon minecraft:lightning_bolt ~ ~ ~","wait 2"); f.still("t-bolt",front(20,168,169,5,.6,60,1)); f.w("power dragon_force","wait 45"); f.still("t-force",front(20,168,169,4.4,.4,56,.6)); f.w("leave")
    peak(f); f.place(); f.w("wait 60"); f.still("t-peak",back(20,-24,-23,9,2,70,1.6)); f.still("t-peak2","cam me 20 150 26 -4 60 0 151 26 -4 60 0"); f.still("t-peak3","cam me 20 20 34 12 62 0 21 34 12 62 0")
    storm(f,False); f.w("cmd time set 18000"); f.school("lightning"); dragon(f); f.w("wait 60"); f.still("t-d1",back(20,-10,-9,7,2,64,3)); f.still("t-d2","cam me 20 -24 5 4 80 6 -23 5 4 80 6")
    f.w("teacher 1","wait 5"); f.still("t-d3",back(20,-14,-13,6,.6,70,5)); f.w("teacher 2","wait 5"); f.still("t-d4",back(20,-14,-13,8,.6,72,5))
if __name__=="__main__":
    f=Film("w14"); f.setup(); f.w("cmd gamerule sendCommandFeedback false","cmd gamerule doFireTick false")
    for p in sys.argv[2:]: f.w(f"say part {p}"); globals()[p](f)
    f.save(sys.argv[1]); print(len(f.o))
