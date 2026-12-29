import lib; from lib import *
S["w11"]=S["w11"][:4]+(180,)+S["w11"][5:]
f=Film("w11"); f.setup(); f.arrive(); f.mow(12)
f.key="w06"; f.w("cmd time set 12300"); f.alone(-2); f.rec("home",back(100,-14,-6,7,1.8,62,1.6),"keys w\nwait 84")
f.key="w08"; f.w("cmd time set 1500"); f.alone(4); f.rec("walk",front(90,166,182,4.4),"keys w\nwait 74")
f.w("quit"); f.save("r5")
