# flags.sh <out.png> <story@seconds...>: ten pictures round each flagged moment of the upright cut
cd D:/FairyCraft/workshop; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; o=$1; shift; k=0; a=""; g=""
for x in "$@"; do s=${x%@*}; t=${x#*@}; f=$(ls out4/up/$s*.mp4 | grep -v quiet | head -1); [[ $s == *q ]] && f=$(ls out4/up/${s%q}-*quiet.mp4)
 "$F" -v error -y -ss $(py -c "print(f'{$t-.08:.2f}')" | tr -d '\r') -t 0.17 -i $f -vf "scale=170:-2,tile=10x1" -frames:v 1 -update 1 prev/fl$k.png; a="$a -i prev/fl$k.png"; g="$g[$k]"; k=$((k+1)); done
if [ $k = 1 ]; then cp prev/fl0.png $o; else "$F" -v error -y $a -filter_complex "${g}vstack=$k" -frames:v 1 -update 1 $o; fi
