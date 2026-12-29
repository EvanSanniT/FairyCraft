s=open("D:/FairyCraft/workshop/story12/legend_plan.py",encoding="utf-8").read()
S=[
("The wall",["This player had the fastest lightning on the whole server, and there was one boss that just didn't care.","It's called Thunderhoof, and its skull is so thick that his best spell slid right off it."],
 "Bolts rip across a field and light up his grin. The smoke clears and Thunderhoof is standing there, chewing. It lowers its head and he goes flying at the camera.","Boss bar stuck at 100%, then ATTEMPT 1: LOST","Fast, cocky electric music that cuts out on the hit"),
("Trial and error",["So he tried being faster, and he tried hitting it from behind, and one time he even tried it at night, while it was asleep.","But it always ended the same way, because he ran out of magic, and Thunderhoof never ran out of anything."],
 "Three quick fails filmed from the same spot, each funnier than the last. Then slow: he throws one more bolt and only a spark comes out of his hand.","ATTEMPT 9, ATTEMPT 17, ATTEMPT 30, and a mana bar hitting zero","A drum hit on every loss, then a sad fizzle"),
("The dragon",["After thirty losses he went looking for help, and he found it fast asleep, at the bottom of the deepest cave on the map.","The dragon told him that his problem was simple: he had spent his whole life throwing lightning, and he'd never learned how to catch it."],
 "A black cave, lit only by the sparks on his hands. One spark lands on a scale. Lines of light run along a body the size of a street, and an eye opens.","LOST MAGIC: LIGHTNING DRAGON SLAYER","One deep note, a slow breath, distant thunder"),
("The trials",["So it sent him out into the worst storm of the year, and it told him to stand still.","The first bolt knocked him flat, and so did the next twenty, until one of them hit him and he was still standing there, and for some reason it was delicious.","Then he went back down and fought the dragon, over and over, until it finally bowed its head."],
 "A bare peak in the rain. Bolt, down. Bolt, down. Bolt, and he's still on his feet, blinking, with sparks around his mouth. Then flashes of the duel, ending on the dragon's bow.","TRIAL 1: SURVIVE THE STORM, then TRIAL 2: BEAT THE DRAGON","Drums build with every bolt, with one tiny pause for the word delicious"),
("Attempt 31",["For attempt thirty-one, he waited for rain.","He fought better than he ever had, and he still ran out of magic, just like every time before, and Thunderhoof put its head down to finish him."],
 "The same field as the opening, now dark and soaked. Our best fight: dodges, slides, claws of lightning. Then the spark fizzles again and Thunderhoof charges.","Boss bar down to 40%, mana bar hitting zero, one heart left","Full music that drains away until only rain is left"),
("The bolt",["Then the sky cracked open, and a bolt of lightning came down right on top of him, and he ate it."],
 "Everything stops. White light, then slow motion: the bolt bends into his mouth, his eyes light up, and the rain hangs in the air around him.","Mana bar slams back to full","Total silence, one bite, then thunder"),
("The win",["One punch later it was over, and they heard the thunder three towns away."],
 "He meets the charge head on, fist against skull. Seen from far off, one flash lights up the whole valley. Thunderhoof tips over.","Boss bar to 0%, then VICTORY","The biggest hit in the video, then the theme"),
("The morning after",["Now he checks the weather every single morning, and so does every boss on the server."],
 "He leans out of a window in the sun, a little disappointed. Cut to a huge boss peeking up at one small grey cloud, then backing slowly into its cave.","CHANCE OF RAIN: 90%","Light, cheeky music and one far-off rumble"),
("The invite",["If you want a magic that almost nobody has, come and find it, on FairyCraft."],
 "Storm clouds open over the city, then the end card.","JOIN THE SERVER, FairyCraft.apexmc.co","The theme's last note"),
]
a=s.index("S=["); b=s.index("wc=lambda"); s=s[:a]+"S="+repr(S)+"\n"+s[b:]
for x,y in [("Nobody to Legend - script and plan","The Storm Eater - script and plan"),("Nobody to Legend","The Storm Eater"),
 ("Our own fire mage plays the hero. He looks rougher at the start and wears better gear as he climbs.","Our own hero again, now a lightning mage, with a new look after he learns the dragon's magic."),
 ("Three shots repeat on purpose so people feel how far he's come: the hall doors, the fallen chair, and the fire.","The spark fizzling in his hand is shown twice on purpose, so the bolt lands harder."),
 ("They laughed at him on day one.","30 losses. 1 storm."),("Everybody laughed when he said it. Would you give up all your magic to start over? Join us: FairyCraft.apexmc.co","Thirty losses, and then it started to rain. Join us: FairyCraft.apexmc.co"),
 ("him standing inside the fire.","him with the bolt in his teeth."),("What magic would you pick on day one?","How many tries would you give it?"),
 ("the new kid's first day, with the legend as his teacher.","the same story with another dragon, picked by the comments."),
 ('"The first try","The rematch"','"The bolt","The win"')]:
    assert x in s,x; s=s.replace(x,y)
exec(s)
