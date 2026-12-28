package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SceneWork.Steps;
import com.arcaneguilds.quest.SceneWork.Tale;

import java.util.List;
import java.util.Random;

/**
 * Council missions without end, like the guilds' requests and the dark guilds' jobs (Evan, Dec 25 2026): who asks, who did
 * it, what was taken, where the trail leads and what goes wrong are all drawn at random. {@link CouncilMissions} hangs them
 * up between its written stories.
 */
final class CouncilDeeds {
    private CouncilDeeds() {}

    static final List<String> CLIENTS = List.of("Council Prosecutor", "Council Spymaster", "Prison Warden", "Archive of Kingsbloom", "Rune Knight Captain", "Chair of the Magic Council",
            "Kingsbloom Castle", "Mayor of Rosehaven", "Judge of the High Court", "Council Archivist", "Harbour Watch of Saltmere", "Railway Police", "Night Clerk of the Council", "Retired Inspector");

    /** Somebody the Council looks for: {@code rival} is a place in {@link QuestGen#RIVALS}. */
    private record Wanted(String name, int rival, String why) {}

    private static final List<Wanted> WANTED = List.of(new Wanted("Midnight Arsonist", 0, "sets fire to town halls and sends a drawing of each one"),
            new Wanted("Frozen Smile", 1, "leaves whole banks under ice"), new Wanted("Whistling Burglar", 2, "is only ever heard, never seen"),
            new Wanted("Flood Bringer", 3, "drowns a harbour for every coin nobody pays"), new Wanted("Tunnel Baron", 4, "has dug a way into every vault in the east"),
            new Wanted("Duellist Without a Name", 5, "has beaten nine Rune Knights and kept their badges"), new Wanted("Masked Ball Thief", 6, "dances with the guests and leaves with their jewels"),
            new Wanted("Man Behind the Shadow", 7, "sells the secrets of whoever stands in the light"), new Wanted("Sharpshooter of the Pass", 8, "never misses a mail coach"),
            new Wanted("Forger of Runes", 9, "writes contracts that nobody can leave"), new Wanted("Pack Leader of the Hills", 10, "lets wolves collect the debts"),
            new Wanted("Fallen Champion", 11, "breaks arenas, and whoever is in them"), new Wanted("Thief of Yesterday", 12, "robs the same shop on the same day, again and again"),
            new Wanted("Perfumer of Doom", 13, "puts whole streets to sleep"), new Wanted("Smiling Swindler", 6, "sold the same bridge to eleven mayors"),
            new Wanted("Iron Usurer", 4, "lends one coin and takes the house"), new Wanted("Black Sail Captain", 3, "raids the coast under a stolen Council flag"),
            new Wanted("Professor of Forbidden Magic", 9, "gives lessons to anyone who pays"));

    /** Something that is dangerous in the wrong hands: its name, what it looks like while it is sealed, and what it does. */
    private record Relic(String name, String item, String does) {}

    private static final List<Relic> RELICS = List.of(new Relic("Weeping Mask", "minecraft:phantom_membrane", "whoever wears it forgets their own name"),
            new Relic("Clock of the Last Hour", "minecraft:clock", "it runs backwards, and so does everyone near it"), new Relic("Black Lacrima", "minecraft:echo_shard", "it drinks the magic of a whole street"),
            new Relic("Crown of Whispers", "minecraft:golden_helmet", "it gives very bad advice"), new Relic("Demon's Inkwell", "minecraft:ink_sac", "what is written with it comes true, badly"),
            new Relic("Mirror of the Drowned", "minecraft:glass", "the reflection has started to wave"), new Relic("Ember That Never Dies", "minecraft:blaze_powder", "it has burned through four safes"),
            new Relic("Frozen Heartbeat", "minecraft:heart_of_the_sea", "the winter follows it"), new Relic("Bell of Bad News", "minecraft:bell", "every time it rings, a roof falls in"),
            new Relic("Puppet King", "minecraft:totem_of_undying", "in the morning it always sits somewhere else"), new Relic("Chain of the First Prison", "minecraft:chain", "it is looking for a prisoner"),
            new Relic("Star That Fell Twice", "minecraft:nether_star", "it hums, and wolves answer"), new Relic("Book Without an End", "minecraft:enchanted_book", "nobody who began it has stopped reading"),
            new Relic("Bone Flute", "minecraft:bone", "it calls things that should stay asleep"));

    /** What a case is about. */
    private static final List<String> CASES = List.of("the vanished tax money", "the poisoned well", "the burned ballot box", "the empty reliquary", "the forged treaty", "the stolen guild seal",
            "the broken barrier", "the missing witness", "the haunted courtroom", "the cut bridge", "the false alarm", "the silent bell", "the switched verdict", "the sunken ferry", "the painted-over portrait", "the locked room");
    private static final List<String> GANGS = List.of("Crimson Lantern", "Hollow Crown", "Rusted Fang", "Ninth Candle", "Silent Choir", "Broken Compass", "Ashen Hand", "Velvet Noose", "Laughing Skull", "Drowned Rose",
            "Seven Knives", "Moth and Flame", "Grey Parade", "Last Supper Club");
    private static final List<String> PLACES = List.of("an old lighthouse", "a chapel without a roof", "a closed mine", "an inn that nobody owns", "a camp in the hills", "a barge on the river", "a ruined watchtower", "the cellar of a theatre");
    private static final List<String> WITNESSES = List.of("Nervous Bookkeeper", "Retired Hitman", "Singing Informer", "Cook of the Dark Guild", "Runaway Apprentice", "Forgetful Spy", "Sorry Swindler", "Old Safecracker", "Talkative Pirate",
            "Double Agent", "Former Bodyguard", "Prince of Pickpockets");

    private enum Deed { MANHUNT, CASE, CONVOY, WITNESS, RAID, DISGUISE, RELIC, EVIDENCE, RIOT, JAILBREAK, MOLE, BEAST, MARKET, DOUBLE_CASE, RESCUE, CIRCLE }

    private static <T> T any(Random r, List<T> of) {
        return of.get(r.nextInt(of.size()));
    }

    private static String word(Random r, String... of) {
        return of[r.nextInt(of.length)];
    }

    /** One mission for a rank: Recruit, Rune Knight, Captain, Council Member. */
    static Tale make(Random r, int tier) {
        var client = any(r, CLIENTS);
        var wanted = any(r, WANTED);
        var second = any(r, WANTED.stream().filter(w -> w != wanted).toList());
        var relic = any(r, RELICS);
        String matter = any(r, CASES), gang = "the " + any(r, GANGS), place = any(r, PLACES), witness = any(r, WITNESSES);
        String who = "the " + wanted.name, land = "", where = "";
        if (tier > 0) {
            var l = QuestGen.LANDS[r.nextInt(QuestGen.LANDS.length)];
            land = l[0];
            where = l[1];
        }
        int beast = r.nextInt(QuestGen.BEASTS.size()), few = 2 + tier / 2, many = 3 + tier;
        String title, tale, done;
        Steps steps;
        switch (Deed.values()[r.nextInt(Deed.values().length)]) {
            case MANHUNT -> {
                title = word(r, "Wanted: ", "Hunt for ", "The Last Night of ", "On the Heels of ") + who;
                tale = cap(who) + " " + wanted.why + ". The posters didn't help. You will.";
                done = word(r, "The posters can come down.", "They asked for your autograph. We said no.", "Nine years on the list, and one evening with you.");
                steps = w -> w.crooks(few, "Beat the lookouts").alive(wanted.rival, wanted.name);
            }
            case CASE -> {
                title = word(r, "The Case of ", "Questions about ", "The Truth about ") + matter;
                tale = "Three people were there, and all three say they saw nothing. Find out what happened with " + matter + ", and don't arrest the wrong one.";
                done = word(r, "So it was them all along! Case closed.", "The judge read your report twice. The second time for fun.", "Everybody else may go home now. They send their thanks.");
                steps = w -> w.solve(matter).arrest(1, "Catch the culprit");
            }
            case CONVOY -> {
                title = word(r, "One Way Trip for ", "The Long Walk of ", "No Stops for ") + who;
                tale = cap(who) + " " + wanted.why + ", and sits in chains at last. Their friends would like to change that. Bring them to the prison wagon.";
                done = word(r, "Delivered, signed, locked.", "Did they try the trick with the shoelace? They always do.", "The cell has a view of the wall. They deserve it.");
                steps = w -> w.escort(wanted.name).crooks(few, "Beat the friends who come too late");
            }
            case WITNESS -> {
                title = word(r, "Bring the " + witness + " to Court", "Keep the " + witness + " Alive", "Safe Passage for the " + witness, "The " + witness + " Must Speak");
                tale = "The " + witness + " will tell the court everything about " + gang + ". If they get there. Clear the road, then walk beside them.";
                done = word(r, "They talked for six hours. We ran out of paper.", "The court was silent. Then everybody spoke at once.", "They asked for you as a bodyguard. For life.");
                steps = w -> w.crooks(few, "Clear the road").escort(witness);
            }
            case RAID -> {
                title = word(r, "Raid on ", "The Fall of ", "Knock on the Door of ") + gang;
                tale = "We know where " + gang + " meet: in " + place + ". Go in, stop them, and save the papers before they burn them.";
                done = word(r, "Their lease has ended.", "Their own list of crimes, in their own hand. How kind.", "One guild less that people whisper about.");
                steps = w -> w.crooks(many, "Break into the hideout").crates("Save the papers from the fire");
            }
            case DISGUISE -> {
                title = word(r, "A Guest of ", "Under the Hood of ", "Dinner with ") + gang;
                tale = cap(gang) + " take in new people tonight in " + place + ". Be one of them until you have their plans. Smile. Not too much.";
                done = word(r, "They have voted you member of the month. Awkward.", "Every plan, every name. They still wait for you with cake.", "You may take off the hood now. Please do.");
                steps = w -> w.sneak("Take the plans of the guild unseen").crooks(few, "Fight off whoever followed you");
            }
            case RELIC -> {
                title = word(r, "Seal the ", "Don't Touch the ", "Hands Off the ") + relic.name;
                tale = "The " + relic.name + " has turned up in " + place + ", and " + relic.does + ". Stand in the circle until it sleeps, whatever comes.";
                done = word(r, "Locked away. The key as well.", "It sleeps. Let us all speak quietly.", "On the shelf with the others. We need a bigger shelf.");
                steps = w -> w.crooks(few, "Drive off whoever wants it").seal(relic.name, relic.item);
            }
            case EVIDENCE -> {
                title = word(r, "Paper Burns: ", "Before the Smoke Clears: ", "Five Boxes about ") + matter;
                tale = "Everything we know about " + matter + " lies in " + place + ", and somebody has just bought a torch. Save what you can, then ask them why.";
                done = word(r, "A little burnt at the edges. So are you.", "With this the court needs ten minutes.", "It smells of smoke and justice.");
                steps = w -> w.crates("Save the evidence from the fire").arrest(few, "Bring in the arsonists");
            }
            case RIOT -> {
                title = word(r, "Riot over ", "Loud Words about ", "Barricades and ") + matter;
                tale = "Half the town is angry about " + matter + ", and " + gang + " sell them the torches. Calm the crowd. Alive, please.";
                done = word(r, "They have apologised to the fountain.", "Quiet, and nobody hurt. Textbook.", "The torches were returned for a refund.");
                steps = w -> w.arrest(many, "Bring in the rioters alive").crooks(few, "Beat the ones who stirred them up");
            }
            case JAILBREAK -> {
                title = word(r, "Empty Cells: ", "Out by the Window: ", "Prison Break of ") + who;
                tale = cap(who) + " " + wanted.why + ", and has just walked out of prison with everybody who wanted to come along. Count to " + (many + 1) + " and don't stop before.";
                done = word(r, "All back, and all sulking.", "We have changed the locks. And the warden.", "They had only got as far as the bakery.");
                steps = w -> w.arrest(many, "Bring back the convicts").alive(wanted.rival, wanted.name);
            }
            case MOLE -> {
                title = word(r, "Somebody Talks to ", "A Friend of ", "Letters to ") + gang;
                tale = cap(gang) + " know our plans before we do. Get the letters out of " + place + ", and find out which of us three writes them.";
                done = word(r, "I had lunch with them every day.", "The chair is empty, and so is the biscuit tin. It was them.", "Now we can plan again. Quietly.");
                steps = w -> w.sneak("Take the letters unseen").solve("the leak").arrest(1, "Arrest the traitor");
            }
            case BEAST -> {
                String kind = QuestGen.BEASTS.get(beast).mob();
                kind = cap(kind.substring(kind.indexOf(':') + 1).replace('_', ' '));
                String name = word(r, "Forbidden ", "Enchanted ", "Runaway ", "Overfed ") + kind;
                title = word(r, "Against All Laws of Nature: ", "Not a Pet: ", "Somebody Made This: ") + "the " + name;
                tale = cap(who) + " " + wanted.why + ", and now breeds monsters in " + place + ". One has grown out of its cage. And out of the building.";
                done = word(r, "The zoo has declined. Politely.", "We found the recipe and ate it. Burned it, I mean.", "No more monsters by mail order.");
                steps = w -> w.sneak("Take the breeder's recipe unseen").giant(beast, name, "8A4AC0");
            }
            case MARKET -> {
                title = word(r, "Black Market: ", "Not for Sale: ", "Going Once, Going Twice: ") + "the " + relic.name;
                tale = "Tonight " + gang + " auction the " + relic.name + " in " + place + ". They say that " + relic.does + ". Close the auction and take the seller along.";
                done = word(r, "Sold, to the Council, for nothing.", "Eleven bidders arrested themselves out of fright.", "What was the highest bid? Just asking.");
                steps = w -> w.crooks(many, "Beat the guards of the auction").crates("Save the goods from the fire").alive(8, "Auctioneer");
            }
            case DOUBLE_CASE -> {
                title = word(r, "Follow the Money: ", "Two Birds: ", "It Goes Deeper: ") + matter;
                tale = "Behind " + matter + " somebody pays the bills, and we think it is " + who + ". Solve the case, and the name will follow.";
                done = word(r, "I knew it! I didn't, but I will say so.", "The small fish and the big one, in one net.", "Two files closed. I can see my desk again.");
                steps = w -> w.solve(matter).alive(wanted.rival, wanted.name);
            }
            case RESCUE -> {
                title = word(r, "The " + witness + " Is Missing", "Held by " + gang, "Ransom for the " + witness);
                tale = cap(gang) + " hold the " + witness + " in " + place + " and ask for a ransom. The Council doesn't pay. It sends you.";
                done = word(r, "Safe and sound, and already complaining about the food.", "We send " + gang + " a bill for your time.", "They hugged me. I am not used to that.");
                steps = w -> w.crooks(many, "Break through the guards").mage(second.rival, second.name, false).escort(witness);
            }
            default -> {
                title = word(r, "The Circle of ", "Midnight with ", "The Wrong Song of ") + gang;
                tale = cap(gang) + " stand in a circle in " + place + " and wake the " + relic.name + ". It is said that " + relic.does + ". Break the circle, then hold yours.";
                done = word(r, "They had the words wrong anyway. Luckily.", "The candles were quite nice. We kept those.", "Silence. How lovely.");
                steps = w -> w.crooks(many, "Break the circle").seal(relic.name, relic.item).arrest(few, "Arrest the singers");
            }
        }
        if (!where.isEmpty()) tale += " The trail leads to " + where + ".";
        int twist = r.nextInt(8);
        if (tier == 3) tale += " And watch your back: the " + second.name + " " + second.why + ", and has heard that you are coming.";
        else if (twist == 0) tale += " Somebody warned them, so expect an ambush on the way back.";
        else if (twist == 1) tale += " A bounty hunter wants to be there first.";
        else if (twist == 2) tale += " One of them always gets away. Not this time.";
        String to = land;
        Steps middle = steps;
        return new Tale(cap(title), client, tale, done, w -> {
            if (!to.isEmpty()) w.travel(to);
            middle.add(w);
            if (tier == 3) w.mage(second.rival, second.name, true);
            else if (twist == 0) w.crooks(few, "Beat the ambush on the way back");
            else if (twist == 1) w.mage(second.rival, "Bounty Hunter", false);
            else if (twist == 2) w.arrest(1, "Catch the one who runs");
        });
    }

    private static String cap(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
