# scout.py: a picture of every transformation, power-up, armour, team spell and world to choose the overnight stories from
import sys; sys.argv=["x","y"]; exec(open("D:/FairyCraft/workshop/games/film15.py",encoding="utf-8").read().split("if __name__")[0])
f=Film("es"); f.key="sc"; f.setup(); arena(f); t(f,2500)
G="alegria astral_body badger banshee bat beast_soul bison boar crab croc dark_ecriture_darkness deer dolphin fish forest_vulcan fox frog gargoyle ghoul goat goblin gorgon gorilla gremlin griffin halphas hawk hellhound hyena imp jackal kobold lynx mephit otter owl pig rhino sand_beast satan_soul shade sitri snake sprite turtle vulcan weretiger wisp wolf wyvern".split()
C="cam me 60 150 5.2 .5 58 1 150 5.2 .5 58 1"
def snap(n,cam,*act): f.w(cam,"wait 2",*act,f"still sc-{n}","wait 3")
for m in G: me(f); f.w("face 0 0",f"prepare {m}_full","wait 4"); snap("f-"+m,C,f"cast {m}_full","wait 34")
f.w("clear"); 
for s,p in (("fire_dragon_slayer","dragon_force"),("fire_dragon_slayer","lightning_flame_mode"),("fire_dragon_slayer","fire_dragon_king_mode"),("lightning_dragon_slayer","dragon_force"),("sky_dragon_slayer","dragon_force"),("poison_dragon_slayer","dragon_force"),("iron_dragon_slayer","iron_shadow_mode"),("shadow_dragon_slayer","shadow_drive"),("shadow_dragon_slayer","white_shadow_mode"),("white_dragon_slayer","white_drive"),("ice_devil_slayer","demonization"),("sky_god_slayer","god_slayer_state"),("fire_god_slayer","god_slayer_state"),("lightning_god_slayer","god_slayer_state"))+tuple(("celestial_spirit","star_dress_"+z) for z in "aquarius aries cancer capricorn gemini leo libra pisces sagittarius scorpio taurus virgo".split()):
    me(f); f.w("face 0 0",f"school {s}"); snap(f"p-{s[:9]}-{p}",C,f"power {p}","wait 44"); f.w("clear")
f.w("cmd kill @e[tag=foe]","cmd gamemode spectator @p")
def world(n,dim,x,y,z,d=46,h=26,time=5000):
    f.w(f"cmd time set {time}",f"cmd execute in {dim} run tp @p {x} {y+h} {z-d} 0 25","wait 90"); snap("w-"+n,f"fly 40 {x} {y+h} {z-d} {x} {y+4} {z} 70","wait 2")
E1="arcaneguilds:edolas"; OW="minecraft:overworld"
world("edolas",E1,320,69,-576,90,40); world("edolas2",E1,320,69,-300,60,50); world("forest",E1,-636,63,-577); world("spirit","arcaneguilds:spirit_world",0,101,-4); world("king","arcaneguilds:spirit_world",0,102,-106,24,8); world("cube","arcaneguilds:tartaros",0,101,0,60,20); world("cube2","arcaneguilds:tartaros",0,101,90,120,60)
world("labyrinth",OW,136,192,-399,50,30); world("heaven",OW,511,151,477,90,20); world("gate",OW,779,67,172,50,20); world("nirvana",OW,-23,107,837,70,30); world("cup",OW,-90,64,45,40,20); world("tree",OW,-210,90,-215,90,20); world("mag",OW,-447,68,918,50,24,12200); world("training",OW,-885,67,84,50,20)
f.w(O+f"tp @p 4400 160 4000","wait 60",O+"place template arcaneguilds:story/pandemonium 4400 150 4000","wait 60"); world("pande",OW,4428,152,4040,60,24)
f.save("../games/scout"); print(len(f.o))
