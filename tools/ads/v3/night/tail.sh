# tail.sh <names...>: loudness of each of the last six seconds; music has to carry the end card
cd D:/FairyCraft/workshop; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"
for n in "$@"; do echo -n "$n end:"; for b in 6 5 4 3 2 1; do echo -n " $("$F" -hide_banner -sseof -$b -t 1 -i out4/up/$n.mp4 -af volumedetect -vn -f null - 2>&1 </dev/null | grep mean_volume | sed 's/.*mean_volume: //;s/ dB//')"; done; echo; done
