#!/bin/bash
# run.sh name timeout : film the script on stdin and wait until it is finished
F=/home/user/FairyCraft/neoforge/run-film/film; cat > /tmp/$1.film; rm -f $F/$1.film.done; cp /tmp/$1.film $F/$1.tmp; mv $F/$1.tmp $F/$1.film
for i in $(seq 1 ${2:-100}); do [ -f $F/$1.film.done ] && break; sleep 1; done; [ -f $F/$1.film.done ] && echo done || echo TIMEOUT
grep -E '\[film\].*(fail|unknown|at \()|Exception' /tmp/film.log | tail -${3:-5} | cut -c1-250
