F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; cd "D:/FairyCraft/workshop/${D:-out}"
one(){ i=$1; "$F" -hide_banner -i $i.mp4 -vf "scale=270:-2,blackdetect=d=0.25:pix_th=0.05" -af "ebur128=peak=true,silencedetect=n=-50dB:d=0.7" -f null - >r_$i.txt 2>&1
echo "$i $(grep -oE '[0-9]{4} ?x ?[0-9]{4}[^,]*|[0-9]+ kb/s|[0-9.]+ fps|bt709' r_$i.txt | head -4 | xargs) | $(grep -oE 'Duration: [0-9:.]+' r_$i.txt) |$(grep -E '^ *I: ' r_$i.txt | tail -1)|$(grep 'Peak:' r_$i.txt | tail -1)"; grep -oE "black_start.*|silence_end.*|.*rror.*" r_$i.txt | sed 's/^/    /' | head -4; }
for n in "$@"; do one $n > c_$n.txt & done; wait; for n in "$@"; do cat c_$n.txt; done
