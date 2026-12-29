# pipeline.sh <story...>: waits for each voice, picks the best takes, cuts and renders the narrated version
cd D:/FairyCraft/workshop; export BIN=bin7
for s in "$@"; do
  want=$(( ($(py -c "import sys;print(len([p for p in open(sys.argv[1],encoding='utf-8').read().split('\n\n') if p.strip()]))" ../voice2/night/$s.txt | tr -d '\r')) * 4 - 3 ))
  for i in $(seq 1 400); do [ $(ls ../voice2/night/w/$s-*.wav 2>/dev/null | wc -l) -ge $want ] && break; sleep 10; done; sleep 4
  (cd ../voice2; HF_HUB_OFFLINE=1 ./env/Scripts/python.exe pick.py $s 2>&1 | grep "FAILED\|OK\|LISTEN" | cut -c1-200)
  py games/cutsn.py ${s%%-*}; bash render.sh $s; bash games/tail.sh $s; tail -3 out4/$s.txt | cut -c1-240
done
