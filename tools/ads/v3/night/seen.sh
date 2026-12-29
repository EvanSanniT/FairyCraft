# seen.sh <story> <out.png> [skip]: strip of all finished takes of a story, from take number [skip] on
cd D:/FairyCraft/workshop; t=$(grep -oE "cut $1-[a-z0-9]+," film/log.txt | sed 's/cut //;s/,//' | awk '!s[$0]++' | tail -n +$((${3:-0}+1))); echo $t; [ $(echo $t | wc -w) -gt 1 ] && bash games/low.sh "bash games/strip.sh $2 $(echo $t)"
