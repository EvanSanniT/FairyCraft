B='@e[tag=foe,distance=..120,limit=1]'
o=[]; w=o.append
def boss(d=11,scale=3.1,yaw=0):
    for l in f"""leave
wait 6
clear
sneak off
hand off
cmd execute in minecraft:overworld run tp @p -723.5 67 636.5 {yaw} 0
face {yaw} 0
wait 4
lord any -724 67 648
wait 5
bossai off
cmd execute at @p run tag @e[name="Wandering Colossus",distance=..60] add foe
bossfront {d}
aim boss
cmd execute at @p run attribute {B} minecraft:generic.scale base set {scale}
cmd execute at @p run team join film {B}
cmd execute at @p run data merge entity {B} {{Glowing:0b}}
wait 6""".split("\n"): w(l)
def rec(n,cam,body,pre=4):
    w(cam); w(f"wait {pre}"); w("rec "+n)
    for l in body.strip().split("\n"): w(l.strip())
    w("stop"); w("hand off")
for l in """god off
cmd team add film
cmd team modify film nametagVisibility never
cmd team modify film collisionRule never
cmd gamerule keepInventory true
cmd effect give @p resistance infinite 4 true
cmd effect give @p saturation infinite 4 true
handheld 1
school fire_dragon_slayer""".split("\n"): w(l)
# --- losses
for n,c in (("a-hit1","cam duel 100 6 5 .5 84 2.4 -4 4.6 .4 84 2.6"),("a-hit2","cam me 100 -12 8.5 4.5 74 1.8 -6 7.5 4 74 1.8"),("a-hit3","cam me 100 12 3.4 .1 90 3 6 3.2 .1 90 3")):
    boss(9); w("bossai on"); rec(n,c,"wait 76",1)
boss(11)
rec("a-low","cam me 60 -14 4.4 .1 86 3.6 -6 5 .1 86 4","wait 44")
rec("a-fire","cam duel 60 -12 5.5 1 82 2 -6 5 .9 82 2.2","wait 4\ncast fire_dragons_roar\nwait 46")
rec("a-stone","cam boss 50 -8 7 0 66 .5 4 5.6 0 66 .8","wait 40")
w("school ice_make"); w("wait 4")
rec("a-ice","cam duel 60 12 5.5 1 82 2 6 5 .9 82 2.2","wait 3\ncast pool_b_ice_make_death_scythe\nwait 40")
w("school lightning_dragon_slayer"); w("wait 4")
rec("a-bolt","cam duel 60 -4 5.5 1 82 2 -10 5 .9 82 2.2","wait 3\ncast lightning_dragons_roar\nwait 40")
w("school fire_dragon_slayer")
boss(9); w("face 180 0"); w("bossai on")
rec("a-run","cam me 60 176 4.4 .7 88 2.4 184 4 .6 88 2.6","keys w sprint\nwait 50",1)
boss(8); w("face 0 60"); w("sneak on"); w("wait 3")
rec("a-beat","cam me 60 -10 4.6 .4 84 2.6 -4 4 .3 84 2.8","wait 40")
open("run3/s3.txt","w").write("\n".join(o)+"\n")
