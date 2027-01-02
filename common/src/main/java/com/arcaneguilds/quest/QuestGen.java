package com.arcaneguilds.quest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * The endless requests on the quest boards (Evan, Dec 24 2026: "never ending adventure, fighting and fun", going up "randomly
 * not just 6pm"). There are {@link #SLOTS} places for them, three for each rating band. In each place a new request goes up
 * once in every {@link #PERIOD} minutes, at a random minute, and takes the old one down. So somewhere on the board something
 * changes every ten minutes or so, and nobody can say when or what.
 *
 * <p>A request is worked out from its id alone ({@code n<slot>_<count>}). Every server start gives the same ones, and whoever
 * took one can finish it long after its note came down.
 *
 * <p>Titles are "&lt;Client&gt;'s Request: &lt;what it is about&gt;", the form Evan approved for the contracts of step 4.11.
 */
public final class QuestGen {
    private QuestGen() {}

    public static final String CHAPTER = "contracts";
    static final String CLERK = "job_board_clerk";

    /** The ratings requests are posted at (D, C, B, A, S, Prestige I to V). */
    static final int[] BANDS = {5, 52, 62, 75, 90, 150, 250, 350, 450, 560};
    /** Constants, so that it doesn't matter which class of the boards is loaded first. */
    static final int BAND_COUNT = 10, SLOTS = BAND_COUNT * 3, PERIOD = 240;
    /** One in this many is a rare one: a special reward, better pay, and the whole server hears of it. */
    static final int RARE = 14;
    /** One in this many is cursed ({@link CursedRequests}), never one for somebody new. */
    static final int CURSED = 12;
    /** S-rank quests: the places of {@link SRankQuests} after the other places. A new one every so many minutes, and how long it stays up. */
    static final int S_SLOTS = SRankQuests.PLACES, S_PERIOD = 60, S_UP = 30;

    /** Missions of the Magic Council: the places of {@link CouncilMissions} after those, each at its own time. */
    static final int COUNCIL = SLOTS + S_SLOTS;
    /** Jobs of dark guilds: the places of {@link DarkJobs} after those. Each comes at its own time, the S-rank ones with the other S-rank quests. */
    static final int DARK = COUNCIL + CouncilMissions.PLACES, DARK_S = DARK + DarkJobs.PLACES;
    /** The Council's S-rank missions, with the other S-rank quests. */
    static final int COUNCIL_S = DARK + DarkJobs.ALL, ALL = COUNCIL_S + SRankQuests.PLACES;

    static final List<String> CLIENTS = List.of("Rosehaven Baker", "Saltmere Fisher", "Playhouse Row Theatre Owner",
            "Greenhollow Farmer", "Rune Knight Clerk", "Travelling Merchant", "Snowbell Innkeeper", "Timberkeep Blacksmith",
            "Kingsbloom Jeweller", "Lanternspring Bathhouse Keeper", "Copperlane Trader", "Teahill Innkeeper", "Magic Council Archivist", "Lacrima Miner",
            "Frostspine Mountain Guide", "Railford Stationmaster", "Retired Treasure Hunter", "Lost Cartographer", "Weekly Magazine Reporter", "Nervous Nobleman");

    // ---- when ----

    static long now() {
        return System.currentTimeMillis() / 60_000;
    }

    private static Random random(int slot, long count, int salt) {
        long s = slot * 0x9E3779B97F4A7C15L ^ count * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        s = (s ^ s >>> 31) * 0xBF58476D1CE4E5B9L;
        return new Random(s ^ s >>> 29);
    }

    /** The minute (since 1970) a place's request number {@code count} goes up. */
    static long posted(int slot, long count) {
        if (slot >= COUNCIL && slot < DARK_S) return count * CouncilMissions.PERIOD + random(slot, count, 1).nextInt(CouncilMissions.PERIOD);
        return slot < SLOTS ? count * PERIOD + random(slot, count, 1).nextInt(PERIOD)
                : count * S_PERIOD + random(SLOTS, count, 1).nextInt(S_PERIOD);              // every tier at the same time
    }

    /** The number of the request that is up in a place at a minute. */
    static long current(int slot, long minute) {
        long n = Math.floorDiv(minute, slot < SLOTS ? PERIOD : slot < COUNCIL || slot >= DARK_S ? S_PERIOD : CouncilMissions.PERIOD);
        return posted(slot, n) <= minute ? n : n - 1;
    }

    /** How many more minutes an S-rank quest hangs on the board; 0 or less when it has come down. Others hang until the next one. */
    static long left(long minute) {
        return posted(SLOTS, current(SLOTS, minute)) + S_UP - minute;
    }

    /** The tier of an S-rank quest by its full id, or -1 for every other quest. */
    static int sRank(String id) {
        long[] at = parse(id);
        if (at == null || at[0] < SLOTS || at[0] >= COUNCIL && at[0] < DARK_S) return -1;
        return SRankQuests.tierOf((int) at[0] - (at[0] < COUNCIL ? SLOTS : at[0] < COUNCIL_S ? DARK_S : COUNCIL_S));
    }

    /** The place of a Magic Council mission by its full id, or -1 for every other quest. */
    static int council(String id) {
        long[] at = parse(id);
        if (at != null && at[0] >= COUNCIL_S) return CouncilMissions.PLACES + (int) at[0] - COUNCIL_S;
        return at == null || at[0] < COUNCIL || at[0] >= DARK ? -1 : (int) at[0] - COUNCIL;
    }

    /** The place of a dark guild's job by its full id, or -1 for every other quest. */
    static int dark(String id) {
        long[] at = parse(id);
        return at == null || at[0] < DARK || at[0] >= COUNCIL_S ? -1 : (int) at[0] - DARK;
    }

    /** Whether a quest is a rare request, by its full id. */
    static boolean rare(String id) {
        long[] at = parse(id);
        return at != null && rare((int) at[0], at[1]);
    }

    /** Whether a mage of this rating is shown a quest: everything but the S-rank quests that aren't theirs, the Council's missions and dark jobs. */
    static boolean shown(String id, int rating) {
        return council(id) < 0 && dark(id) < 0 && (sRank(id) < 0 || parse(id)[0] - SLOTS == SRankQuests.place(rating));
    }

    /** Whether a mage of this rating may take a quest: S-rank quests are for S-Class mages, up to the tier they have reached. */
    static boolean allowed(String id, int rating) {
        return sRank(id) <= SRankQuests.tier(rating);
    }

    /** Changes whenever a request goes up, and when an S-rank quest comes down. */
    static long state(long minute) {
        long s = left(minute) > 0 ? current(SLOTS, minute) : 0;
        for (int i = 0; i < SLOTS; i++) s = s * 31 + current(i, minute);
        for (int i = COUNCIL; i < DARK_S; i++) s = s * 31 + current(i, minute);
        return s;
    }

    static String id(int slot, long count) {
        return "n" + slot + "_" + count;
    }

    /** The request with a full id ({@code contracts/n3_123}) if it has been up by now, or null. */
    static @Nullable JsonObject byId(String id) {
        long[] at = parse(id);
        return at == null || at[1] < 0 || at[1] > current((int) at[0], now()) ? null : make((int) at[0], at[1]);
    }

    private static long @Nullable [] parse(String id) {
        var m = java.util.regex.Pattern.compile(CHAPTER + "/n(\\d{1,3})_(\\d{1,12})").matcher(id);
        return m.matches() && Integer.parseInt(m.group(1)) < ALL ? new long[]{Long.parseLong(m.group(1)), Long.parseLong(m.group(2))} : null;
    }

    /** Whether the records can forget a finished request: nobody can take it again. Those from before the endless ones count too. */
    static boolean old(String id) {
        if (!id.startsWith(CHAPTER + "/")) return false;
        long[] at = parse(id);
        return at == null || at[1] < current((int) at[0], now()) - 1;
    }

    static boolean rare(int slot, long count) {
        if (slot >= SLOTS && (slot < COUNCIL || slot >= DARK_S || slot >= DARK && DarkJobs.tierOf(slot - DARK) == DarkJobs.REDEMPTION)) return false;
        return random(slot, count, 3).nextInt(RARE) == 0;
    }

    /** Whether a quest is a cursed request, by its full id. */
    static boolean cursed(String id) {
        long[] at = parse(id);
        return at != null && cursed((int) at[0], at[1]);
    }

    /** Drawn apart from the rest of a request, so what it asks for is the same with and without the curse. */
    private static boolean cursed(int slot, long count) {
        return slot < SLOTS && slot % BANDS.length > 0 && !rare(slot, count) && random(slot, count, 4).nextInt(CURSED) == 0;
    }

    /** The requests that are up at a minute as a chapter file, ready for {@link QuestCatalog#build}. */
    public static JsonObject chapter(long minute) {
        var c = new JsonObject();
        c.addProperty("title", "Fresh Requests");
        c.addProperty("kind", "daily");
        c.addProperty("order", 0);
        c.addProperty("rating", 1);
        c.addProperty("summary", "New requests go up at any time of the day, for new mages up to Prestige V. Pick one near your power rating before it comes down.");
        var quests = new JsonArray();
        for (int i = 0; i < SLOTS; i++) quests.add(request(i, current(i, minute)));
        if (left(minute) > 0) for (int i = SLOTS; i < COUNCIL; i++) quests.add(make(i, current(i, minute)));
        for (int i = COUNCIL; i < (left(minute) > 0 ? ALL : DARK_S); i++) quests.add(make(i, current(i, minute)));
        c.add("quests", quests);
        return c;
    }

    private static JsonObject make(int slot, long count) {
        if (slot < SLOTS) return request(slot, count);
        int place = slot - (slot < COUNCIL ? SLOTS : slot < DARK ? COUNCIL : slot < COUNCIL_S ? DARK : COUNCIL_S - CouncilMissions.PLACES);
        var q = slot < COUNCIL ? SRankQuests.request(random(SLOTS + SRankQuests.tierOf(place), count, 2), place, count)
                : slot < DARK || slot >= COUNCIL_S ? CouncilMissions.request(random(slot, count, 2), place, count, rare(slot, count))
                : DarkJobs.request(random(slot, count, 2), place, count, rare(slot, count));
        q.addProperty("id", id(slot, count));
        q.addProperty("x", 0);
        q.addProperty("y", SLOTS / BANDS.length);
        return q;
    }

    // ---- who ----

    /** A kind of foe: its body, its looks for the story's bodies, what several are called, and how it fights as a chief. */
    record Foe(String mob, String look, String extra, String many, String style, double size) {
        static Foe of(String mob, String many, double size) {
            return new Foe("arcaneguilds:" + mob, "", "", many, "", size);
        }

        static Foe mage(String look, String extra, String many, String style) {
            return new Foe("arcaneguilds:story_mage", look, extra, many, style, 1);
        }
    }

    /** Beasts, weakest first; {@code size} is how big their chief is. */
    static final List<Foe> BEASTS = List.of(Foe.of("goblin", "Goblins", 2), Foe.of("rollidillo", "Rollidillos", 1.8), Foe.of("harpy", "Harpies", 1.8),
            Foe.of("vulcan", "Vulcans", 1.6), Foe.of("doscadon", "Doscadons", 1.35), Foe.of("weretiger", "Weretigers", 1.7),
            Foe.of("golem", "Golems", 1.6), Foe.of("sand_beast", "Sand Beasts", 1.5), Foe.of("wyvern", "Wyverns", 1.5),
            Foe.of("dire_wolf", "Dire Wolves", 2), Foe.of("giant_scorpion", "Giant Scorpions", 1.7), Foe.of("horned_toad", "Horned Toads", 1.8), Foe.of("reef_crab", "Reef Crabs", 1.7),
            Foe.of("mandragora", "Mandragoras", 1.8), Foe.of("iron_boar", "Iron Boars", 1.7), Foe.of("crystal_beetle", "Crystal Beetles", 1.6), Foe.of("ogre", "Ogres", 1.4),
            // Not the Rune Sentry, which never leaves its place, and not the peaceful ones.
            Foe.of("powder_imp", "Powder Imps", 1.8), Foe.of("mana_leech", "Mana Leeches", 2.2), Foe.of("bone_piper", "Bone Pipers", 1.5), Foe.of("cinder_wraith", "Cinder Wraiths", 1.6),
            Foe.of("prism_spinner", "Prism Spinners", 1.6), Foe.of("veil_strider", "Veil Striders", 1.4), Foe.of("hollow_mail", "Hollow Mails", 1.4), Foe.of("dust_djinn", "Dust Djinns", 1.5),
            Foe.of("lantern_lurker", "Lantern Lurkers", 1.5));
    /** Dark guilds and other crooks. */
    static final List<Foe> CROOKS = List.of(Foe.of("bandit", "Bandits", 1.3), Foe.mage("eisenwald_grunt", "sword", "Eisenwald Thugs", "wind_mail"),
            Foe.mage("cult_raider", "axe", "Naked Mummy Thieves", "brawler"), Foe.mage("ogre_collector", "", "Debt Collectors", "brawler"),
            Foe.mage("phantom_raider", "shoulder", "Phantom Raiders", "water"), Foe.mage("moon_drip_cultist", "hood", "Moon Cultists", "ice"),
            Foe.mage("shade_soldier", "hood", "Shade Soldiers", "shades"), Foe.mage("tower_warden", "shoulder", "Tower Slavers", "lightning"),
            Foe.of("dark_mage", "Dark Mages", 1.2), Foe.mage("cube_soldier", "horns", "Demon Soldiers", "dark_demon"));

    /** A mage who fights alone. */
    record Rival(String name, String look, String extra, String style, String tint) {}

    static final List<Rival> RIVALS = List.of(new Rival("Wandering Fire Mage", "fire_element_mage", "cape", "fire", "FF6A2A"),
            new Rival("Wandering Ice Mage", "rival_ice_mage", "cape", "ice", "9FE0FF"), new Rival("Masked Wind Mage", "wind_element_mage", "hood,cape", "wind", "9AF0C0"),
            new Rival("Tide Mage", "water_element_mage", "cape,staff", "water", "5AA8F0"), new Rival("Earthbreaker", "earth_element_mage", "shoulder,hammer", "earth", "B08850"),
            new Rival("Travelling Swordmaster", "blade_assassin", "cape,sword", "sword", "D8E0E8"), new Rival("Ribbon Dancer", "ribbon_mage", "cape", "ribbons", "F07AB0"),
            new Rival("Shadow Stalker", "eisenwald_shadow_mage", "hood,cape", "shades", "7A4AA0"), new Rival("Sharpshooter", "treasure_sniper", "hat,cape", "sniper", "E0B050"),
            new Rival("Rune Trickster", "green_rune_trickster", "cape,sword", "runes", "6AE08A"), new Rival("Beast Tamer", "southern_wolf", "shoulder", "wolves", "A08870"),
            new Rival("Arena Champion", "tiger_champion", "crown,cape", "brawler", "F0A030"), new Rival("Time Thief", "masked_time_mage", "hood,cape", "time", "B090F0"),
            new Rival("Poison Alchemist", "venom_serpent_rider", "hood,staff", "poison", "9AD040"));

    /** The outer provinces, as a request names them. */
    static final String[][] LANDS = {{"hakobe_snowfields", "the Frostspine Snowfields"}, {"lacrima_vale", "the Aetherglass Vale"}, {"ashen_wastes", "the Ashen Wastes"},
            {"desierto", "the Glasswind sands"}, {"clover_canyonlands", "the Greenhollow Canyons"}, {"clover_hills", "the Greenhollow Hills"},
            {"tenrou_jungle", "the Elderleaf Jungle"}, {"crocus_fields", "the Kingsbloom Fields"}, {"oshibana_woods", "the Railford Woods"},
            {"worth_woodsea", "the Deepwood"}, {"east_forest", "the Eastern Pines"}, {"moonlit_glade", "the Moonlit Glade"}};

    static final String[][] GOODS = {{"minecraft:wheat", "16"}, {"minecraft:cod", "8"}, {"minecraft:oak_log", "24"}, {"minecraft:leather", "8"},
            {"minecraft:honey_bottle", "4"}, {"minecraft:iron_ingot", "8"}, {"minecraft:gold_ingot", "6"}, {"minecraft:amethyst_shard", "12"},
            {"minecraft:glow_berries", "12"}, {"minecraft:blaze_rod", "4"}, {"minecraft:ender_pearl", "4"}, {"minecraft:diamond", "2"}};

    static final List<String> BEAST_NAMES = List.of("Old Scarface", "The Night Howler", "Stonehide", "Bramblejaw", "The Hungry One", "Gravelgut", "Stormhorn", "The Pale Terror",
            "Mudfang", "The Orchard Fiend", "Rusttooth", "The Bridge Breaker");
    static final List<String> LOOT = List.of("the harvest festival's prize cake", "a crate of fire lacrimas", "a wedding ring", "the guild's best barrel", "a wagon of silk",
            "a singing lacrima", "the only key to the town vault", "a bundle of love letters", "a prize-winning pumpkin", "a sealed Council report");

    // ---- what ----

    enum Job {
        HUNT, GIANT, NEST, BANDITS, HEIST, AMBUSH, RESCUE, DUEL, GAUNTLET, TOURNAMENT, EXPEDITION, SURVEY, RUINS, DUNGEON, TREASURE, DEEP, PEAK, NIGHT_WATCH, SUPPLIES, FEAST,
        TWO_FRONTS, IMPOSTOR, MIGRATION, CARAVAN, CURSE, SPELLS;

        /** Whether it suits a mage in their first days, who can't go far yet. */
        boolean gentle() {
            return this != EXPEDITION && this != DUNGEON && this != DEEP && this != PEAK && this != GAUNTLET && this != MIGRATION;
        }
    }

    enum Twist { NONE, CHIEF, RIVAL, THIEF, PURSE }

    /** One request while it is put together. */
    private static final class Make {
        final Random r;
        final int band;
        final JsonArray tasks = new JsonArray();
        String title = "", tale = "", done = "";

        Make(Random r, int band) {
            this.r = r;
            this.band = band;
        }

        <T> T any(List<T> of) {
            return of.get(r.nextInt(of.size()));
        }

        /** One that suits the band: from its own part of a list that runs from weak to strong, or a little either side. */
        <T> T fit(List<T> of) {
            double middle = band / (double) (BANDS.length - 1) * (of.size() - 1);
            return of.get(Math.clamp(Math.round(middle + (r.nextDouble() - .5) * 5), 0, of.size() - 1));
        }

        String word(String... of) {
            return of[r.nextInt(of.length)];
        }

        void say(String title, String tale, String done) {
            this.title = title;
            this.tale = tale;
            this.done = done;
        }

        JsonObject fight(Foe f, int count, String text) {
            var t = task("defeat", f.mob, count, text.isEmpty() ? "Defeat " + count + " " + f.many : text, one(f), "");
            look(t, f.look, f.extra);
            tasks.add(t);
            return t;
        }

        /** A bigger and stronger one of a kind, with a name. */
        void chief(Foe f, String name, boolean boss) {
            var t = task("defeat", f.mob, 1, "Defeat " + (name.startsWith("The ") ? "the " + name.substring(4) : name), name, word("C02F2F", "E08A2A", "8A4AC0", "3AA0D0", "D0B030"));
            look(t, f.look, f.extra.isEmpty() || f.extra.contains("cape") || !f.mob.endsWith("mage") ? f.extra : f.extra + ",cape");
            if (!f.style.isEmpty()) t.addProperty("style", f.style);
            t.addProperty("role", boss ? "boss" : "miniboss");
            t.addProperty("scale", Math.round((1 + (f.size - 1) * (boss ? 1 : .6) + (f.size == 1 ? boss ? .35 : .15 : 0)) * 100) / 100.);
            tasks.add(t);
        }

        void rival(Rival v, String text) {
            var t = task("defeat", "arcaneguilds:story_mage", 1, text.isEmpty() ? "Defeat the " + v.name : text, v.name, v.tint);
            look(t, v.look, v.extra);
            t.addProperty("style", v.style);
            t.addProperty("role", "miniboss");
            tasks.add(t);
        }

        void scene(String kind, int count, String text, String look) {
            var t = task("scene", kind, count, text, "", "");
            look(t, look, "");
            tasks.add(t);
        }

        void find(String what, int count, String text) {
            tasks.add(task("find", what, count, text, "", ""));
        }

        /** Off to a province for the strong, or just some way out for those who have only begun. */
        String travel() {
            if (band == 0) {
                find("far:700", 1, "Go out past the farms, 700 blocks from the city");
                return "the country outside the city";
            }
            var land = LANDS[r.nextInt(LANDS.length)];
            find("land:" + land[0], 1, "Travel to " + land[1]);
            return land[1];
        }

        int some(int least) {
            return least + Math.min(4, band / 2) + r.nextInt(3);
        }
    }

    static void look(JsonObject t, String look, String extra) {
        if (!look.isEmpty()) t.addProperty("look", look);
        if (!extra.isEmpty()) t.addProperty("extra", extra);
    }

    /** What one of them is called. */
    static String one(Foe f) {
        String s = f.many;
        return s.endsWith("Thieves") ? s.replace("Thieves", "Thief") : s.endsWith("Wolves") ? s.replace("Wolves", "Wolf") : s.endsWith("ies") ? s.substring(0, s.length() - 3) + "y" : s.substring(0, s.length() - 1);
    }

    static JsonObject request(int slot, long count) {
        int band = slot % BANDS.length;
        var r = random(slot, count, 2);
        var m = new Make(r, band);
        String client = CLIENTS.get(r.nextInt(CLIENTS.size()));
        if (r.nextInt(3) == 0) {                                              // one in three is a written story, the others are made up from scratch and never end
            var tale = GuildTales.from(count * SLOTS + slot, band);
            client = tale.client();
            m.say(tale.title(), tale.tale(), tale.done());
            var work = new SceneWork(r, band);
            tale.steps().add(work);
            m.tasks.addAll(work.tasks);
        } else {
            Job job;
            do job = Job.values()[r.nextInt(Job.values().length)];
            while (band == 0 && !job.gentle());
            fill(m, job, client);
        }

        boolean rare = rare(slot, count), fights = false;
        for (var t : m.tasks) fights |= t.getAsJsonObject().has("role");
        var twist = r.nextInt(3) > 0 ? Twist.NONE : Twist.values()[1 + r.nextInt(Twist.values().length - 1)];
        if (fights && (twist == Twist.CHIEF || twist == Twist.RIVAL)) twist = Twist.PURSE;       // one big fight is enough
        double bonus = 1;
        switch (twist) {
            case CHIEF -> {
                m.chief(m.fit(BEASTS), m.any(BEAST_NAMES), false);
                m.tale += " Careful: something big has been following whoever takes this job.";
            }
            case RIVAL -> {
                m.rival(m.any(RIVALS), "");
                m.tale += " A mage from another guild wants this job too, and won't ask nicely.";
            }
            case THIEF -> {
                m.fight(m.fit(CROOKS), m.some(2), "Fend off the thieves on the way back");
                m.tale += " Word has got round, so expect thieves on the way back.";
            }
            case PURSE -> {
                bonus = 1.25;
                m.tale += " The client is in a hurry and pays a quarter more.";
            }
            default -> {}
        }
        if (rare) bonus = 1.6;
        boolean cursed = cursed(slot, count);
        if (cursed) bonus = Math.max(bonus, CursedRequests.PAY);
        if (!fight(m.tasks)) {                                                // a guild's work is dangerous work: something always gets in the way
            if (r.nextBoolean()) {
                m.fight(m.fit(CROOKS), m.some(3), "Fight off those who don't want this done");
                m.tale += " Somebody doesn't want this done, so come ready to fight.";
            } else {
                m.fight(m.fit(BEASTS), m.some(3), "Beat the beasts that come for you");
                m.tale += " The last one who tried was chased off by beasts.";
            }
        }

        if (cursed) m.tale += CursedRequests.WARNING;

        // A step on the way with the clerk, where talking is part of the story, was put in by the job itself.
        int rating = band == 0 ? 3 + r.nextInt(12) : Math.min(QuestRating.MAX, (int) Math.round(BANDS[band] * (.94 + r.nextDouble() * .12)));
        var q = new JsonObject();
        q.addProperty("id", id(slot, count));
        q.addProperty("title", client + "'s Request: " + m.title);
        q.addProperty("giver", CLERK);
        q.addProperty("turn_in", CLERK);
        q.addProperty("rating", rating);
        q.addProperty("x", band);
        q.addProperty("y", slot / BANDS.length);
        q.addProperty("size", rare || fights ? 2 : 1);
        q.addProperty("summary", (rare ? "RARE REQUEST. " : cursed ? "CURSED REQUEST. " : "") + m.tale);
        q.addProperty("start", m.tale);
        q.addProperty("done", m.done);
        q.add("tasks", m.tasks);
        var work = new ArrayList<Double>();
        for (var e : m.tasks) {
            var t = e.getAsJsonObject();
            work.add(QuestPay.effort(QuestCatalog.TaskType.of(t.get("type").getAsString()), QuestCatalog.Role.of(t.has("role") ? t.get("role").getAsString() : ""), t.get("count").getAsInt()));
        }
        var rewards = new JsonObject();
        rewards.addProperty("jewel", (int) Math.min(QuestRating.PAY_MAX, Math.round(QuestPay.jewel(rating, QuestPay.effort(work, 1)) * bonus / 500) * 500));
        if (rare) {
            if (r.nextBoolean()) rewards.addProperty("item_satchel", band < 3 ? "uncommon" : "rare");
            else {
                var map = new JsonObject();
                map.addProperty("id", "arcaneguilds:treasure_map");
                map.addProperty("count", 2);
                var items = new JsonArray();
                items.add(map);
                rewards.add("items", items);
            }
        }
        q.add("rewards", rewards);
        return q;
    }

    /** Whether any of these steps is a fight. */
    static boolean fight(JsonArray tasks) {
        for (var e : tasks) {
            var t = e.getAsJsonObject();
            String type = t.get("type").getAsString();
            if (type.equals("defeat") || type.equals("kill") || type.equals("scene") && QuestScenes.FIGHTS.contains(t.get("target").getAsString())) return true;
        }
        return false;
    }

    /** The story and the steps of one kind of job. */
    private static void fill(Make m, Job job, String client) {
        var r = m.r;
        var beast = m.fit(BEASTS);
        var crook = m.fit(CROOKS);
        var rival = m.any(RIVALS);
        String name = m.any(BEAST_NAMES), loot = m.any(LOOT), low = beast.many.toLowerCase(Locale.ROOT);
        switch (job) {
            case HUNT -> {
                m.say(m.word("Too Many ", "Trouble with ", "Chase Off the ") + beast.many, beast.many + " are "
                        + m.word("eating the supplies", "scaring off the customers", "sleeping on the road", "stealing the laundry", "chasing the mail carrier") + ". Thin them out.", "Quiet at last. Here is your pay.");
                m.fight(beast, m.some(5), "");
            }
            case GIANT -> {
                m.say("The Hunt for " + name, "Everyone laughed at the stories about " + name + ", until it ate a cart. Find it and bring it down.", name + " is gone? They'll sing about this one.");
                m.fight(beast, m.some(3), "Beat the smaller " + low + " to draw it out");
                m.chief(beast, name, true);
            }
            case NEST -> {
                var second = m.fit(BEASTS);
                m.say("The Nest", "Something is breeding out there. First came " + low + ", then worse. Clear out the whole nest before it reaches the farms.", "Not one left? The farms can breathe again.");
                m.fight(beast, m.some(4), "");
                m.fight(second, m.some(3), "");
                m.chief(second, "Nest Mother", false);
            }
            case BANDITS -> {
                m.say(m.word("Toll on the Road", "The Hideout", "Clean Up the Pass"), crook.many + " have set up camp and rob everyone who passes. Break up their camp.", "The road is open again.");
                m.fight(crook, m.some(4), "");
                m.chief(crook, one(crook) + " Captain", false);
            }
            case HEIST -> {
                m.say("Stolen!", "Someone made off with " + loot + ". The trail leads to " + crook.many + ". Get it back.", "You got back " + loot + "! Not a scratch on it. Well, almost.");
                m.travel();
                m.fight(crook, m.some(3), "Beat the thieves and take back what they stole");
            }
            case AMBUSH -> {
                m.say("Turn the Ambush Around", crook.many + " plan to jump the next traveller. Be the next traveller.", "I would have paid to see their faces.");
                m.fight(crook, m.some(3), "Walk into the ambush and win");
                m.fight(crook, m.some(3), "Beat their friends too");
            }
            case RESCUE -> {
                m.say(m.word("My Apprentice Is Missing", "Bring Them Home", "Held for Ransom"), "Somebody never came home, and " + crook.many + " were seen on the same road. Fight your way through and report back.", "They're home, thanks to you.");
                m.scene("rescue", 1, "Free the captive and bring them to the camp", "");
                m.rival(rival, "Defeat the " + rival.name + " who guards the captive");
            }
            case DUEL -> {
                m.say(m.word("A Challenge Letter", "Duel at Noon", "Pride and Magic"), "A " + rival.name + " has beaten everyone in town and calls guild mages soft. Teach some manners.", "Word of your duel is all over town.");
                m.rival(rival, "");
            }
            case GAUNTLET -> {
                m.say("The Gauntlet", "Three fighters have a bet that no guild mage can beat them all in a row. The " + client.toLowerCase(Locale.ROOT) + " bet on you.", "I'm rich! I mean, well fought!");
                m.rival(rival, "First fight: the " + rival.name);
                var next = m.any(RIVALS);
                m.rival(next, "Second fight: the " + next.name);
                next = m.any(RIVALS);
                m.rival(next, "Last fight: the " + next.name);
            }
            case TOURNAMENT -> {
                m.say("Backstreet Tournament", "There is a secret tournament with a very public prize. Win two rounds and the final.", "Champion! Don't tell the Council.");
                m.fight(crook, 2, "Win the first round");
                m.fight(crook, m.some(3), "Win the second round");
                m.rival(rival, "Win the final against the " + rival.name);
            }
            case EXPEDITION -> {
                m.say("Expedition", "", "What a trip! I'll draw it all on the new map.");
                String land = m.travel();
                m.tale = "An expedition to " + land + " lost its nerve half way. Finish it for them, and keep off whatever scared them.";
                m.fight(beast, m.some(4), "Drive back the " + low);
                if (r.nextBoolean()) m.find("ruin", 1, "Find a ruin and open its chest");
            }
            case SURVEY -> {
                m.say(m.word("Blank Spots on the Map", "Paint Me a Horizon", "Postcards from Brightmarch"), "The old maps are wrong. Go and look with your own eyes, and tell the clerk what is really there.", "So that's what it looks like out there!");
                m.travel();
                if (m.band > 0) m.travel();
            }
            case RUINS -> {
                m.say(m.word("Whispers in the Ruins", "The Forgotten Tower", "What the Old Mages Hid"), "Old ruins stand all over the wilds, and most were never searched. Find one and see what is in it.", "Real history! And a little dust.");
                m.find("ruin", 1, "Find a ruin in the wilds and open its chest");
                if (r.nextBoolean()) m.fight(crook, m.some(3), "Beat the grave robbers who followed you");
            }
            case DUNGEON -> {
                m.say("Down into the Dark", "A dungeon opened up in the wilds. Beat its keepers, open its chest, and come back alive, in that order.", "You came back! I owe somebody money.");
                m.find("dungeon", 1, "Open a chest in a dungeon of the wilds");
                m.fight(beast, m.some(3), "Defeat what followed you out");
            }
            case TREASURE -> {
                m.say(m.word("X Marks the Spot", "Grandfather's Map", "Half of It Is Yours"), "The " + client.toLowerCase(Locale.ROOT) + " has a treasure map and a bad back. Fetch it. You keep what you find.", "So it was real! Grandfather, forgive me.");
                m.find("treasure", 1, "Follow the treasure map to the golden light");
            }
            case DEEP -> {
                m.say("Voices from Below", "Miners hear knocking from far below the last tunnel. Climb down and deal with it.", "The knocking stopped. So did my headache.");
                m.find("deep", 1, "Go down into the Abandoned Lacrima Mine, or below height -20 in the wilds");
                m.fight(beast, m.some(4), "Silence the " + low);
            }
            case PEAK -> {
                m.say("On Top of the World", "The signal lacrima on the heights went dark. Climb up, and clear out whatever put it out.", "I can see the light from here!");
                m.find("peak", 1, "Climb a mountain above height 90");
                m.fight(BEASTS.get(r.nextBoolean() ? 2 : 8), m.some(2), "Clear the summit");
            }
            case NIGHT_WATCH -> {
                m.say("The Night Watch", "Things move in the dark outside the walls. Keep watch out there for one night, or most of one.", "The sun is up and so are we. Well done.");
                m.find("night", 120, "Keep watch outside at night");
                m.scene("horde", 3, "Hold your post for 3 waves", beast.mob.substring("arcaneguilds:".length()));
            }
            case SUPPLIES -> {
                String[] good = m.fit(List.of(GOODS)), more = m.fit(List.of(GOODS));
                m.say("Empty Shelves", "Three deliveries never arrived. Bring what is missing before the customers riot.", "You saved the shop!");
                collect(m, good);
                if (!more[0].equals(good[0])) collect(m, more);
            }
            case FEAST -> {
                String[] dish = GOODS[new int[]{0, 1, 4, 8}[r.nextInt(4)]];
                m.say(m.word("The Great Guild Feast", "Eating Contest", "A Cake for Three Hundred"), "A hundred hungry mages arrive tonight and the kitchen is empty. The " + low + " smelled it as well.", "Take a seat, there's a plate with your name on it.");
                collect(m, dish);
                m.fight(beast, m.some(3), "Keep the " + low + " off the food");
            }
            case TWO_FRONTS -> {
                m.say("Caught in the Middle", crook.many + " and " + low + " fight over the same valley, and the village is in between. Beat both.", "Peace, finally. Who won? You did.");
                m.fight(crook, m.some(3), "");
                m.fight(beast, m.some(3), "");
            }
            case IMPOSTOR -> {
                m.say("The Impostor", "Somebody runs around in a borrowed cloak, says they are a famous guild mage, and never pays the bill. Find the fake and their fan club.", "The real one sends their thanks.");
                m.fight(crook, m.some(3), "Get past the impostor's fan club");
                m.rival(new Rival("Famous Mage Impostor", rival.look, "hat,cape", rival.style, rival.tint), "Unmask the impostor");
            }
            case MIGRATION -> {
                m.say("The Great Migration", "", "A whole herd! I'd have run the other way.");
                String land = m.travel();
                m.tale = "A herd is on the move through " + land + ", and a town lies right in its way. Turn it around.";
                m.scene("horde", 3, "Turn back 3 waves of " + low, beast.mob.substring("arcaneguilds:".length()));
                m.chief(beast, "Herd Leader", false);
            }
            case CARAVAN -> {
                m.say(m.word("Guard the Caravan", "The Night Coach", "Precious Cargo"), "The caravan carries " + loot + ". Three gangs know about it. Clear the way in front of it.", "Not a wheel lost. You're hired for life.");
                m.fight(CROOKS.getFirst(), m.some(3), "Beat the first gang");
                m.fight(crook, m.some(3), "Beat the second gang");
                m.scene("hold", 2, "Guard the camp for 2 waves", "");
            }
            case CURSE -> {
                m.say("The Cursed Lacrima", "Since a strange lacrima turned up, shadows walk at night and the milk goes sour. Break the curse.", "The milk is fresh again!");
                collect(m, new String[]{"minecraft:amethyst_shard", "" + (4 + m.band)});
                m.fight(CROOKS.get(6), m.some(3), "Beat the shadows the lacrima calls");
                m.chief(CROOKS.get(6), "The Curse Itself", true);
            }
            case SPELLS -> {
                m.say(m.word("Fireworks, Please", "A Show for the Children", "Magic for the Front Page"), "The town wants to see real magic. Give them a show, on something that hits back.", "They're still clapping!");
                m.tasks.add(task("hit", "any", 10 + 5 * Math.min(4, m.band), "", "", ""));
                m.fight(beast, m.some(3), "Finish the show with the " + low);
            }
        }
    }

    private static void collect(Make m, String[] good) {
        m.tasks.add(task("collect", good[0], Integer.parseInt(good[1]), "", "", ""));
    }

    static JsonObject task(String type, String target, int count, String text, String name, String tint) {
        var t = new JsonObject();
        t.addProperty("type", type);
        t.addProperty("target", target);
        t.addProperty("count", count);
        if (!text.isBlank()) t.addProperty("text", text);
        if (!name.isBlank()) t.addProperty("name", name);
        if (!tint.isBlank()) t.addProperty("tint", tint);
        return t;
    }
}
