"C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot/bin/java" -Dads.resources="C:/Users/bradl/OneDrive/Documents/black clover minecraft modded server/FairyCraft/.claude/worktrees/ad-videos/common/src/main/resources" ${UPRIGHT:+-Dupright=1} -Xmx5G -cp "D:/FairyCraft/workshop/edit4/${BIN:-bin3};D:/FairyCraft/workshop/edit3/bin" Cut4 "$@"

case "$2" in *.mp4) w=cutwork/$(basename "$1" .txt); find D:/FairyCraft/workshop/$w -name "d*.log" -size +0 -mmin -10 -printf "READ ERROR in %f: a clip did not arrive whole, render this one again (at most two renders at a time)\n";; esac
