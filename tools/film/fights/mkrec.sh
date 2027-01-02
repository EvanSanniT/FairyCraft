# mkrec.sh name : one real fight, filmed from before the first spell until after the end
cat <<E
view back
place 0 0 -2
cmd time set 5000
cmd weather clear
mage arcaneguilds:fire 60 0 2
wait 15
lord 0 0 11
wait 15
mage arcaneguilds:fire 5 0 2
look 0 -4 0
wait 70
clearchat
ready 200
cmd kill @e[type=item]
rec $1
wait 8
look 3 -16 9
wait 22
keys s
wait 10
keys
log start $1
duel on
until 260
view first
until 110
view back
until 330
view first
until 120
view back
until 400
view first
until 120
view back
until 1400
wait 50
keys
wait 40
cut
duel off
respawn
wait 30
E
