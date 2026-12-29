# scripts.py: the overnight stories. Paragraphs are read in one go; "|" marks where a scene (an edited line) ends.
T={}
T["n01-wrong-animal"]="""This mage wants to turn into a griffin, which is half lion, half eagle, and extremely cool.| The problem is that he keeps finding the wrong spell.

First, he turned into a goat.| Then it was a crab,| and then a frog,| and then, on the day he had to fight something enormous, he was a pig.

He fought it as the pig.| It didn't go well.

But he kept looking, and one night, at the very bottom of an old chest, he finally found the right one.

So if you're looking for him now, look up.| And if you ever meet a pig on FairyCraft, please be nice to it."""
T["n02-pick-a-number"]="""There's a castle with a hundred monsters in it, and before they let you in, you have to say how many you want to fight.

Most people say three.| This player said all of them.

He got through the first fifty before he started to get tired.| He got through the next forty with almost nothing left.| And then there was only one, and it was the worst one in the building.

So he looked at it, and he smiled, because he'd been saving something.

The more you take on at once, the more they're worth.| So, what's your number?"""
T["n03-forty-ties"]="""These two have fought each other forty times, and nobody has ever won.

One of them learned his magic from a white dragon, and the other one learned his from a shadow dragon, so they never really stood a chance of getting along.

But the forty-first time, something bigger showed up, and it didn't care whose turn it was.| It flattened the white one,| and then it flattened the shadow one,| and then, completely by accident, they both attacked at the same moment.

It turns out that light and shadow were never supposed to fight each other.

They're still not friends.| But if there's somebody you can't stand, bring them to FairyCraft."""
T["n04-the-other-you"]="""If you jump through one of these, you end up in a different world, where the islands float and the magic is running out.

And somewhere in that world, there's another you.

This player found his.| They had the same face and the same coat, but the other one was faster, and he was stronger, and he had never lost a fight in his life.

So they fought, and he knocked our guy down, again and again.| And then our guy knocked him down, just once, and he didn't know what to do.

He'd never had to get back up before.

Yours is out there too, on FairyCraft."""
T["n05-the-cat"]="""If you get good enough with dragon magic, you earn a flying cat.| It took this player months, and when he finally got one, it went straight to sleep.

It slept through the wolves.| It slept through the giant.| It woke up once, washed its face, and went back to sleep.

So he told everybody that the cat was completely useless.| And then he fell.

It turns out that the cat had been paying attention the whole time.

He still says it's useless.| He just says it from a lot higher up."""
T["n06-it-noticed"]="""The worst part about losing to the giant wasn't getting stepped on.| It was that the giant didn't notice.

It stepped on him on Monday.| It stepped on him again on Tuesday.| On Wednesday he hit it with everything he had, and it scratched its leg.

He wasn't even angry any more.| He just wanted it to know that he was there.

So he went and found a very old kind of magic, the kind that giants use,| and on Thursday he came back.

This time, it noticed.

There's a giant in every corner of FairyCraft.| Go and introduce yourself."""
T["n07-free-bread"]="""Every morning, the baker in this town gives him a loaf of bread, and every morning he promises that he'll pay her back.| He never does, because he never has any money.

Then one night a dark guild came over the hill, and they wanted the whole town.

Everybody ran home and locked their doors, and when they looked out of their windows, there was one person still standing in the square.

It took him until sunrise.

In the morning, the whole town was waiting outside the bakery, and nobody would let him pay.

So when a town on FairyCraft calls for help, go.| You'll never be hungry again."""
T["n08-no-sword"]="""He showed up to the duel without a sword, so everybody thought he'd already lost.

The other guy had one, and it was a really nice one, and he'd spent everything he had on it.| He even offered to wait, if he wanted to go home and get his.

And he said no, that's fine, I brought a few.

It turns out he'd been collecting them.

The nice sword lasted about four seconds.| He gave it back afterwards, because he already had one just like it.

You can duel anyone on FairyCraft.| Just ask them what they brought first."""
T["n09-eighth-door"]="""There are three doors, and there's something behind every one of them that wants to eat you.

After every room, you can take what you've won and go home, or you can pick another door.| He should have gone home after the third one.| He definitely should have gone home after the seventh.

But there's an eighth door, and nobody he knew had ever seen what was behind it.

Now people ask him about it all the time.| They want to know what's in there, and how he got out,| and he always tells them the same thing.

You should have gone home."""
T["n10-three-friends"]="""There's a black cube in the sky with a king at the top of it, and you can't get to him alone, so four of them went.

On the first floor, one of them stayed behind to hold the door.| On the second floor, another one did.| And on the third, the last one told him not to look back.

So he reached the king by himself, and he did the one thing that he'd promised them he would never do.

And when it was over, he turned around, and they were all standing there,| and nobody said a word about the horns.

Bring your friends to FairyCraft.| You're going to need them."""
T["n11-twelve-keys"]="""This mage has twelve golden keys, and every one of them opens a door to somebody who will fight for him.

So for years, that's how it went.| He called them, and he stood behind them, and he watched them get hurt.

And one day the strongest one of all went down, and he decided that he was finished standing behind people.

So he didn't call anyone.| He asked if he could borrow something instead.

Now when he fights, all twelve of them are with him, and nobody has to stand in front.

There are twelve keys on FairyCraft.| Somebody's waiting behind every door."""
T["n12-level-one"]="""Yesterday this player was level one hundred, and today he's level one, and he did it on purpose.

When you reach the very top, you're allowed to start again from nothing.| Most people say no.| He's said yes three times.

Every time, he went all the way back to the bottom,| and every time, he came back hitting a little bit harder.

So when these three saw a level one walking home on his own, they thought that it was their lucky day.

It wasn't.

Everybody on FairyCraft starts at level one.| Just be careful, because some of them have done it before."""
T["n13-falling-star"]="""Last night a star fell on FairyCraft, and everybody who saw it started running.| Most of them were running away from it.

He was the only one going the other way,| and when he got there, the star was made of crystal, and it was hatching.

They came out by the dozen, so he fought them by the dozen,| and he'd almost run out of magic when he heard something behind him.

It was everybody else.

They'd all turned around.

When a star falls here, you've got twelve minutes.| So which way are you going to run?"""
T["n14-ten-seconds"]="""You don't remember this, but you have beaten him three times already.

The first time, you got him with the hammer, and he went back ten seconds.| The second time, he dodged the hammer, and you got him with your foot, so he went back again.

And every time he lost, he learned something new about you, and you didn't learn anything at all, because for you, it was always the first time.

So when you swung the hammer, he'd already moved.| And when you turned around, he was already there.

Now you tell everyone that he's the fastest mage on FairyCraft.| He isn't fast.| He's just been here before."""
# Dec 29: five short ones. Two forms fight while the narrator says what there is to do, in the order a player meets it.
# Checked in the game: about 150 hours of story and side quests (Brad; the plan says 140 for the story with quests beside it), 121 side quests, guild wars, star falls and festivals, Edolas, Tartaros, the Spirit World.
T["n15-dragon-vs-god"]="""You start FairyCraft with one spell.| Then there are about a hundred and fifty hours of story and side quests,| a guild to build with your friends, and wars to win together.

There are events for the whole server,| and when you run out of world, there are other dimensions.

This is what you look like by then."""
T["n16-demon-vs-griffin"]="""Both of these are players.| One of them did the story and the side quests, which took him about a hundred and fifty hours.

The other one started a guild with his friends,| went to war with another guild,| and somehow ended up in a different dimension.

On FairyCraft, they're both doing it right."""
T["n17-light-vs-shadow"]="""These two started a guild together.| They did the whole story, and all the side quests, about a hundred and fifty hours of it.

They won the events, and they fought their way through other dimensions.| And then one of them went and started his own guild.

So now it's a war."""
T["n18-star-vs-devil"]="""On your first day, you pick your magic.| A week in, you've got a guild with your friends, and another guild wants a war.

Then a star falls, and the whole server runs for it.| Then you find the other dimensions.

And you've still got about a hundred and fifty hours of story and side quests to go."""
T["n19-swords-vs-darkness"]="""People ask what there is to do on FairyCraft.| Well, there are about a hundred and fifty hours of story and side quests.

There's a guild to build with your friends, and other guilds to go to war with.| There are events, and there are other dimensions.

Or you can just do this all day."""
if __name__=="__main__":
    import re
    for n,t in T.items():
        open(f"D:/FairyCraft/voice2/night/{n}.txt","w",encoding="utf-8").write(re.sub(r"\| ?"," ",t).replace("  "," ")+"\n")
        w=len(re.sub(r"\|","",t).split()); print(n,w,"words,",len(t.split("\n\n")),"parts, about",round(w/3.45+len(t.split("\n\n"))*.35+1.5),"s")
