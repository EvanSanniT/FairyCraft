# watch.sh: says when a story is finished, a take drops frames, a command fails, or the game goes quiet
cd D:/FairyCraft/workshop; seen=$(wc -l < film/log.txt 2>/dev/null || echo 0); quiet=""
while true; do
  n=$(wc -l < film/log.txt 2>/dev/null || echo 0); [ "$n" -lt "$seen" ] && seen=0
  if [ "$n" -gt "$seen" ]; then sed -n "$((seen+1)),${n}p" film/log.txt | grep -E "^[0-9]+ +finished |FAILED|, [1-9][0-9]* dropped|not loaded" | awk '{ $1=""; print substr($0,2,150) }'; seen=$n; fi
  m=$(stat -c %Y film/log.txt 2>/dev/null || echo 0); d=$(( $(date +%s) - m )); [ "$m" != 0 ] && [ $d -gt 180 ] && [ "$quiet" != "$m" ] && { echo "QUIET for $d s, last: $(tail -1 film/log.txt | cut -c15-100)"; quiet=$m; }
  sleep 5
done
