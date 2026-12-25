package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SceneWork.Steps;
import com.arcaneguilds.quest.SceneWork.Tale;

import java.util.List;
import java.util.Random;

/**
 * Dark jobs without end (Evan, Dec 25 2026: "unlimited and automatic just like the normal guild quests"): who is robbed, of
 * what, where, who stands in the way and what goes wrong are all drawn at random. {@link DarkJobs} hangs them up between its
 * written stories.
 */
final class DarkDeeds {
    private DarkDeeds() {}

    static final List<String> CLIENTS = List.of("Masked Client", "Voice Behind the Curtain", "Black Market Broker", "Fence of Oak Town", "Captain of the Black Ship",
            "Retired Pickpocket", "Debt Collector", "Railway Bandit", "Sore Loser", "Poison Alchemist", "Disgraced Nobleman", "Forger of Hargeon", "Crooked Stationmaster",
            "Smuggler Queen", "Gambler of Akane Beach", "Former Rune Knight");

    /** Somebody worth robbing, and what they are like. */
    private record Victim(String name, String why) {}

    private static final List<Victim> VICTIMS = List.of(new Victim("Baron of Crocus", "counts money for fun and reads the numbers aloud"),
            new Victim("Mayor of Shirotsume", "taxes everything, even naps"), new Victim("Jeweller of Crocus", "says nobody could ever rob them"),
            new Victim("Tax Office of Magnolia", "took our last hideout for unpaid taxes"), new Victim("Lacrima Company", "sells the same lacrima twice"),
            new Victim("Duke of the Eastern Hills", "has eleven houses and sleeps in none of them"), new Victim("Weekly Magazine", "called us the third-best villains of the year"),
            new Victim("Bank of Hargeon", "closed our account"), new Victim("Collector of Onibus", "owns forty clocks and is always late"),
            new Victim("Merchants' League", "hired a guild to get rid of us"), new Victim("Opera House of Crocus", "threw me out for humming"),
            new Victim("Museum of Fiore", "keeps the good things in the cellar"), new Victim("Countess of the Coast", "feeds her swans better than her servants"),
            new Victim("Railway Office", "charges extra for windows"), new Victim("Vineyard of the Clover Hills", "waters the wine"));

    /** Something worth taking: its name, what it looks like when it is carried, and what is said about it. */
    private record Loot(String name, String item, String said) {}

    private static final List<Loot> LOOT = List.of(new Loot("Singing Lacrima", "minecraft:amethyst_shard", "It sings at midnight. Off key."),
            new Loot("Golden Swan", "minecraft:gold_block", "Solid gold, and heavier than it looks."), new Loot("Black Pearl", "minecraft:ender_pearl", "Don't look into it for long."),
            new Loot("Forbidden Scroll", "minecraft:paper", "Don't read it aloud."), new Loot("Stolen Crown Jewel", "minecraft:diamond", "It was stolen before, so it doesn't count."),
            new Loot("Cursed Mirror", "minecraft:glass", "It says mean things. They are usually true."), new Loot("Dragon Scale", "minecraft:netherite_scrap", "Still warm after four hundred years."),
            new Loot("Barrel of Stardust", "minecraft:glowstone", "Sneeze and it is worthless."), new Loot("Phantom Mask", "minecraft:phantom_membrane", "Whoever wears it is forgotten for an hour."),
            new Loot("Ruby Heart", "minecraft:redstone_block", "It beats. Nobody knows why."), new Loot("Royal Seal", "minecraft:gold_nugget", "With this, any letter is from the king."),
            new Loot("Sleeping Egg", "minecraft:sniffer_egg", "Somebody's mother is looking for it."), new Loot("Bottle of Moonlight", "minecraft:honey_bottle", "Keep the cork in."),
            new Loot("Demon's Quill", "minecraft:feather", "It writes what you'd rather not say."), new Loot("Bag of Teleport Dust", "minecraft:glowstone_dust", "Half of it is somewhere else."));

    private static final List<String> FRIENDS = List.of("Two-Faced Card Sharp", "Safecracker with Nine Fingers", "Getaway Coachman", "Loud Lookout", "Master of Disguise",
            "Honest Swindler", "Mapmaker of the Sewers", "Explosives Expert", "Very Small Burglar", "Poet of the Underworld", "Old Lockpicker", "Smoke Mage");
    private static final List<String> OFFICERS = List.of("Captain of the Night Watch", "Inspector of the Rune Knights", "Commander of the Road Patrol", "Warden of the Fort",
            "Hound of the Council", "Captain with the Iron Glove", "Lieutenant Who Never Sleeps", "Knight Commander of the East", "Judge with a Sword", "Hunter of Dark Guilds");
    private static final List<String> HEROES = List.of("Hero of the Week", "Shining Swordsman", "Guild Champion", "Defender of the Weak", "Mage on the Posters", "Friend of All Children",
            "Pride of the City", "Mage with the Perfect Smile", "Protector of the Market", "Darling of the Newspapers");
    private static final List<String> HIDEOUTS = List.of("an old mill", "a border fort", "a camp in the woods", "a locked wagon", "a tower with one door", "the cellar of a tavern", "a chapel with too many guards");

    private enum Deed { BURGLARY, COACH, SMUGGLE, JAILBREAK, SPY, WAREHOUSE, RIVALS, HERO, SABOTAGE, AMBUSH, SWITCH, SWINDLE, MONSTER, SHOWDOWN }

    private static <T> T any(Random r, List<T> of) {
        return of.get(r.nextInt(of.size()));
    }

    private static String word(Random r, String... of) {
        return of[r.nextInt(of.length)];
    }

    /** One job of a size: small, serious or grand. */
    static Tale make(Random r, int tier) {
        var client = any(r, CLIENTS);
        var victim = any(r, VICTIMS);
        var loot = any(r, LOOT);
        String officer = any(r, OFFICERS);
        String friend = any(r, FRIENDS), boss = any(r, OFFICERS.stream().filter(o -> !o.equals(officer)).toList()), hero = any(r, HEROES), hideout = any(r, HIDEOUTS);
        String who = "the " + victim.name, what = "the " + loot.name, land = "", place = "";
        if (tier > 0) {
            var l = QuestGen.LANDS[r.nextInt(QuestGen.LANDS.length)];
            land = l[0];
            place = l[1];
        }
        int foe = r.nextInt(QuestGen.RIVALS.size()), beast = r.nextInt(QuestGen.BEASTS.size()), few = 2 + tier, many = 3 + tier;
        String title, tale, done;
        Steps steps;
        switch (Deed.values()[r.nextInt(Deed.values().length)]) {
            case BURGLARY -> {
                title = word(r, "A Night Visit to ", "Knock, Knock, ", "Empty the Safe of ", "Good Night, ") + victim.name;
                tale = cap(who) + " " + victim.why + ", and keeps " + what + " in a safe. Bring gloves.";
                done = loot.said;
                steps = w -> w.steal("Take the night guard's timetable unseen").vault("Open the safe and take " + what);
            }
            case COACH -> {
                title = word(r, "Stop the Coach of ", "Highway Robbery: ", "A Bump in the Road for ") + victim.name;
                tale = "A coach carries " + what + " to " + who + " tonight. Its guards were told that there is no danger. Correct them.";
                done = word(r, "They walked home. In the rain. ", "The horses liked you. ", "Right on time. ") + loot.said;
                steps = w -> w.knights(many, "Beat the guards of the coach").vault("Open the strongbox");
            }
            case SMUGGLE -> {
                title = loot.name + word(r, ", No Questions Asked", " by Moonlight", ", Special Delivery");
                tale = "The " + loot.name + " has to leave the country before " + who + " wakes up. The patrols have doubled. " + loot.said;
                done = word(r, "Nobody saw a thing, and that is what they'll swear.", "The boat is gone, and so is the problem.", "You are wasted on honest work.");
                steps = w -> w.smuggle(loot.name, loot.item);
            }
            case JAILBREAK -> {
                title = word(r, "Free the ", "Fetch Me the ", "A Cake with a File for the ") + friend;
                tale = "Without the " + friend + " our next job is off, and the Rune Knights hold them in " + hideout + ". Unhold them.";
                done = word(r, "Back already? They hadn't even finished their soup.", "Thinner, louder, and as useful as ever.", "They owe you one. They owe me nine.");
                steps = w -> w.knights(few, "Beat the prison guards").free(friend);
            }
            case SPY -> {
                title = word(r, "Secrets of ", "The Private Letters of ", "Borrow the Plans of ") + victim.name;
                tale = cap(who) + " " + victim.why + ". I want to know everything else about them as well. Their papers are in " + hideout + ".";
                done = word(r, "Oh, this is juicy. Oh, this is going to be expensive for them.", "Half of it is recipes. The other half is worth a castle.", "Now they work for us. They just don't know yet.");
                steps = w -> w.steal("Take the papers unseen");
            }
            case WAREHOUSE -> {
                title = word(r, "Clear Out ", "Everything Must Go: ", "Moving Day for ") + victim.name;
                tale = "The storehouse of " + who + " is full to the roof, and the alarm calls help within a minute. So take a minute.";
                done = word(r, "They even left the door open for you. No? Well, it is open now.", "We'll sell it back to them next week.", "Did you have to take the doormat?");
                steps = w -> w.knights(few, "Beat the guards at the storehouse").crates("Grab the goods before help comes");
            }
            case RIVALS -> {
                title = word(r, "Bad Neighbours", "This Town Is Ours", "Rob the Robbers", "Two Gangs, One Loot");
                tale = "Another gang took " + what + " from " + who + " a day before we could. They sit in " + hideout + " and laugh about us.";
                done = word(r, "Who is laughing now? Me. I am laughing.", "They sent flowers. With a knife in them.", "That street is ours again.") + " " + loot.said;
                steps = w -> w.crooks(many, "Beat the rival gang").vault("Open their stash");
            }
            case HERO -> {
                title = word(r, "Humble the ", "Bad Day for the ", "No More Autographs, ") + hero;
                tale = "The " + hero + " has stopped three of our jobs this month and " + word(r, "waves at the crowd every time", "sells dolls of themselves", "gave a speech about friendship", "winked at me") + ". Beat them in front of everyone.";
                done = word(r, "The crowd went very quiet. Lovely.", "The dolls are half price now.", "They will think twice. At last, they will think once.");
                steps = w -> w.knights(few, "Beat the knights around the hero").mage(foe, hero, false);
            }
            case SABOTAGE -> {
                title = word(r, "Something Wrong with ", "An Accident at ", "Lights Out for ") + victim.name;
                tale = cap(who) + " " + victim.why + ". Take the plans of the building first, then take the building apart.";
                done = word(r, "They blame the weather.", "I could hear it from here!", "The insurance won't pay. I asked.");
                steps = w -> w.steal("Take the plans unseen").crates("Take the place apart before help comes");
            }
            case AMBUSH -> {
                title = word(r, "Ambush on the Patrol", "The Patrol That Never Came Back", "Knights on the Wrong Road", "Lay a Trap for the Law");
                tale = "The same patrol of Rune Knights rides past " + hideout + " every evening and arrests whoever we send. This evening is different.";
                done = word(r, "They'll take the other road from now on.", "One of the horses followed you home.", "Quiet evenings again. I shall take up knitting.");
                steps = w -> w.knights(many, "Beat the first half of the patrol").knights(few, "Beat the riders who come to help");
            }
            case SWITCH -> {
                title = word(r, "Fake ", "Real, More or Less: ", "Swap the ") + loot.name;
                tale = "I made a copy of " + what + " that is better than the real one. Open the case of " + who + ", swap them, and bring me the other.";
                done = word(r, "Which one is the fake? I've forgotten.", "They polish my copy every day. I'm touched.", "Nobody will notice for a hundred years.");
                steps = w -> w.vault("Open the case and swap " + what).smuggle(loot.name, loot.item);
            }
            case SWINDLE -> {
                title = word(r, "The Bill for ", "Unpaid Debts of ", "Last Reminder for ") + victim.name;
                tale = cap(who) + " borrowed money from us and " + victim.why + ". No more letters. This time we collect.";
                done = word(r, "Paid in full, with interest, and a lamp.", "See? Everybody can pay when they are asked nicely by you.", "I have framed their face.");
                steps = w -> w.knights(few, "Beat the bodyguards").crates("Take what they owe, and a little more");
            }
            case MONSTER -> {
                var f = QuestGen.BEASTS.get(beast);
                String beastName = word(r, "Prize ", "Guard ", "Circus ", "Hungry ") + f.mob().substring(f.mob().indexOf(':') + 1).replace('_', ' ');
                title = word(r, "Never Feed the Guard", "It Bites", "The Pet of ") ;
                if (title.endsWith(" ")) title += victim.name;
                tale = cap(who) + " trusts no guards, only a beast that hasn't eaten since Tuesday. It sleeps on top of " + what + ".";
                done = word(r, "You smell of beast. Payment is on the table, stay over there.", "Did you bring its collar? I'd have liked the collar.", "Good. I was running out of burglars.") + " " + loot.said;
                steps = w -> w.steal("Take the keeper's keys unseen").giant(beast, cap(beastName), "8A4AC0");
            }
            default -> {
                title = word(r, "A Score to Settle", "The Law Has a Name", "Break the Badge", "One Knight Too Many");
                tale = "The " + officer + " has put twelve of our friends behind bars and is coming for you next. Go and save them the walk.";
                done = word(r, "They'll write reports with the other hand now.", "I sent a get-well card. Unsigned.", "Twelve friends say thank you.");
                steps = w -> w.knights(few, "Beat the squad").captain(officer, false);
            }
        }
        if (!place.isEmpty()) tale += " You'll find it all in " + place + ".";
        int twist = r.nextInt(8);
        if (tier == 2) tale += " And be ready: the " + boss + " is after you.";
        else if (twist == 0) tale += " Somebody talked, so expect knights on the way out.";
        else if (twist == 1) tale += " A thief from another guild wants the same thing.";
        else if (twist == 2) tale += " Old rivals of ours have been seen near by.";
        String to = land;
        Steps middle = steps;
        return new Tale(title, client, tale, done, w -> {
            if (!to.isEmpty()) w.travel(to);
            middle.add(w);
            if (tier == 2) w.captain(boss, true);
            else if (twist == 0) w.knights(few, "Beat the knights who wait outside");
            else if (twist == 1) w.mage(foe, "Rival Thief", false);
            else if (twist == 2) w.crooks(few, "Beat the old rivals");
        });
    }

    private static String cap(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
