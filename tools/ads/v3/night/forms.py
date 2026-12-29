# forms.py <out> <parts...>: two transformed players against each other. The rival is a second player the script moves (AdFilm: rival, r, rgo, rlie).
import sys; _b=sys.argv; sys.argv=["x","y"]; exec(open("D:/FairyCraft/workshop/games/night.py",encoding="utf-8").read().split("\nif __name__")[0]); sys.argv=_b
SKIN=dict(god=9,storm=10,shadow=11,devil=12,dark=13)
class Duel(Night):
    skin=9; d=6.5
    def rival(s,skin,school,d=None):
        s.skin=SKIN[skin]; s.d=d or s.d; x,y,z=s.spot(s.d); s.w(f"rival {s.skin} {x} {y} {z}","wait 12",f"cmd team join film Rival{s.skin}",f"cmd effect give Rival{s.skin} resistance infinite 4 true","cmd attribute @p minecraft:generic.knockback_resistance base set 1",f"cmd attribute Rival{s.skin} minecraft:generic.knockback_resistance base set 1","cmd zone pvp everywhere",f"r school {school}","stamina on","wait 6")
    def meet(s,d=None,side=0,up=0,back=0):
        """Both back to their marks: the hero at his place, the rival so far in front."""
        s.d=d or s.d; x,y,z=s.spot(s.d,side,up); s.place(back); s.w("rlie off","lie off","rlook on",f"rgo {x} {y} {z} 1","wait 3",f"face {s.yaw} 0","wait 5"); s.partner=s.d
    def go(s,fwd,side=0,up=0,ticks=6): x,y,z=s.spot(fwd,side,up); return f"rgo {x} {y} {z} {ticks}"
def on(kind,who=""):
    """The lines that put a form on: a power-up, or a full form that is cast."""
    r="r " if who else ""
    return f"{r}prepare {kind}\nwait 4\n{r}cast {kind}" if kind.endswith("_full") else f"{r}power {kind}"
def both(t,a=-42,b=-30,d=6.4,h=.6,f=62,up=.9): return f"cam both {t} {a} {d} {h} {f} {up} {b} {d*.92:.2f} {h} {f} {up}"
def rface(t,a=168,b=184,d=3.6,h=.1,f=56,up=.5): return f"cam rival {t} {a-180} {d} {h} {f} {up} {b-180} {d*.88:.2f} {h} {f} {up}"
F={ # key: place, yaw, time, hero school, hero form, rival skin, school, form, distance
 "f1":((AX+28,AY+2,AZ+19.5),0,11900,"fire_dragon_slayer","dragon_force","god","fire_god_slayer","god_slayer_state",5),
 "f2":((-723.5,67,642.5),0,12200,"animal_soul","griffin_full","storm","demon","satan_soul_full",5.5),
 "f3":((861.5,68,-257.5),90,12600,"white_dragon_slayer","white_drive","shadow","shadow_dragon_slayer","shadow_drive",5),
 "f4":((-872.5,67,-186.5),180,12300,"celestial_spirit","star_dress_leo","devil","ice_devil_slayer","demonization",5),
 "f5":((617.5,64,240.5),90,12300,"sword_magic","armor_heavens_wheel","dark","script_magic","dark_ecriture_darkness_full",5)}
def setup(f,k):
    at,yaw,time,hs,hf,skin,rs,rf,d=F[k]; f.w("rival off","free","spirits off" if k=="f4" else "spirits on"); f.start(k,at,yaw,time,hs); f.mow(12); f.w("cmd execute at @p run fill ~-9 ~ ~-9 ~9 ~5 ~9 air replace #minecraft:flowers"); f.rival(skin,rs,d); return hf,rf
def dress(f,hf,rf):
    f.w(*(["item "+hf] if hf.startswith("armor_") else on(hf).split("\n")),*on(rf,1).split("\n"),"wait 46")
HIT={"f1":("fire_dragons_roar","sky_gods_bellow"),"f2":("griffin_full_storm_talons","darkness_stream"),"f3":("white_dragons_roar","shadow_dragons_roar"),"f4":("pool_b_lion_maiden","ice_devils_rage"),"f5":("heavens_wheel_blumenblatt","dark_ecriture_death")}
def tryout(f,keys=F):
    for k in keys:
        hf,rf=setup(f,k); dress(f,hf,rf); f.meet(); f.rec("b",both(50),"wait 44"); f.rec("h",front(30,160,172,3.4,.1,58,.6),"wait 24"); f.rec("r",rface(30,160,172,3.4),"wait 24")
        a,b=HIT[k]; f.meet(); f.w(f"prepare {a}"); f.rec("x1",both(80),f"wait 4\ncast {a}\nwait 70"); f.meet(); f.w(f"r prepare {b}"); f.rec("x2",both(80,-146,-134),f"wait 4\nr cast {b}\nwait 70")
    f.w("rival off")
def satan(f):
    setup(f,"f2"); FULL="satan_soul_full"; c=rface(20,160,172,3.8)
    def t_(n,*l): f.meet(); f.w("r clear","r school demon","wait 10",*l); f.rec(n,c,"wait 14")
    t_("s1",f"r prepare {FULL}","wait 20",f"r cast {FULL}","wait 60")
    t_("s2",f"r cast {FULL}","wait 40",f"r cast {FULL}","wait 40")
    t_("s3",f"r pool {FULL}","wait 60")
    t_("s4","r pool satan_soul","wait 30")
    f.w("cmd time set 18000"); t_("s5",f"r prepare {FULL}","wait 20",f"r cast {FULL}","wait 60")
    f.w("rival off")
def fire(f):
    setup(f,"f1"); f.w("r school fire_god_slayer","wait 6"); dress(f,"dragon_force","god_slayer_state"); f.meet(8); f.rec("g1",rface(30,160,172,3.4),"wait 24")
    f.w("prepare fire_dragons_roar","r prepare fire_gods_bellow"); f.rec("g2",both(80,-50,-38,8.4,.7,64,1.1),"wait 4\ncast fire_dragons_roar\nr cast fire_gods_bellow\nwait 70")
    f.meet(8); f.w("prepare armor_heavens_wheel"); f.w("r prepare fire_gods_funeral_pyre"); f.rec("g3",both(80,-30,-20,7,.7,64,1.1),"wait 4\nr cast fire_gods_funeral_pyre\nwait 70"); f.w("rival off")
    f.start("f5",*F["f5"][:4]); f.w("prepare armor_heavens_wheel"); f.rec("t1",front(60,150,170,4,.1,60,.7),"wait 8\ncast armor_heavens_wheel\nwait 48")
def form(f,who,kind):
    """Lines that put a form on, whichever kind it is."""
    r="r " if who else ""
    if kind.startswith("armor_"): return [f"{r}prepare heavens_wheel_blumenblatt"]
    return on(kind,who).split("\n")
def fight(f,k):
    """One whole fight: change, faces, three attacks each, the clash, the last blow and the stare."""
    hf,rf=setup(f,k); d=f.d; hs,rs=F[k][3],F[k][6]; H,R=MOVES[k]
    def fresh():    # both back in plain clothes
        f.meet(); f.w("free","clear","r clear",f"school {hs}",f"r school {rs}","wait 14")
    def ready():
        f.w("r clear","wait 6"); f.w(*form(f,0,hf),*form(f,1,rf),"wait 50")
    def full(r,kind): return [f"{r}prepare {kind}"] if kind.endswith("_full") else []
    if k=="f1":    # the arena's biome drifts pink petals past the lens
        x,y,z=(math.floor(v) for v in f.at); f.w(*[O+f"fillbiome {x+a} {y-8} {z+b} {x+a+31} {y+23} {z+b+31} minecraft:plains" for a in(-32,0) for b in(-32,0)],"wait 60")
    fresh(); f.w(*full("",hf),*full("r ",rf)); one=[l for l in form(f,0,hf) if not(hf.endswith("_full") and "prepare" in l)]; two=[l for l in form(f,1,rf) if not(rf.endswith("_full") and "prepare" in l) and not l.startswith("wait")]; one=[l for l in one if not l.startswith("wait")]
    f.rec("up",both(100,-34,-22,5.8,.5,64,.9),"\n".join(["wait 10"]+one+["wait 10"]+two+["shake .8","wait 70"]))
    fresh(); f.w(*full("",hf)); f.rec("uph",front(80,152,170,3.6,0,58,.6),"\n".join(["wait 8"]+one+["wait 66"]))
    fresh(); f.w(*full("r ",rf)); f.rec("upr",rface(80,206,190,3.6,0,58,.6),"\n".join(["wait 8"]+two+["wait 66"]))
    fresh(); ready(); f.meet()
    f.rec("h",front(54,160,174,3,.1,54,.5),"wait 48"); f.rec("r",rface(54,200,186,3,.1,54,.5),"wait 48"); f.rec("low",both(64,-30,-20,5.4,.05,66,1.2),"wait 58")
    cams=[both(80,-30,-18,5.6,.6,64,1),both(80,-62,-50,5.8,.5,66,1.1),both(80,26,14,5.8,.3,66,1.3)]; rcams=[both(80,-150,-162,5.6,.6,64,1),both(80,-118,-130,5.8,.5,66,1.1),both(80,154,166,5.8,.3,66,1.3)]
    for i,m in enumerate(H):
        dash=m.startswith("*"); m=m.strip("*"); f.meet(d+(.5 if dash else 0)); f.w("aim rival",f"prepare {m}","wait 20" if k=="f4" else "wait 6"); f.rec(f"a{i+1}",cams[i],f"wait 5\ncast {m}\nwait 13\nshake 1\n{f.go(d+.7,ticks=9)}\nwait 52"); f.w("free")
    for i,m in enumerate(R):
        dash=m.startswith("*"); m=m.strip("*"); f.meet(d); f.w("aim rival",f"r prepare {m}","wait 6"); f.rec(f"b{i+1}",rcams[i],f"wait 5\nr cast {m}\n"+(f"wait 6\n{f.go(1.9,ticks=5)}\nwait 5" if dash else "wait 11")+"\nshake 1\nflinch me\nwait 52"); f.w("free")
    # the rival in the air, and the hero looking up at him
    f.meet(d+1,0,3.4); f.w("aim rival",f"r prepare {R[0].strip('*')}","wait 6"); f.rec("air",both(80,-150,-162,6.4,1.1,70,1),f"wait 6\nr cast {R[0].strip('*')}\nwait 14\nshake 1.2\nflinch me\nwait 50"); f.w("free")
    ca,cb=CLASH[k]; f.meet(d+2.4); f.w("aim rival",f"prepare {ca}",f"r prepare {cb}","wait 6")
    f.rec("clash",both(90,-46,-34,7,.4,68,1.2),f"wait 6\ncast {ca}\nr cast {cb}\nwait 13\nshake 2\nwait 60"); f.meet(d+1.4); f.w(f"prepare {ca}",f"r prepare {cb}","wait 6")
    f.rec("clash2",both(90,30,18,6.4,.1,72,1.6),f"wait 6\ncast {ca}\nr cast {cb}\nwait 13\nshake 2\nwait 60")
    f.w("free"); f.meet(d); f.rec("end",both(130,-26,-16,5.8,.4,58,1),"wait 124"); f.rec("end2",both(130,-40,-24,7.4,1.4,56,.9),"wait 124"); f.w("clear","r clear")
MOVES={ # hero's three, rival's three; * = a dash that ends right at the other one
 "f1":(("fire_dragons_roar","*crimson_lotus_fire_dragons_fist","fire_dragons_wing_attack"),("fire_gods_bellow","fire_gods_scythe","fire_gods_funeral_pyre")),
 "f2":(("griffin_full_feather_rain","*griffin_full_storm_talons","griffin_full_sun_screech"),("darkness_stream","*hell_lance","evil_explosion")),
 "f3":(("white_dragons_roar","*white_dragons_holy_lance","holy_ray"),("shadow_dragons_roar","*shadow_dragons_slash","waxwing_flash")),
 "f4":(("urano_metria","*perseus_hero_slash","pool_b_celestial_magic_gate_of_falling_starlight"),("ice_devils_rage","*ice_devils_zeroth_destruction_fist","ice_devils_zeroth_long_sword")),
 "f5":(("heavens_wheel_blumenblatt","*trinity_sword","heavens_wheel_circle_sword"),("dark_ecriture_death","dark_ecriture_doom","dark_ecriture_destruction"))}
CLASH={"f1":("fire_dragons_roar","fire_gods_bellow"),"f2":("griffin_full_feather_rain","soul_extinctor"),"f3":("white_dragons_roar","shadow_dragons_roar"),"f4":("draco_star_breath","ice_devils_rage"),"f5":("heavens_wheel_pentagram_sword","dark_ecriture_doom")}
def go1(f): fight(f,'f1')
def go2(f): fight(f,'f2')
def go3(f): fight(f,'f3')
def go4(f): fight(f,'f4')
def go5(f): fight(f,'f5')
BACK={"f1":"fire_gods_scythe","f2":"evil_explosion","f3":"shadow_dragons_roar","f4":"ice_devils_zeroth_long_sword","f5":"dark_ecriture_death"}    # what the rival answers with, up close
RGB={"f1":("1.0 0.55 0.1","0.9 0.05 0.2"),"f2":("1.0 0.85 0.3","0.55 0.15 0.8"),"f3":("1.0 0.97 0.75","0.45 0.15 0.75"),"f4":("1.0 0.8 0.2","0.5 0.85 1.0"),"f5":("0.92 0.95 1.0","0.6 0.15 0.85")}
def burst(f,k,fwd):
    """What happens where two big hits meet: a flash, a blast, and sparks in both mages' colours."""
    x,y,z=f.spot(fwd); a,b=(",".join(c.split()) for c in RGB[k]); P=f"cmd execute in minecraft:overworld run particle "
    v=lambda t: f"{P}minecraft:{t}"
    return "\n".join([v(f"end_rod {x} {y+1.2} {z} .15 .2 .15 .3 26 force"),v(f"firework {x} {y+1.1} {z} .1 .2 .1 .2 24 force")])
def big4(f): big(f,['f4'])
def bigs(f): big(f)
def big(f,keys=F):
    for k in keys:
        hf,rf=setup(f,k); d=f.d; H,R=MOVES[k]; f.w("r clear","wait 6",*form(f,0,hf),*form(f,1,rf),"wait 50"); m=(d+3)/2; a=next(x for x in H if x[0]=="*")[1:]; b=BACK[k]
        for n,c in (("big",both(100,-52,-38,6.6,.3,68,1.2)),("big2",both(100,40,26,6.2,.15,70,1.4))):
            f.meet(d+3); f.w("aim rival",f"prepare {a}",f"r prepare {b}","wait 6")
            f.rec(n,c,f"wait 4\ncast {a}\nwait 1\nr cast {b}\nwait 2\n{f.go(m+.6,ticks=6)}\nwait 6\n{burst(f,k,m)}\nshake 2.4\nwait 7\nshake 1.6\nflinch me\n{f.go(d+1.2,ticks=9)}\nwait 58"); f.w("free")
        f.w("clear","r clear")
if __name__=="__main__":
    f=Duel("n"); f.w("stop"); f.setup()
    for p in sys.argv[2:]: globals()[p](f)
    f.w("rival off"); f.save("../games/"+sys.argv[1]); print(sys.argv[1],len(f.o),"lines",sum(l.startswith("rec ") for l in f.o),"takes")
