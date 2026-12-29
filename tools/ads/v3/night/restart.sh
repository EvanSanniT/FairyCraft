# restart.sh <first script>: once film/inbox is quiet or film/restart-after is finished, restarts my film client and keeps the queue
cd D:/FairyCraft/workshop; after="$2"; [ -n "$after" ] && until grep -q "finished $after\|skipped the rest" film/log.txt; do sleep 2; done
rm -f film/queue/*.txt; cp film/inbox/*.txt film/queue/ 2>/dev/null; for f in film/done/c*.txt; do b=$(basename $f); grep -q "playing $b" film/log.txt && ! grep -q "finished $b" film/log.txt && cp $f film/queue/; done
cat film/log.txt >> film/log-all.txt; powershell -NoProfile -ExecutionPolicy Bypass -File "D:\\FairyCraft\\workshop\\kill.ps1"; sleep 4; rm -f film/log.txt film/skip
( until [ -f film/log.txt ] && grep -q "playing a.txt" film/log.txt; do sleep 1; done; cp film/queue/*.txt film/inbox/ ) & bash story12/go.sh "$1"
