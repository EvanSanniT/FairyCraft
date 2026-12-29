# render.sh <names...>: renders each story, cuts the upright version and runs every check; results in out4/<name>.txt
cd D:/FairyCraft/workshop; J="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot/bin/java"
for n in "$@"; do { bash cut4.sh stories3/$n.txt out4/$n.mp4 | sort -u; bash upright.sh $n
 bash sheet4.sh out4/up/$n.mp4 prev/u-$n.png 1.6 13 196 3; D=out4/up bash check4.sh $n; "$J" -cp edit3/bin Flicker out4/up/$n.mp4; "$J" Lag.java out4/up/$n.mp4 out4/$n.mp4; } > out4/$n.txt 2>&1; echo "$n done"; done
