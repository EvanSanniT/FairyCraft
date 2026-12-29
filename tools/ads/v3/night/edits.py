G="FFC43A"; R="FF5A4A"; BL="7FD0FF"; W_="FFFFFF"
P=.34; q=.1    # the pause before a new paragraph, and inside one
ed("n01","Wrong Animal","51 122 45 mischief",None,[
("The dream",.05,"griffin eagle, cool.",["want2 .3 1 - calm","dream .4 1 - calm @7","dream2 .4 1 - calm @13"]),
("The dream",q,"wrong",["goat .1 1 - calm|sound:.2:pop:.7"]),
("Wrong, wrong, wrong",P,"goat.",["goat 1.7 1 - calm|panel:0:FFC43A:GOAT;sound:0:ding:.6"]),
("Wrong, wrong, wrong",q,"crab,",["crab .2 1 - calm|panel:0:FFC43A:CRAB;sound:0:ding:.6"]),
("Wrong, wrong, wrong",q,"frog,",["frog .1 1 - calm|panel:0:FFC43A:FROG;sound:0:ding:.6"]),
("Wrong, wrong, wrong",q,"enormous, pig.",["pigvs2 .3 1 - tense|sound:0:boom:.7","pigface .2 1 - tense @11|panel:0:FFC43A:PIG;sound:.05:ding:.6"]),
("The pig fight",P,"pig.",["pigvs3 .3 1 - battle"]),
("The pig fight",q,"well.",["pigstomp3 .55 1 - battle|sound:.55:boom:1;hurt:.55"]),
("The right one",P,"kept old right",["pigflat2 .3 1 - sad","chest2 .3 1 - calm @4","chest 1.2 1 - calm @11"]),
("The right one",.1,None,["grif .55 1 - tense|hush:0:.35;sound:.6:boom:1;panel:.9:FFC43A:GRIFFIN"],2.0),
("Look up",.15,"up.",["fly3 .3 1 - battle","flyhit4 .35 1 - battle @6|sound:.35:hit:1"]),
("Look up",q,"pig nice",["pigend2 .3 1 - end","END pigend2 3.2 @9"])])
ed("n02","Pick a Number","52 128 38 dungeon",None,[
("The castle",.05,"hundred many",["hall2 .3 1 - calm|sound:.1:boom:.6","ask .3 1 - calm @9","ask2 .3 1 - calm @17"]),
("The castle",P,"three.",["ask 2.2 1 - calm|panel:.7:FFC43A:3"]),
("The castle",q,"all",["all 1.3 1 - tense|panel:1.1:FF5A4A:100;sound:1.1:boom:.9"]),
("A hundred",P,"fifty tired.",["many .4 1 - tense","f1 .35 1 - battle @4|count:0:100:50:LEFT","f5 .35 1 - battle @8"]),
("A hundred",q,"forty nothing",["f3 .35 1 - battle|count:0:50:10:LEFT","f4 .35 1 - battle @4","tired .3 1 - sad @7|hearts:0:4:1:.4"]),
("A hundred",q,"one, worst",["last5 .3 1 - tense|panel:.3:FF5A4A:1 LEFT;sound:.2:boom:1","last6 .3 1 - tense @7"]),
("What he saved",P,"smiled, saving",["last5 2 1 - tense","king3 .1 .5 - tense @7"]),
("What he saved",.05,None,["king3 1.1 1 - tense|hush:0:.3;sound:.3:boom:1","fin8 .35 .8 - battle +1.3|sound:.6:boom:1;stamp:1.5:FFC43A:100 / 100"],3.4),
("Your turn",P,"more worth.",["done .3 1 - end"]),
("Your turn",.18,"number?",["END done 2.6"])])
ed("n06","It Noticed","56 112 38 dragon",None,[
("Too small",.05,"worst stepped",["see2 .3 1 - tense|sound:.1:boom:.6"]),
("Too small",q,"notice.",["stepd .2 1 - tense|sound:.75:boom:1;hurt:.8"]),
("Three days",P,"Monday.",["step1b .3 1 - sad|panel:0:FFC43A:MONDAY"]),
("Three days",q,"Tuesday.",["stepe .55 1 - battle|panel:0:FFC43A:TUESDAY;sound:.45:boom:1;hurt:.5"]),
("Three days",q,"everything scratched",["hit3 .3 1 - battle|panel:0:FFC43A:WEDNESDAY;sound:.5:hit:1","scratch2 .4 1 - sad @9"]),
("Something old",P,"angry",["step3b .3 1 - sad"]),
("Something old",q,"there.",["night .3 1 - sad"]),
("Something old",P,"giants",["learn .3 1 - tense"]),
("Something old",q,"Thursday",["grow .3 1 - tense|panel:0:FFC43A:THURSDAY;sound:.2:riser:.7"]),
("This time, it noticed",.1,None,["grown3 .3 1 - tense|hush:0:.4;sound:.3:boom:1","notice3 .1 1 - tense +1.4"],2.6),
("This time, it noticed",.05,"noticed.",["notice3 1.3 1 - tense"]),
("Your turn",.95,"giant corner",["punch8 .2 1 - battle|sound:.55:boom:1"]),
("Your turn",.15,"introduce",["END punch7 1.9"])])
ed("n08","No Sword","58 124 45 blades",None,[
("The duel",.05,"without lost.",["meet .3 1 - calm","empty .3 1 - calm @8"]),
("The duel",P,"nice everything",["sword .3 1 - calm|sound:.2:ding:.6","meet 2.5 1 - calm @13"]),
("The duel",q,"wait, his.",["wait2 .3 1 - calm"]),
("He brought a few",P,"no, few.",["few .3 1 - tense"]),
("He brought a few",.1,None,["s1 .35 1 - battle|sound:.55:boom:1"],1.9),
("He brought a few",.15,"collecting",["s2 .4 1 - battle|sound:.4:hit:.8"]),
("Four seconds",P,"four",["s4 .4 1 - battle|sound:.4:hit:.9","lose .35 1 - battle @4|sound:.4:boom:1"]),
("Four seconds",q,"back already",["give .4 1 - calm","bye .3 1 - calm @6"]),
("Your turn",P,"anyone",["s5 .45 1 - battle|sound:.4:hit:.8"]),
("Your turn",.15,"first.",["END empty 2.0"])])
ed("n03","Forty Ties","53 124 41 frost",None,[
("Forty ties",.05,"forty nobody",["stand .3 1 - tense|panel:.3:FFC43A:0 WINS EACH","tie1 .35 1 - battle @5|sound:.4:hit:.9","both .3 1 - sad @9"]),
("Forty ties",P,"white shadow never",["whiteface .3 1 - calm","shadowface .3 1 - tense @11","tie2 .35 1 - battle @18|sound:.4:hit:.9","tie3 .35 1 - battle @23|sound:.4:hit:.9"]),
("Number 41",P,"bigger turn.",["land .5 1 - tense|sound:1.1:boom:1"]),
("Number 41",q,"white",["flat1 .35 1 - battle|sound:.55:boom:1;hurt:.55"]),
("Number 41",q,"shadow",["flat2 .35 1 - battle|sound:.55:boom:1"]),
("Number 41",q,"accident, same",["land 2.6 1 - tense","both1 .1 .75 - tense @6|sound:0:riser:.7"]),
("Light and shadow",.05,None,["both2 .45 .8 - battle|hush:0:.25;sound:.3:boom:1","both3 .5 1 - battle +1.4|sound:.35:boom:.9"],2.7),
("Light and shadow",.1,"never other.",["both1 1.9 .7 - calm"]),
("Not friends",P,"not",["notfriends .3 1 - calm"]),
("Not friends",.2,"stand, bring",["END notfriends 2"])])
ed("n04","The Other You","54 120 40 stars",None,[
("Another world",.05,"jump different islands",["ring .3 1 - tense|sound:.1:riser:.6","ring2 .5 1 - tense @5","world .3 1 - calm @10|sound:0:whoosh:.8","world2 .3 1 - calm @16"]),
("Another you",P,"another",["met .3 1 - tense"]),
("Another you",P,"found",["metme .3 1 - calm"]),
("Another you",q,"same faster, stronger, never",["metyou .3 1 - tense","world4 .5 .8 - calm @13"]),
("Down again",P,"down, again",["down0 .3 1 - battle|sound:.6:hit:1;hurt:.6;panel:0:FF5A4A:1","down1 .35 1 - battle @4|sound:.5:hit:1;hurt:.5;panel:0:FF5A4A:2","down2 .4 1 - battle @9|sound:.4:hit:1;hurt:.45;panel:0:FF5A4A:3"]),
("Just once",q,"once,",["hit .35 1 - battle|sound:.5:boom:1","lost .3 1 - sad +1.15"]),
("Just once",P,"never up",["hand .3 1 - calm"]),
("Yours",.4,"Yours FairyCraft.",["friends .3 1 - end","END friends 1.6 @4"])])
ed("n05","The Cat","55 118 44 chase",None,[
("The cat",.05,"flying cat.",["float .3 1 - calm|panel:.8:FFC43A:A FLYING CAT;sound:.8:win:.5"]),
("The cat",q,"months, sleep.",["float2 .3 1 - calm","meet .8 1 - calm @6|sound:.8:sad:.5"]),
("Not helping",P,"wolves.",["wolves .3 1 - battle|sound:.5:hit:.8;panel:0:FFC43A:ASLEEP"]),
("Not helping",q,"giant.",["giant .3 1 - battle|sound:.5:boom:.9;panel:0:FFC43A:STILL ASLEEP"]),
("Not helping",q,"once, washed sleep.",["wash .4 1 - calm","nap .3 1 - calm @7"]),
("The fall",P,"completely useless.",["told .3 1 - calm"]),
("The fall",.2,"fell.",["fall .3 1 - tense|sound:0:whoosh:.9","fall2 .3 1 - tense @3"]),
("The fall",.05,None,["catch .3 1 - battle|hush:0:.5;sound:.9:boom:1"],1.9),
("Paying attention",.1,"whole",["catch2 1.2 1 - battle"]),
("Useless",P,"useless.",["fly2 .4 1 - end"]),
("Useless",q,"higher",["END fly .2"])])
ed("n07","Free Bread","57 116 42 dawn",None,[
("Free bread",.05,"bread, back.",["bread .5 1 - calm|panel:.6:FFC43A:MORNING 1","bread2 .5 1 - calm @12|panel:.2:FFC43A:MORNING 214"]),
("Free bread",q,"never money.",["shrug .5 1 - calm"]),
("The night",P,"dark whole",["come .3 1 - tense|sound:.1:boom:.8","come2 .4 1 - tense @7"]),
("The night",P,"locked one square.",["flee .3 1 - tense","stand .3 1 - tense @11","stand2 .3 1 - tense @18"]),
("The night",.1,None,["h1 .35 1 - battle|sound:.55:boom:1","h2 .35 1 - battle +1.1|sound:.55:boom:.9","h4 .35 1 - battle +2.1|sound:.6:boom:1"],3.3),
("The night",.1,"sunrise.",["dawn .4 1 - sad"]),
("Morning",P,"whole nobody pay.",["thanks .3 1 - end|sound:.2:win:.5","thanks2 .3 1 - end @8"]),
("Your turn",P,"help, go.",["h3 .35 1 - battle|sound:.55:boom:.8"]),
("Your turn",.12,"hungry",["END dawn2 .4"])])
ed("n09","The Eighth Door","59 120 39 dungeon",None,[
("Three doors",.05,"three eat",["doors .3 1 - tense|sound:.1:boom:.7","choose .4 1 - tense @7"]),
("Pick a door",P,"home, another",["r1 .35 1 - battle|sound:.5:hit:.9;panel:0:FFC43A:DOOR 1","r2 .35 1 - battle @6|sound:.5:hit:.9;panel:0:FFC43A:DOOR 2","enter .4 1 - tense @11|sound:.1:whoosh:.7"]),
("Pick a door",q,"third",["r3 .35 1 - battle|sound:.5:boom:.9;panel:0:FFC43A:DOOR 3"]),
("Pick a door",q,"definitely seventh.",["r5 .4 1 - battle|sound:.45:hit:.9;panel:0:FFC43A:DOOR 6","r7 .35 1 - battle @4|sound:.5:boom:1;panel:0:FFC43A:DOOR 7"]),
("The eighth door",P,"eighth nobody",["eighth .3 1 - tense|panel:.3:FF5A4A:DOOR 8;sound:.2:boom:1","eighth2 .8 1 - tense @7"]),
("The eighth door",.05,None,["keep1 .3 1 - tense|hush:0:.4;sound:.4:boom:1"],1.7),
("What was in there?",.1,"all",["ask .3 1 - calm"]),
("What was in there?",q,"how out",["ask2 .3 1 - calm"]),
("What was in there?",q,"same",["tell .4 1 - calm"]),
("What was in there?",.4,"gone",["END maze .4"])])
ed("n10","Three Friends","60 122 37 dragon",None,[
("The cube",.05,"black alone, four",["cube .3 1 lift tense|sound:.1:boom:.8","four .3 1 lift tense @11","four2 .3 1 lift tense @17"]),
("The climb",P,"first hold",["oneboss .3 1 lift tense|panel:0:FFC43A:FLOOR 1;sound:0:boom:.7","onehold .35 1 lift battle @6|sound:.6:hit:.9"]),
("The climb",q,"second",["twohold .35 1 lift battle|panel:0:FFC43A:FLOOR 2;sound:.6:boom:.9"]),
("The climb",q,"third, not",["threeboss .3 1 lift tense|panel:0:FFC43A:FLOOR 3","threego .5 1 lift tense @5","threehold .4 1 lift battle @9|sound:.5:hit:.9"]),
("The king",P,"himself, never",["alone .3 1 lift tense","king .3 1 lift tense @4|sound:0:boom:1","kinghit .4 1 lift battle @8|sound:.45:boom:1;hurt:.45;hearts:0:6:1:.45","downup .4 1 lift sad @14"]),
("The king",.05,None,["turn .9 1 lift tense|hush:0:.3;sound:.35:boom:1","fin3 .3 .85 lift battle +2|sound:.7:boom:1"],3.6),
("Friends",.2,"there,",["behind .4 1 lift calm"]),
("Friends",q,"nobody horns.",["behind 3.4 1 lift calm"]),
("Friends",P,"friends",["together .3 1 lift end"]),
("Friends",.12,"need",["END together 1.8"])])
ed("n11","Twelve Keys","61 118 42 stars",None,[
("Twelve keys",.05,"twelve fight",["keys .3 1 - calm","hall .3 1 - calm @7|panel:.1:FFC43A:12 KEYS"]),
("Twelve keys",P,"years,",["c1 .4 1 - battle|sound:.6:whoosh:.7"]),
("Twelve keys",q,"behind hurt.",["c2 .4 1 - battle|sound:.6:hit:.8","c3 .4 1 - battle @6|sound:.6:hit:.8"]),
("Enough",P,"strongest finished behind",["falls .4 1 - tense|sound:.7:boom:1","fallen2 .3 1 - sad @8","decide .4 1 - sad @13"]),
("Borrowed",P,"didn't anyone.",["decide 2.2 1 - tense"]),
("Borrowed",q,"borrow",["borrow .3 1 - tense|sound:.8:win:.6"]),
("Borrowed",.05,None,["darie .3 1 - battle|sound:0:pop:.7","dtaur .3 1 - battle +0.34|sound:0:pop:.7","dgemi .3 1 - battle +0.68|sound:0:pop:.7","dcanc .3 1 - battle +1.02|sound:0:pop:.7","dvirg .3 1 - battle +1.36|sound:0:pop:.7","dlibr .3 1 - battle +1.70|sound:0:pop:.7","dscor .3 1 - battle +2.04|sound:0:pop:.7","dsagi .3 1 - battle +2.38|sound:0:pop:.7","dcapr .3 1 - battle +2.72|sound:0:pop:.7","daqua .3 1 - battle +3.06|sound:0:pop:.7","dpisc .3 1 - battle +3.40|sound:0:pop:.7"],3.75),
("Together",.1,"all with",["dleo .3 1 - battle|sound:.1:whoosh:.8","w3 .3 1 - battle @5|sound:.5:boom:1"]),
("Your turn",P,"twelve",["hall3 .3 1 - end"]),
("Your turn",.12,"waiting",["END hall3 2.2"])])
ed("n12","Level One","62 126 43 blades",None,[
("Level one",.05,"hundred, one, purpose.",["hundred .3 1 - tense|panel:.2:FFC43A:LEVEL 100","calm .3 1 - calm @7|panel:.1:FFC43A:LEVEL 1;sound:.1:sad:.6"]),
("On purpose",P,"top, again",["hundred 2.4 1 - calm"]),
("On purpose",q,"no.",["reset .3 1 - calm"]),
("On purpose",q,"three",["reset 2.2 1 - calm"]),
("All the way back",P,"bottom,",["up1 .35 1 - battle|sound:.5:hit:.7;panel:0:FFC43A:FIRST TIME"]),
("All the way back",q,"harder.",["up2 .35 1 - battle|sound:.5:hit:.9;panel:0:FFC43A:SECOND TIME","up3 .35 1 - battle @5|sound:.5:boom:1;panel:0:FFC43A:THIRD TIME"]),
("Lucky day",P,"three one lucky",["three3 .3 1 - tense","walk .3 1 - calm @7","three .3 1 - tense @13"]),
("Lucky day",.45,"wasn't.",["three2 .4 1 - tense|hush:0:.5"]),
("Lucky day",.05,None,["boom .6 1 - battle|sound:.3:riser:.7","boom2 1.6 .85 - battle +1.5|sound:.5:boom:1"],3.2),
("Your turn",P,"one.",["boom3 .55 1 - battle|sound:.05:boom:.8"]),
("Your turn",.12,"careful, before.",["END on .4"])])
ed("n13","Falling Star","63 124 40 stars",None,[
("A star fell",.05,"star running.",["star .2 1 - tense|sound:.1:riser:.7;sound:2.3:boom:1"]),
("A star fell",q,"away",["star2 2.3 1 - tense"]),
("The other way",P,"only",["run2 .1 .8 - tense"]),
("The other way",q,"crystal, hatching.",["crater2 .3 1 - tense","hatch2 .3 1 - tense @9|sound:.2:boom:.8"]),
("By the dozen",P,"dozen,",["m1 .35 1 - battle|sound:.5:hit:.9","m2 .35 1 - battle @6|sound:.5:boom:.9"]),
("By the dozen",q,"out behind",["m3 .35 1 - battle|sound:.5:hit:.9;mana:0:30:3:.5:.6","low .3 1 - sad @7"]),
("Everybody",.4,"everybody",["all .3 1 - tense|hush:0:.4;sound:.4:win:.6"]),
("Everybody",.3,"turned",["all2 .3 1 - tense"]),
("Everybody",.05,None,["charge .4 1 - battle|sound:.8:boom:1","charge3 .3 1 - battle +1.5|sound:.6:boom:1"],2.8),
("Your turn",P,"twelve",["charge2 3.65 .55 - calm"]),
("Your turn",.12,"which",["END crater2 .3"])])
ed("n14","Ten Seconds","64 126 41 piano",None,[
("Three times",.05,"don't three",["face .3 1 - tense|sound:.1:boom:.6"]),
("Three times",P,"first hammer, back.",["ham1 .35 1 - battle|panel:0:FF5A4A:TRY 1;sound:.75:boom:1;hurt:.8","back6 .35 1 grey tense @9|sound:.3:riser:.6;panel:.1:7FD0FF:-10 SECONDS"]),
("Three times",q,"dodged foot, again.",["dodge .3 1 - battle|panel:0:FF5A4A:TRY 2;sound:.75:hit:.8","back1 1.45 1 grey tense @15|sound:.3:riser:.6;panel:.1:7FD0FF:-10 SECONDS"]),
("He learned",P,"learned didn't first",["study .3 1 - calm","back3 .3 1 - tense @11","face 1.6 1 - tense @20"]),
("Try four",P,"already",["moved .3 1 - battle|panel:0:FF5A4A:TRY 4;sound:.75:hit:.8"]),
("Try four",q,"already",["behind .8 1 - tense"]),
("Try four",.05,None,["fin .35 .85 - battle|hush:0:.25;sound:.6:boom:1"],1.9),
("Been here before",.15,"fastest",["fin2 .5 1 - battle|sound:.4:boom:.8"]),
("Been here before",q,"isn't",["walk .3 1 - end"]),
("Been here before",.12,"before.",["END walk 1.5"])])
# ---- Dec 29: form against form, 15 to 20 s. What there is to do, in the order a player meets it.
C=lambda t,at=.15: f"panel:{at}:FFC43A:{t}"
HIT=lambda at=.75: f"sound:{at}:boom:1"
ed("n15","Dragon vs God","65 128 38 dragon",None,[
("One spell",.05,"one spell.",["up .15 1 - tense|sound:.4:whoosh:.8;sound:.9:boom:.8"]),
("What there is to do",q,"hundred fifty hours",["a1 .3 1 - battle|"+HIT(0.91),"b1 .3 1 - battle @7|"+C("150 HOURS",0)+";"+HIT(0.91)]),
("What there is to do",q,"guild friends, wars",["a2 .3 1 - battle|"+C("YOUR OWN GUILD")+";"+HIT(0.26),"b2 .3 1 - battle @7|"+C("GUILD WARS",0)+";"+HIT(0.54)]),
("What there is to do",.2,"events whole",["a3 .3 1 - battle|"+C("EVENTS")+";"+HIT(0.36)]),
("What there is to do",q,"other dimensions.",["b3 .3 1 - battle","air .3 1 - battle @8|"+C("OTHER DIMENSIONS",0)+";"+HIT(0.74)]),
("By then",.25,"This you",["big .3 1 - battle|"+HIT(0.72),"END end .3 @5"])])
ed("n16","Demon vs Griffin","66 126 41 blades",None,[
("Two players",.05,"players.",["up .15 1 - tense|sound:.4:whoosh:.8;sound:1:boom:.8"]),
("The first one",q,"story hundred fifty hours.",["b1 .3 1 - battle|"+HIT(0.36),"r .2 1 - tense @7","a1 .3 1 - battle @12|"+C("150 HOURS",0)+";"+HIT(0.51)]),
("The second one",.2,"guild friends,",["a2 .3 1 - battle|"+C("YOUR OWN GUILD")+";"+HIT(0.25)]),
("The second one",q,"war",["b2 .3 1 - battle|"+C("GUILD WARS")+";"+HIT(0.54)]),
("The second one",q,"different dimension.",["a3 .3 1 - battle","air .3 1 - battle @5|"+C("OTHER DIMENSIONS",0)+";"+HIT(0.73)]),
("Both right",.25,"both right.",["big .3 1 - battle|"+HIT(0.72),"END end2 .3 @4"])])
ed("n17","Light vs Shadow","67 124 40 stars",None,[
("One guild",.05,"guild together.",["up .15 1 - tense|sound:.4:whoosh:.8;sound:.9:boom:.8"]),
("What they did",q,"whole story, hundred fifty hours",["a1 .3 1 - battle|"+HIT(0.41),"b1 .3 1 - battle @6","a3 .3 1 - battle @12|"+C("150 HOURS",0)+";"+HIT(0.35)]),
("What they did",.2,"events, dimensions.",["a2 .3 1 - battle|"+C("EVENTS")+";"+HIT(0.35),"b2 .3 1 - battle @8|"+C("OTHER DIMENSIONS",.1)+";"+HIT(0.54)]),
("The split",q,"own guild.",["h .2 1 - tense","r .2 1 - tense @6|"+C("YOUR OWN GUILD",.1)]),
("War",.25,"war.",["big .3 1 - battle|"+C("GUILD WARS",.5)+";"+HIT(0.72),"END end .3 @4"])])
ed("n18","Star vs Devil","68 126 39 frost",None,[
("The first week",.05,"magic.",["up .15 1 - tense|sound:.4:whoosh:.8;sound:.9:boom:.8"]),
("The first week",q,"guild friends, war.",["a1 .3 1 - battle|"+C("YOUR OWN GUILD",.5)+";"+HIT(0.86),"b1 .3 1 - battle @12|"+C("GUILD WARS",.1)+";"+HIT(0.91)]),
("Then",.2,"star whole server",["a3 .3 1 - battle|"+C("EVENTS")+";"+HIT(1.6),"b2 .3 1 - battle @5|"+HIT(0.54)]),
("Then",q,"other dimensions.",["a2 .3 1 - battle|"+C("OTHER DIMENSIONS")+";"+HIT(0.25)]),
("Still to go",.25,"hundred fifty hours",["clash2 .3 1 - battle|"+C("150 HOURS",.9)+";"+HIT(0.95),"big .3 1 - battle @9|"+HIT(0.72),"END end .3 @15"])])
ed("n19","Swords vs Darkness","69 122 42 blades",None,[
("The question",.05,"FairyCraft.",["up .15 1 - tense|sound:.4:whoosh:.8;sound:1:boom:.8"]),
("The answer",q,"hundred fifty hours side",["a1 .3 1 - battle|"+HIT(0.5),"b1 .3 1 - battle @6|"+C("150 HOURS",.1)+";"+HIT(0.54)]),
("The answer",.2,"guild friends, war",["a2 .3 1 - battle|"+C("YOUR OWN GUILD")+";"+HIT(0.25),"b2 .3 1 - battle @10|"+C("GUILD WARS",.1)+";"+HIT(0.54)]),
("The answer",q,"events, other dimensions.",["a3 .3 1 - battle|"+C("EVENTS",.1)+";"+HIT(0.41),"air .3 1 - battle @4|"+C("OTHER DIMENSIONS",.1)+";"+HIT(0.74)]),
("Or this",.25,"this all day.",["big .3 1 - battle|"+HIT(0.72),"END end .3 @5"])])
