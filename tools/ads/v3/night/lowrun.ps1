# lowrun.ps1 "<bash command>": runs it below normal priority, so filming keeps every frame
(Get-Process -Id $PID).PriorityClass='BelowNormal'
& 'C:\Program Files\Git\bin\bash.exe' -c ("cd D:/FairyCraft/workshop; export BIN=bin6; " + $args[0])
