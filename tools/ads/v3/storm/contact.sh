# contact.sh <out.png> <cols> <width> <pictures...>: one sheet of finished stills
F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; O=$1; C=$2; W=$3; shift 3; H=$((W*9/16)); n=0; a=(); f=""; l=""; s=""
for x in "$@"; do a+=(-i "$x"); f+="[$n]scale=$W:$H[v$n];"; s+="[v$n]"; l+="$(( (n%C)*W ))_$(( (n/C)*H ))|"; n=$((n+1)); done
"$F" -hide_banner -loglevel error -y "${a[@]}" -filter_complex "$f${s}xstack=inputs=$n:fill=black:layout=${l%|}" -frames:v 1 "$O"
