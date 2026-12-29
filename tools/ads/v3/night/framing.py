"""framing.py <files...>: warns when a shot behind or beside the hero would push them out of the upright cut."""
import sys,re,math
for p in sys.argv[1:]:
    cam=""; 
    for l in open(p,encoding="utf-8"):
        l=l.strip()
        if l.startswith("cam "): cam=l
        elif l.startswith("rec "):
            c=cam.split()
            if len(c)<13 or c[1]=="fly": continue
            for k in (3,8):
                a,d,h,fov,lift=[float(v) for v in c[k:k+5]]
                down=math.degrees(math.atan2(lift+(0 if c[1]=="me" else 0),d)); room=fov/2-down      # degrees left under the hero's middle
                feet=math.degrees(math.atan2(1.1,d))
                if room<feet*.55: print(f"{p[-8:-4]} {l[4:]:12s} hero low: camera {d:.1f} away aims {lift:.1f} above, fov {fov:.0f}: {room:.0f} deg left, needs {feet:.0f}"); break
