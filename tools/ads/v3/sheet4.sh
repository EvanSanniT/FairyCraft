# sheet4.sh <video> <out.png> <every s> <cols> <cell w>: a contact sheet of a finished video
F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; "$F" -hide_banner -loglevel error -y -i $1 -vf "fps=1/$3,scale=$5:-2,tile=$4x${6:-8}" -frames:v 1 -update 1 $2
