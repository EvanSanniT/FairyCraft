#!/bin/bash
# up.sh : start the game and wait until the world is open
cat > /home/user/FairyCraft/neoforge/run-film/film/00.film <<'X'
wait 40
close
skin hero.png
school arcaneguilds:fire
cmd gamemode creative @s
cmd effect give @s minecraft:resistance infinite 4 true
cmd effect give @s minecraft:regeneration infinite 4 true
cmd gamerule doMobSpawning false
cmd gamerule sendCommandFeedback false
wait 30
close
log ready
X
setsid nohup /tmp/start.sh > /tmp/film.log 2>&1 &
for i in $(seq 1 110); do sleep 2; grep -qE 'BUILD|\[film\] log ready|\.java:.*error:' /tmp/film.log && break
 if grep -q 'Quests: 43\|quests: 43 chapters' /tmp/film.log && [ $((i%8)) = 0 ] && ! grep -q 'joined the game' /tmp/film.log; then export DISPLAY=:99 XAUTHORITY=$(ls -t /tmp/xvfb-run*/Xauthority|head -1); python3 /tmp/click.py $((${FC_FILM_W:-1080}/2+80)) 155; fi; done
grep -E 'BUILD|error:|\[film\]|FATAL' /tmp/film.log | tail -5 | cut -c1-200
