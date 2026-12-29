package com.arcaneguilds.quest;

import com.arcaneguilds.magic.progress.MageRank;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Random;

/**
 * S-rank quests (Evan, Dec 24 2026): one goes up about once an hour, stays on the board for half an hour, and only
 * S-Class mages can take it. Mages of each prestige get one of their own, with its own story, foes and places: the
 * first tier is for an S-Class mage without a prestige, the others for Prestige I to V. {@link QuestGen} decides when
 * they go up; everything about what they are is here.
 */
final class SRankQuests {
    private SRankQuests() {}

    /** S-Class, then Prestige I to V. */
    static final int TIERS = 6;
    /**
     * A prestige starts again at level 1, much weaker than before, so its quests come in four strengths, for these
     * levels. S-Class only has the last one.
     */
    static final int[] LEVELS = {15, 40, 70, 95};
    /** One place on the board for every strength of every tier. */
    static final int PLACES = 1 + (TIERS - 1) * 4;
    private static final int[] JEWEL = {45_000, 46_000, 47_000, 48_000, 49_000, 50_000};
    /** How far over a mage's level the strength they are shown may be. */
    private static final int REACH = 15;

    static final List<String> CLIENTS = List.of("Magic Council", "Kingsbloom Castle", "Rune Knight Captain", "Mayor of Rosehaven", "Guild Masters' Assembly", "Archive of Kingsbloom");

    static int tierOf(int place) {
        return (place + LEVELS.length - 1) / LEVELS.length;
    }

    private static int step(int place) {
        return place == 0 ? LEVELS.length - 1 : (place - 1) % LEVELS.length;
    }

    static int rating(int place) {
        return QuestRating.of(tierOf(place), LEVELS[step(place)]);
    }

    /** The place whose S-rank quests a mage of this power rating is shown, or -1 for those who aren't S-Class yet. */
    static int place(int rating) {
        int tier = QuestRating.prestige(rating), level = QuestRating.level(rating);
        if (tier == 0) return level >= MageRank.S.minLevel ? 0 : -1;
        int step = 0;
        while (step + 1 < LEVELS.length && LEVELS[step + 1] <= level + REACH) step++;
        return 1 + (tier - 1) * LEVELS.length + step;
    }

    /** 0 for S-Class, 1 to 5 for the prestiges, -1 for everybody else. */
    static int tier(int rating) {
        int place = place(rating);
        return place < 0 ? -1 : tierOf(place);
    }

    /** One kind of S-rank quest: {@code beast} and {@code crook} are places in {@link QuestGen#BEASTS} and {@link QuestGen#CROOKS}. */
    private record Tale(String title, String land, String tale, String done, Steps steps) {}

    private interface Steps {
        void add(Work w);
    }

    /** The steps of a quest while it is put together. */
    private static final class Work {
        final JsonArray tasks = new JsonArray();
        final Random r;
        final int tier;

        Work(Random r, int tier) {
            this.r = r;
            this.tier = tier;
        }

        Work find(String what, int count, String text) {
            tasks.add(QuestGen.task("find", what, count, text, "", ""));
            return this;
        }

        Work beasts(int which, int count, String text) {
            return pack(QuestGen.BEASTS.get(which), count, text);
        }

        Work crooks(int which, int count, String text) {
            return pack(QuestGen.CROOKS.get(which), count, text);
        }

        private Work pack(QuestGen.Foe f, int count, String text) {
            int n = count + r.nextInt(3);
            var t = QuestGen.task("defeat", f.mob(), n, text, QuestGen.one(f), "");
            QuestGen.look(t, f.look(), f.extra());
            tasks.add(t);
            return this;
        }

        /** A giant beast with a name: the last fight, or on the way to it. */
        Work giant(int which, String name, String tint, boolean last) {
            var f = QuestGen.BEASTS.get(which);
            var t = chief(f.mob(), name, tint, last);
            t.addProperty("scale", Math.round(f.size() * (last ? 1.15 + .05 * tier : .9) * 100) / 100.);
            return this;
        }

        Work captain(int which, String name, String tint, boolean last) {
            var f = QuestGen.CROOKS.get(which);
            var t = chief(f.mob(), name, tint, last);
            QuestGen.look(t, f.look(), f.extra().isEmpty() || !f.mob().endsWith("story_mage") ? f.extra() : f.extra() + ",cape");
            if (!f.style().isEmpty()) t.addProperty("style", f.style());
            t.addProperty("scale", last ? 1.35 : 1.15);
            return this;
        }

        /** A mage who fights alone, from {@link QuestGen#RIVALS}. */
        Work mage(int which, String name, boolean last) {
            var v = QuestGen.RIVALS.get(which);
            var t = chief("arcaneguilds:story_mage", name, v.tint(), last);
            QuestGen.look(t, v.look(), v.extra());
            t.addProperty("style", v.style());
            if (last) t.addProperty("scale", 1.25);
            return this;
        }

        private JsonObject chief(String mob, String name, String tint, boolean last) {
            var t = QuestGen.task("defeat", mob, 1, "Defeat " + (name.startsWith("The ") ? "the " + name.substring(4) : name), name, tint);
            t.addProperty("role", last ? "boss" : "miniboss");
            tasks.add(t);
            return t;
        }
    }

    private static final String RED = "C02F2F", GOLD = "E0B030", BLUE = "3AA0D0", VIOLET = "8A4AC0", GREEN = "4FA85A", WHITE = "DDE6F0", BLACK = "3A3444";

    /** What each tier can be asked to do. */
    private static final List<List<Tale>> TALES = List.of(
            List.of(        // S-Class
                    new Tale("The White Terror", "hakobe_snowfields", "A white Vulcan the size of a house has shut every road over Frostspine. Two teams turned back. You won't.", "The passes are open, and the snow is quiet again.",
                            w -> w.beasts(3, 7, "Break through the Vulcan pack").giant(3, "The White Terror", WHITE, true)),
                    new Tale("The Slave Road", "crocus_fields", "Slavers are moving people through the Kingsbloom Fields at night, and somebody powerful protects them. Free everyone.", "Everyone is home. The Council won't forget this.",
                            w -> w.crooks(7, 6, "Beat the slavers guarding the wagons").mage(4, "Slave Road Enforcer", false).captain(7, "Master of the Slave Road", RED, true)),
                    new Tale("The Forest That Walks", "east_forest", "Whole farms vanish overnight at the edge of the Eastern Pines. Something down there is calling the beasts together.", "The trees are only trees again.",
                            w -> w.find("night", 60, "Watch the forest edge at night").beasts(4, 6, "Drive off the Doscadons").giant(5, "The Forest King", GREEN, true)),
                    new Tale("Steel Against Steel", "clover_hills", "Three duelists have beaten a whole guild in one evening. They wait in the Greenhollow Hills for someone worth their time.", "Three in a row! They want a rematch in ten years.",
                            w -> w.mage(5, "First Duelist", false).mage(8, "Second Duelist", false).mage(11, "Champion of the Three", true))),
            List.of(        // Prestige I
                    new Tale("The Rain That Won't Stop", "oshibana_woods", "It has rained on the Railford Woods for a month, and the rail line is under water. A mage stands in the middle of it, smiling.", "Sunshine! The trains run again.",
                            w -> w.crooks(4, 7, "Beat the raiders in the rain").mage(3, "Keeper of the Endless Rain", true)),
                    new Tale("Thunder on the Heights", "clover_canyonlands", "A flock of Wyverns nests above the canyons, and the biggest calls down storms. No airship dares to fly.", "Clear skies over the canyon. The captains are buying.",
                            w -> w.find("peak", 1, "Climb a mountain above height 90").beasts(8, 5, "Scatter the Wyverns").giant(8, "Storm Mother", BLUE, true)),
                    new Tale("The Moon Cult's Last Night", "moonlit_glade", "Cultists gather under the full moon to wake something in the ice. They are nearly done. Be earlier.", "The ice is whole and the cult is gone.",
                            w -> w.crooks(5, 8, "Break the circle of cultists").captain(5, "Moon Cult Priest", WHITE, false).giant(6, "Thing in the Ice", BLUE, true)),
                    new Tale("The Vault of Old Rosehaven", "worth_woodsea", "Thieves found a vault older than the guilds. It has guards of its own, and those don't tell thieves from heroes.", "Sealed again, and nobody will find the door twice.",
                            w -> w.find("dungeon", 1, "Open a chest in a dungeon of the wilds").crooks(1, 6, "Beat the vault thieves").giant(6, "Vault Guardian", GOLD, true))),
            List.of(        // Prestige II
                    new Tale("The Sand Emperor", "desierto", "Under the Glasswind Desert sleeps a beast that swallowed a caravan city. The sand has begun to move.", "The dunes lie still. The desert people sing your name.",
                            w -> w.beasts(7, 8, "Beat the Sand Beasts that woke first").giant(7, "The Sand Emperor", GOLD, true)),
                    new Tale("The Poisoned River", "tenrou_jungle", "A river in the jungle runs purple, and everything that drinks from it goes mad. Follow it to the one who did it.", "The water is clear. You still shouldn't drink it.",
                            w -> w.beasts(5, 7, "Stop the maddened Weretigers").mage(13, "Purple River Alchemist", true)),
                    new Tale("The Bell Below", "ashen_wastes", "Every night a bell rings deep under the Ashen Wastes, and every night one more town falls asleep. Silence it.", "Everybody woke up at once. The bakeries sold out by noon.",
                            w -> w.find("deep", 1, "Go down into the Abandoned Lacrima Mine, or below height -20 in the wilds").crooks(6, 8, "Fight through the shades").captain(6, "The Bell Ringer", VIOLET, true)),
                    new Tale("A Hundred Blades", "crocus_fields", "A sword school in the Kingsbloom Fields sold itself to a dark guild. Their hundred blades are for hire, and the capital is the target.", "A hundred blades, all in one pile. Well done.",
                            w -> w.crooks(8, 8, "Beat the school's dark students").mage(5, "Sword Instructor", false).mage(5, "Master of a Hundred Blades", true))),
            List.of(        // Prestige III
                    new Tale("The Guild With No Name", "worth_woodsea", "A dark guild without a name has wiped out three legal ones. The Council found its camp and asks for one more miracle.", "They have a name now: finished.",
                            w -> w.crooks(8, 9, "Storm the camp").mage(7, "Left Hand of the Guild", false).mage(9, "Right Hand of the Guild", false).captain(8, "Master of the Nameless Guild", BLACK, true)),
                    new Tale("The Glacier's Heart", "hakobe_snowfields", "Something frozen for four hundred years beats like a heart in the high ice, and the ice is melting.", "It sleeps again. Let's hope for four hundred more.",
                            w -> w.find("peak", 1, "Climb a mountain above height 90").mage(1, "Glacier Warden", false).giant(6, "The Glacier's Heart", BLUE, true)),
                    new Tale("The Stolen Hours", "lacrima_vale", "People in the Aetherglass Vale lose whole days and can't say where they went. A masked mage collects them in lacrimas.", "Everyone got their hours back. Some wish they hadn't.",
                            w -> w.find("ruin", 1, "Search a ruin in the wilds for the collector's trail").crooks(5, 7, "Beat the collector's followers").mage(12, "Collector of Hours", true)),
                    new Tale("The Night Parade", "moonlit_glade", "Once in a hundred years the monsters of Brightmarch march together. It is tonight, and the road leads through six villages.", "They will tell stories about you until the next parade.",
                            w -> w.find("night", 90, "Wait for the parade at night").beasts(5, 8, "Break the front of the parade").giant(4, "Parade Drummer", RED, false).giant(8, "Lord of the Night Parade", VIOLET, true))),
            List.of(        // Prestige IV
                    new Tale("War of Two Giants", "clover_canyonlands", "Two giants fight over the canyons, and every blow brings down a cliff. Stop the war, by beating both sides.", "Peace in the canyons. The maps need redrawing.",
                            w -> w.giant(6, "Giant of the East Cliff", GOLD, false).giant(3, "Giant of the West Cliff", GREEN, false).beasts(6, 8, "Beat what the war woke up").giant(6, "The Cliff That Walks", RED, true)),
                    new Tale("The Demon Regiment", "ashen_wastes", "A regiment of demon soldiers marches out of the ash with a commander who has never lost. The army needs a day. Give them one.", "A day? You gave them a whole victory.",
                            w -> w.crooks(9, 10, "Break the first line").crooks(9, 9, "Break the second line").mage(0, "Regiment Flamebearer", false).captain(9, "Commander of the Demon Regiment", RED, true)),
                    new Tale("The Drowned Lacrima", "tenrou_jungle", "A sunken lacrima makes the sea walk on land. Its keepers want the whole coast under water.", "The tide went out, and it stayed out.",
                            w -> w.crooks(4, 9, "Beat the lacrima's keepers").mage(3, "Voice of the Tide", false).mage(2, "Voice of the Storm", false).giant(4, "What the Sea Sent", BLUE, true)),
                    new Tale("The Mirror Master", "lacrima_vale", "Somebody copies the strongest mages of Brightmarch, one after the other. You are next on the list, so go and introduce yourself.", "So which one of you gets the reward?",
                            w -> w.mage(0, "Copied Fire Mage", false).mage(4, "Copied Earth Mage", false).mage(2, "Copied Wind Mage", false).mage(7, "The Mirror Master", true))),
            List.of(        // Prestige V
                    new Tale("The End of the Road", "ashen_wastes", "The Council burned every report about this one. What came back from the Ashen Wastes is the last page: send only the strongest.", "There will be no report this time either. Only thanks.",
                            w -> w.crooks(9, 10, "Break through the demons").giant(7, "First Gatekeeper", GOLD, false).giant(6, "Second Gatekeeper", BLUE, false).giant(8, "The Nameless Calamity", BLACK, true)),
                    new Tale("Five Dark Masters", "worth_woodsea", "The last masters of five dark guilds have made a pact. They meet once. Be there.", "Five masters, one evening. The dark guilds are leaderless.",
                            w -> w.mage(9, "Master of Runes", false).mage(13, "Master of Poison", false).mage(12, "Master of Hours", false).mage(7, "Master of Shadows", false).captain(8, "Master of the Pact", VIOLET, true)),
                    new Tale("The Sky Falls", "clover_hills", "The Wyverns of the whole continent follow one old giant, and it has turned towards the capital. There is no second line behind you.", "The capital never even knew. We do.",
                            w -> w.find("peak", 1, "Climb a mountain above height 90").beasts(8, 10, "Break the flock").giant(8, "Wing of the Old Giant", RED, false).giant(8, "The Old Giant of the Sky", WHITE, true)),
                    new Tale("The City Under the Sand", "desierto", "A buried city has opened its gates for one night, and its king is awake. Whatever he remembers, he is angry about it.", "The gates are shut. May he sleep better this time.",
                            w -> w.find("deep", 1, "Go down into the Abandoned Lacrima Mine, or below height -20 in the wilds").beasts(7, 9, "Beat the city's beasts").captain(5, "Royal Priest of the Sand", GOLD, false).giant(6, "The Buried King", GOLD, true))));

    /** How many different stories a tier has. */
    static int stories(int tier) {
        return TALES.get(tier).size();
    }

    /** Fills in one S-rank quest; {@link QuestGen} adds its id. {@code count} picks the story, so none comes twice in a row. */
    static JsonObject request(Random r, int place, long count) {
        int tier = tierOf(place);
        var tales = TALES.get(tier);
        var tale = tales.get(Math.floorMod(count, tales.size()));
        var work = new Work(r, tier);
        String where = "";
        for (var land : QuestGen.LANDS) if (land[0].equals(tale.land)) where = land[1];
        work.find("land:" + tale.land, 1, "Travel to " + where);
        tale.steps.add(work);
        var q = new JsonObject();
        q.addProperty("title", CLIENTS.get(r.nextInt(CLIENTS.size())) + "'s Request: " + tale.title);
        q.addProperty("giver", QuestGen.CLERK);
        q.addProperty("turn_in", QuestGen.CLERK);
        q.addProperty("rating", rating(place));
        q.addProperty("size", 3);
        q.addProperty("summary", "S-RANK QUEST. " + tale.tale);
        q.addProperty("start", tale.tale);
        q.addProperty("done", tale.done);
        q.add("tasks", work.tasks);
        q.add("rewards", rewards(place));
        return q;
    }

    /** Better with every prestige. Item satchels and scrolls always hold something of the magic of whoever gets them. */
    static JsonObject rewards(int place) {
        int tier = tierOf(place), step = step(place);
        var rewards = new JsonObject();
        rewards.addProperty("jewel", JEWEL[tier] - 1_000 * (LEVELS.length - 1 - step));
        rewards.addProperty("item_satchel", tier == 5 && step == LEVELS.length - 1 ? "legendary" : "epic");
        if (tier >= 4) rewards.addProperty("cache", rewards.get("item_satchel").getAsString());
        var scrolls = new JsonArray();
        for (int i = 0; i < (tier == 5 ? 2 : tier % 2 == 1 || tier == 4 ? 1 : 0); i++) scrolls.add("pool");
        if (!scrolls.isEmpty()) rewards.add("scrolls", scrolls);
        return rewards;
    }
}
