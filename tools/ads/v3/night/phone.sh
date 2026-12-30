# phone.sh: copies of the upright voice videos under 30 MB, only for watching on a phone. The full-quality videos are not touched.
# QUIET=1: the versions without narration instead, into phone/quiet.
if [ -n "$QUIET" ]; then v="no narration"; to=phone/quiet; else v="voice 1"; to=phone; fi
only=" $* "   # numbers to make, or none for all
cd D:/FairyCraft/workshop; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; i=0
for t in "Empty Seats" "Wrong Animal" "Pick a Number" "Forty Ties" "The Other You" "The Cat" "It Noticed" "Free Bread" "No Sword" "The Eighth Door" "Three Friends" "Twelve Keys" "Level One" "Falling Star" "Ten Seconds" "Dragon vs God" "Demon vs Griffin" "Light vs Shadow" "Star vs Devil" "Swords vs Darkness" "The Storm Eater"; do
  i=$((i+1)); [ $# = 0 ] || [[ "$only" == *" $i "* ]] || continue; s="../ad-videos/$t/$t - $v - TikTok.mp4"; o="$to/$(printf %02d $i) $t.mp4"
  d=$("$F" -hide_banner -i "$s" 2>&1 | awk -F'[:,]' '/Duration/{print $3*60+$4}'); b=$(awk "BEGIN{printf \"%d\", 26*8000/$d-200}")
  "$F" -v error -y -i "$s" $(awk "BEGIN{if($d>60)print \"-vf scale=720:1280:flags=lanczos\"}") -c:v h264_nvenc -preset p7 -tune hq -profile:v high -rc vbr -multipass fullres -b:v ${b}k -maxrate $((b*2))k -bufsize $((b*2))k -spatial-aq 1 -temporal-aq 1 -pix_fmt yuv420p -c:a aac -b:a 160k -movflags +faststart "$o" </dev/null
  echo "$o $(( $(stat -c %s "$o") / 1000000 )) MB $d s, copy $("$F" -hide_banner -i "$o" 2>&1 | awk -F'[:,]' '/Duration/{print $3*60+$4}') s"
done
