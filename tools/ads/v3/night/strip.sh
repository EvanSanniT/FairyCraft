# strip.sh <out.png> <takes...> : one strip of eight moments per take, evenly spread
cd D:/FairyCraft/workshop; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; o=$1; shift; a=(); s=""; k=0; mkdir -p prev/t
for n in "$@"; do d=$("$F" -i film/clips/$n.mp4 2>&1 </dev/null | grep -oE "Duration: [0-9:.]+" | sed 's/.*:0*\([0-9.]*\)$/\1/'); "$F" -v error -y -skip_frame noref -i film/clips/$n.mp4 -vf "fps=8/$d,scale=480:-2,tile=8x1" -frames:v 1 -update 1 prev/t/$n.png </dev/null & a+=(-i prev/t/$n.png); s+="[$k]"; k=$((k+1)); [ $((k%4)) = 0 ] && wait; done; wait
[ $k = 1 ] && cp prev/t/$n.png $o || "$F" -v error -y "${a[@]}" -filter_complex "${s}vstack=inputs=$k" -frames:v 1 -update 1 $o; echo "$k takes"
