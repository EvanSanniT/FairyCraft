# up.sh <story...>: makes only the upright cut again, with every check of render.sh
cd D:/FairyCraft/workshop; J="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot/bin/java"
for n in "$@"; do { bash upright.sh $n; bash sheet4.sh out4/up/$n.mp4 prev/u-$n.png 1.6 13 196 3; D=out4/up bash check4.sh $n; "$J" -cp edit3/bin Flicker out4/up/$n.mp4; "$J" Lag.java out4/up/$n.mp4; } > out4/$n.txt 2>&1; bash games/tail.sh $n; tail -3 out4/$n.txt | cut -c1-260; done
