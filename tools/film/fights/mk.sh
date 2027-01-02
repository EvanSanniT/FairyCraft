# mk.sh tag school level spells [power]
cat <<E
place 0 0 0
mage arcaneguilds:fire 60 0 2
wait 15
lord 0 0 12
wait 15
mage arcaneguilds:$2 $3 0 $4
wait 10
${5:+power $5}
log start $1
duel on
until ${6:-1500}
wait 10
duel off
respawn
wait 30
cmd time set 6000
E
