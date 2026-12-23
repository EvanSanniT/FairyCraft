package com.arcaneguilds.quest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Random;

/**
 * Step 4.11 (Evan, Dec 20: "always something new to do"): the daily contracts. Every UTC day the job board clerk
 * posts eight fresh contracts, one per rating band from a new D-rank mage to Prestige V, mixed from a client, a job
 * and sometimes a twist. The same day gives the same contracts on every server start (seeded by the day), and each
 * day's quests get new ids, so yesterday's half-done contract simply drops off.
 *
 * <p>Names approved by Evan (NAMES-4.11.md section 7): "&lt;Client&gt;'s Request: &lt;Job&gt;".
 */
public final class QuestGen {
    private QuestGen() {}

    public static final String CHAPTER = "contracts";
    static final String CLERK = "job_board_clerk";

    /** The rating each of the day's eight contracts is posted at (D, C, B, A, S, Prestige I, III, V). */
    static final int[] BANDS = {5, 52, 62, 75, 90, 150, 350, 560};

    static final List<String> CLIENTS = List.of("Magnolia Baker", "Hargeon Fisher", "Onibus Theatre Owner",
            "Clover Farmer", "Rune Knight Clerk", "Travelling Merchant", "Shirotsume Innkeeper", "Oak Town Blacksmith");

    enum Job {
        HUNT("Hunt"), ESCORT("Escort"), GATHER("Gather"), DEFEND("Defend the Village"), DUNGEON("Clear the Dungeon"),
        RESCUE("Rescue"), DELIVER("Deliver"), DUEL("Duel a Rogue Mage");

        final String label;

        Job(String label) {
            this.label = label;
        }
    }

    /** Twists the engine can enforce today (the approved list also has timed and night-only ones for later). */
    enum Twist {
        NONE(""), ELITE("An Elite Leads Them"), RIVAL("A Rival Mage Interferes"), LACRIMA("Stolen Lacrima");

        final String label;

        Twist(String label) {
            this.label = label;
        }
    }

    record Mage(String name, String tint) {}

    static final List<Mage> ROGUES = List.of(new Mage("Rogue Fire Mage", "FF6A2A"), new Mage("Rogue Ice Mage", "9FE0FF"),
            new Mage("Rogue Wind Mage", "9AF0C0"), new Mage("Rogue Earth Mage", "B08850"),
            new Mage("Rogue Lightning Mage", "FFF06A"), new Mage("Rogue Shadow Mage", "7A4AA0"));

    /** Monsters by band, weakest first; a band picks from its own slice and the one below. */
    static final String[] MONSTERS = {"minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:husk",
            "minecraft:stray", "minecraft:drowned", "minecraft:witch", "minecraft:blaze", "minecraft:wither_skeleton"};
    static final String[][] GOODS = {{"minecraft:wheat", "16"}, {"minecraft:oak_log", "24"}, {"minecraft:cod", "8"},
            {"minecraft:leather", "8"}, {"minecraft:iron_ingot", "8"}, {"minecraft:gold_ingot", "6"},
            {"minecraft:amethyst_shard", "12"}, {"minecraft:blaze_rod", "6"}, {"minecraft:ender_pearl", "4"},
            {"minecraft:diamond", "2"}};

    /** Today's contracts as a chapter file, ready for {@link QuestCatalog#build}. */
    public static JsonObject chapter(long day) {
        var c = new JsonObject();
        c.addProperty("title", "Today's Contracts");
        c.addProperty("kind", "daily");
        c.addProperty("order", 0);
        c.addProperty("rating", 1);
        c.addProperty("summary", "Fresh contracts every UTC day, from new mages to Prestige V. Pick one at your power rating.");
        var quests = new JsonArray();
        var rng = new Random(day * 0x9E3779B97F4A7C15L + 4_11L);
        for (int i = 0; i < BANDS.length; i++) quests.add(contract(day, i, BANDS[i], rng));
        c.add("quests", quests);
        return c;
    }

    static JsonObject contract(long day, int index, int rating, Random rng) {
        String client = CLIENTS.get(rng.nextInt(CLIENTS.size()));
        Job job = Job.values()[rng.nextInt(Job.values().length)];
        Twist twist = rng.nextInt(3) == 0 ? Twist.values()[1 + rng.nextInt(Twist.values().length - 1)] : Twist.NONE;
        if (twist == Twist.RIVAL && job == Job.DUEL) twist = Twist.ELITE;
        int tier = Math.min(MONSTERS.length - 1, index + rng.nextInt(2));
        String monster = MONSTERS[Math.max(0, tier - rng.nextInt(2))];
        var mage = ROGUES.get(rng.nextInt(ROGUES.size()));

        var q = new JsonObject();
        q.addProperty("id", "d" + day + "_" + index);
        q.addProperty("title", client + "'s Request: " + job.label);
        q.addProperty("giver", CLERK);
        q.addProperty("turn_in", CLERK);
        q.addProperty("rating", rating);
        q.addProperty("x", index % 4);
        q.addProperty("y", index / 4);
        q.addProperty("size", twist == Twist.NONE ? 1 : 2);
        var tasks = new JsonArray();
        int many = 6 + index + rng.nextInt(4);
        String summary;
        switch (job) {
            case HUNT -> {
                tasks.add(task("kill", monster, many, "", "", ""));
                summary = "The " + client + " wants the monsters near town thinned out.";
            }
            case GATHER, DELIVER -> {
                String[] good = GOODS[Math.min(GOODS.length - 1, index + rng.nextInt(3))];
                tasks.add(task("collect", good[0], Integer.parseInt(good[1]), "", "", ""));
                summary = job == Job.GATHER ? "The " + client + " is short on supplies. Bring them to the board."
                        : "Carry a delivery for the " + client + ". The clerk forwards it.";
            }
            case DEFEND -> {
                tasks.add(task("defeat", "minecraft:pillager", Math.max(4, many - 2), "Drive off the raiders", "Raider", ""));
                summary = "Raiders are hitting the " + client + "'s village. Hold them off.";
            }
            case DUNGEON -> {
                tasks.add(task("defeat", monster, Math.max(4, many - 2), "Clear the dungeon's halls", "", ""));
                tasks.add(boss(monster, "Dungeon Warden", "C02F2F"));
                summary = "Something nests in a dungeon near the " + client + "'s road. Clear it out.";
            }
            case RESCUE -> {
                tasks.add(task("defeat", monster, Math.max(4, many - 3), "Break through to the captive", "", ""));
                tasks.add(talk());
                summary = "The " + client + "'s apprentice went missing. Fight through and report back.";
            }
            case ESCORT -> {
                tasks.add(task("defeat", "minecraft:vindicator", Math.max(3, many / 2), "Fight off the bandit ambush",
                        "Bandit", ""));
                summary = "Escort the " + client + "'s cart. Bandits will try their luck.";
            }
            default -> {   // DUEL
                var duel = task("defeat", "minecraft:evoker", 1, "Defeat the " + mage.name(), mage.name(), mage.tint());
                duel.addProperty("role", "miniboss");
                tasks.add(duel);
                summary = "A rogue mage is terrorising the " + client + ". Settle it in a duel.";
            }
        }
        int extra = 0;
        switch (twist) {
            case ELITE -> {
                tasks.add(boss(job == Job.DUEL ? "minecraft:evoker" : monster, "Elite " + (job == Job.DUEL ? mage.name()
                        : "Pack Leader"), job == Job.DUEL ? mage.tint() : "C02F2F"));
                summary += " An elite leads them.";
            }
            case RIVAL -> {
                var rival = task("defeat", "minecraft:evoker", 1, "Defeat the " + mage.name(), mage.name(), mage.tint());
                rival.addProperty("role", "miniboss");
                tasks.add(rival);
                summary += " A rival mage wants the job too.";
            }
            case LACRIMA -> {
                extra = 6_000;
                summary += " A stolen lacrima is in the mix: the client pays extra to get it back.";
            }
            default -> {}
        }
        q.addProperty("summary", summary + (twist == Twist.NONE ? "" : " (" + twist.label + ")"));
        q.addProperty("start", summary);
        q.addProperty("done", "Contract complete. The " + client + " sends thanks, and your pay.");
        q.add("tasks", tasks);
        var rewards = new JsonObject();
        var work = new java.util.ArrayList<Double>();
        for (var t : tasks) {
            var task = t.getAsJsonObject();
            work.add(QuestPay.effort(QuestCatalog.TaskType.of(task.get("type").getAsString()),
                    QuestCatalog.Role.of(task.has("role") ? task.get("role").getAsString() : ""),
                    task.has("count") ? task.get("count").getAsInt() : 1));
        }
        rewards.addProperty("jewel", Math.min(QuestRating.PAY_MAX,
                QuestPay.jewel(rating, QuestPay.effort(work, 1)) + extra));
        q.add("rewards", rewards);
        return q;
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

    static JsonObject boss(String target, String name, String tint) {
        var t = task("defeat", target, 1, "Defeat the " + name, name, tint);
        t.addProperty("role", "boss");
        t.addProperty("scale", 1.3);
        return t;
    }

    static JsonObject talk() {
        var t = new JsonObject();
        t.addProperty("type", "talk");
        t.addProperty("target", CLERK);
        t.addProperty("text", "Report back to the job board");
        return t;
    }
}
