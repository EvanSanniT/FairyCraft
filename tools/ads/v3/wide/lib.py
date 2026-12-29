# lib.py: the pieces every story's film script is made of
B='@e[tag=foe,distance=..160,limit=1]'
SETUP="""empty on
flashes .22
hud off
numbers off
names off
exceed off
cmd pet away
clear
aim me
free
cmd weather clear
cmd gamerule doDaylightCycle false
cmd gamerule doWeatherCycle false
cmd gamerule doMobSpawning false
cmd gamerule keepInventory true
cmd gamerule sendCommandFeedback false
cmd gamemode survival @p
cmd clear @p
god off
cmd team add film
cmd team modify film nametagVisibility never
cmd team modify film collisionRule never
cmd effect give @p resistance infinite 4 true
cmd effect give @p fire_resistance infinite 0 true
cmd effect clear @p saturation
cmd effect clear @p night_vision
handheld .7
wait 40"""
# story: land of the giant, its name, size, where the hero stands, facing, time of day
S=dict(
 w01=("any","Wandering Colossus",3.4,(-723.5,67,642.5),0,2300,0),
 w02=("hakobe_snowfields","Old Frostback",3.8,(-444.5,67,653.5),0,2300,1),
 w03=("desierto","King of the Dunes",3.6,(617.5,64,240.5),90,10600,0),
 w04=("ashen_wastes","Cinderwing",3.8,(861.5,68,-257.5),90,12950,2),
 w05=("oshibana_woods","Ironshell",6,(-781.5,66,-1407.5),270,2300,0),
 w06=("storm_sea","Deepcoil",6,(595.5,65,-203.5),0,5000,1),
 w07=("tenrou_jungle","Emerald Tyrant",3.2,(550.5,68,725.5),90,3500,0),
 w08=("crocus_fields","Queen of Petals",4.4,(286.5,65,-438.5),180,1500,1),
 w09=("lacrima_vale","Lacrima Titan",3.4,(-872.5,67,-186.5),180,4000,1),
 w10=("moonlit_glade","Moonfang",4.2,(-547.5,68,-291.5),0,17500,1),
 w11=("east_forest","Chief Grumbletusk",8,(282.5,65,-372.5),0,3000,1),
 w12=("worth_woodsea","Dusk Stalker",4.4,(343.5,68,725.5),0,17000,2))
class Film:
    def __init__(s,key,**k):
        s.o=[]; s.key=key; s.land,s.name,s.scale,s.at,s.yaw,s.time,s.coat=S[key]; s.__dict__.update(k)
    def w(s,*lines):
        for t in lines:
            for l in t.strip().split("\n"): s.o.append(l.strip())
    def setup(s): s.w(SETUP,f"cmd time set {s.time}")
    def place(s,back=0,side=0,yaw=None):
        import math
        y=s.yaw if yaw is None else yaw; r=math.radians(s.yaw); x,h,z=s.at
        s.w(f"cmd execute in minecraft:overworld run tp @p {x+math.sin(r)*back-math.cos(r)*side:.2f} {h} {z-math.cos(r)*back-math.sin(r)*side:.2f} {y} 0",f"face {y} 0")
    def boss(s,d=10,scale=None,ai=False,back=0,side=0):
        s.w("leave","wait 5","clear","sneak off","hand off"); s.place(back,side); s.w("wait 4")
        x,y,z=s.at
        s.w(f"lord {s.land} {x} {y+1} {z}","wait 5","bossai off",f'cmd execute at @p run tag @e[name="{s.name}",distance=..80] add foe',f"cmd execute at @p run attribute {B} minecraft:generic.scale base set {scale or s.scale}",f"cmd execute at @p run team join film {B}",f"cmd execute at @p run data merge entity {B} {{Glowing:0b,Invulnerable:1b{"" if s.coat is None else f",coat:{s.coat}"}}}",f"bossfront {d}","aim boss","wait 6")
        if ai: s.w("bossai on")
    def alone(s,back=0,side=0,yaw=None): s.w("leave","cmd kill @e[type=item]","wait 4","clear","sneak off","hand off","aim me","free"); s.place(back,side,yaw); s.w("wait 14")
    def rec(s,n,cam,body,pre=3):
        if "hurt " in body or "slay" in body: s.w(f"cmd execute at @p run data merge entity {B} {{Invulnerable:0b}}")
        s.w(cam,f"wait {pre}",f"rec {s.key}-{n}",body,"stop","hand off")
    def still(s,n,cam): s.w(cam,"wait 3",f"still {s.key}-{n}","wait 3")
    def save(s,name): open(f"D:/FairyCraft/workshop/story12/{name}.txt","w").write("\n".join(s.o)+"\n")

    def spot(s,fwd,side=0,up=0):
        """A place in front of where the hero stands: forward, to the right, up."""
        import math
        r=math.radians(s.yaw); x,y,z=s.at
        return round(x-math.sin(r)*fwd-math.cos(r)*side,2),y+up,round(z+math.cos(r)*fwd-math.sin(r)*side,2)
    def cell(s,*a):
        import math
        return " ".join(str(math.floor(v)) for v in s.spot(*a))
    def block(s,what,*a): s.w(f"cmd execute in minecraft:overworld run setblock {s.cell(*a)} {what}")
    def hold(s,what): s.w(f"cmd item replace entity @p weapon.mainhand with {what}")
    def school(s,n): s.w(f"school {n}","wait 5")
    def arrive(s):
        s.w(f"cmd time set {s.time}",f"cmd execute in minecraft:overworld run tp @p {s.at[0]} {s.at[1]} {s.at[2]} {s.yaw} 0","wait 60","cmd execute at @p run kill @e[type=!player,distance=..70]")
    def mage(s,n,look,fwd,side=0,yaw=None):
        """One of the mod's own story mages, standing still. film tag: kept when the streets are emptied."""
        x,y,z=s.spot(fwd,side); s.w(f'cmd execute in minecraft:overworld run summon arcaneguilds:story_mage {x} {y} {z} {{NoAI:1b,Silent:1b,PersistenceRequired:1b,look:"{look}",Tags:["film","m{n}"],Rotation:[{s.yaw if yaw is None else yaw}f,0f]}}')
    def nobody(s): s.w("cmd kill @e[type=arcaneguilds:story_mage]","wait 24")
    def mow(s,r=14):
        for g in "short_grass tall_grass fern large_fern".split(): s.w(f"cmd execute in minecraft:overworld positioned {s.at[0]} {s.at[1]} {s.at[2]} run fill ~-{r} ~-2 ~-{r} ~{r} ~3 ~{r} air replace minecraft:{g}")
def back(t,a=-14,b=-7,d=8.4,h=2.1,f=62,up=2.5):
    d=max(7.6,d*1.12) if d<9 else d; h=max(h,1.5); up=min(up,2.7)
    return f"cam me {t} {a} {d:.2f} {h} {f} {up} {b} {d*.93:.2f} {h*.95:.2f} {f} {up+.12:.2f}"
def low(t,a=-15,b=-6,d=5.8,h=.25,f=68,up=2.9):
    d=max(5.8,d); up=min(up,2.9)
    return f"cam me {t} {a} {d} {h} {f} {up} {b} {d*1.1:.2f} {h} {f} {up+.3:.2f}"
def ahead(t,d=7,h=1.4,f=62,up=2):
    """In front of the hero, looking back at them: for running away from something."""
    return f"cam me {t} 175 {d} {h} {f} {up} 185 {d*.93:.2f} {h} {f} {up}"
def front(t,a=168,b=186,d=4.2,h=.5,f=55,up=.5): return f"cam me {t} {a} {d} {h} {f} {up} {b} {d*.88:.2f} {h} {f} {up}"
def face(t,a=172,b=184,d=2.5,h=.35,f=50,up=.4): return front(t,a,b,d,h,f,up)
def tower(t,dist=10,a=-10,b=8,h=-3.2,f=60,up=1): return f"cam boss {t} {a} {dist} {h} {f} {up} {b} {dist*.84:.2f} {h} {f} {up+.5}"
def at(p,t,a=-16,b=8,d=3.2,h=.7,f=54,up=0): return f"cam {p[0]},{p[1]},{p[2]} {t} {a} {d} {h} {f} {up} {b} {d*.85:.2f} {h} {f} {up}"
