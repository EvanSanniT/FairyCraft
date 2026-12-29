# redo.sh <time> : renders again every story whose wide video is older than <time> (its export failed), up to three rounds
cd D:/FairyCraft/workshop; touch -d "$1" out4/.since
for r in 1 2 3; do l=(); for f in stories3/w[01]*.txt; do n=$(basename $f .txt); { [ out4/$n.mp4 -nt out4/.since ] && ! grep -q Exception out4/$n.txt; } || l+=($n); done
 [ ${#l[@]} = 0 ] && break; echo "round $r: ${l[*]}"; for n in "${l[@]}"; do rm -f out4/$n.mp4; done; bash render.sh "${l[@]}"; done; echo "all fresh"
