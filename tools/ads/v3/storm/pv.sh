# pv.sh: a strip of every finished w14 take, then a sheet of the ones named
F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; cd D:/FairyCraft/workshop; mkdir -p prev/t; l=$(ls -t film/clips/w14*.mp4 2>/dev/null | head -1)
for c in $(ls -tr film/clips/w14*.mp4); do n=$(basename $c .mp4); [ "$c" = "$l" ] && [ -z "$ALL" ] && continue; [ prev/t/$n.png -nt $c ] || "$F" -v error -y -i $c -vf "fps=1.25,scale=320:-1,tile=6x1" -frames:v 1 prev/t/$n.png </dev/null; done
[ -n "$1" ] && { O=$1; shift; a=(); s=""; k=0; for n in "$@"; do a+=(-i prev/t/w14-$n.png); s+="[$k]"; k=$((k+1)); done; "$F" -v error -y "${a[@]}" -filter_complex "${s}vstack=inputs=$k" -frames:v 1 $O; }
ls -tr prev/t | tr '\n' ' '
