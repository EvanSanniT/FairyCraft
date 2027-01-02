package com.arcaneguilds.core.launch;

import java.util.List;
import java.util.Random;

/**
 * Pure rules for the launch features (Evan, Dec 18 2026): the Hall of Firsts, the founding guilds and the always-on
 * weekly bounty. Kept free of game classes so they can be unit-tested.
 */
public final class LaunchRules {
    private LaunchRules() {}

    /** How many guilds earn the Founding Guild mark. */
    public static final int FOUNDING_GUILDS = 4;

    /** Xaero's Minimap and World Map read this code from chat and switch to fair-play mode (no entity radar, no cave
     *  mode), so rare Lost Magic teachers can't be spotted on a map. It shows as nothing in chat. */
    public static final String XAERO_FAIR_PLAY = "§f§a§i§r§x§a§e§r§o";

    /** One weekly hunt: kill {@code count} of {@code mob} (a registry id) this week. */
    public record Hunt(String mob, String name, int count, int jewel, int xp) {}

    /** Hunts the weekly bounty picks from. Counts, Jewel and XP are Claude's starting numbers. */
    public static final List<Hunt> HUNTS = List.of(
            new Hunt("arcaneguilds:bandit", "Bandits", 40, 30_000, 1500),
            new Hunt("arcaneguilds:goblin", "Goblins", 35, 30_000, 1500),
            new Hunt("arcaneguilds:dire_wolf", "Dire Wolves", 25, 33_000, 1600),
            new Hunt("arcaneguilds:harpy", "Harpies", 30, 30_000, 1500),
            new Hunt("arcaneguilds:lizardman", "Lizardmen", 30, 33_000, 1600),
            new Hunt("arcaneguilds:weretiger", "Weretigers", 25, 33_000, 1600),
            new Hunt("arcaneguilds:reef_crab", "Reef Crabs", 25, 33_000, 1600),
            new Hunt("arcaneguilds:horned_toad", "Horned Toads", 30, 33_000, 1600),
            new Hunt("arcaneguilds:powder_imp", "Powder Imps", 30, 30_000, 1500),
            new Hunt("arcaneguilds:mana_leech", "Mana Leeches", 35, 30_000, 1500),
            new Hunt("arcaneguilds:bone_piper", "Bone Pipers", 12, 33_000, 1600),
            new Hunt("arcaneguilds:frost_moth", "Frost Moths", 20, 33_000, 1600),
            new Hunt("arcaneguilds:cinder_wraith", "Cinder Wraiths", 15, 40_000, 2000),
            new Hunt("arcaneguilds:prism_spinner", "Prism Spinners", 15, 40_000, 2000),
            new Hunt("arcaneguilds:veil_strider", "Veil Striders", 10, 43_000, 2200),
            new Hunt("arcaneguilds:dust_djinn", "Dust Djinns", 8, 43_000, 2200),
            new Hunt("arcaneguilds:lantern_lurker", "Lantern Lurkers", 8, 43_000, 2200),
            new Hunt("arcaneguilds:bramble_stag", "Bramble Stags", 8, 43_000, 2200),
            new Hunt("minecraft:enderman", "Endermen", 15, 40_000, 2000),
            new Hunt("arcaneguilds:dark_mage", "Dark Mages", 8, 40_000, 2000),
            new Hunt("arcaneguilds:iron_boar", "Iron Boars", 20, 40_000, 2000),
            new Hunt("arcaneguilds:ogre", "Ogres", 8, 43_000, 2200),
            new Hunt("arcaneguilds:wyvern", "Wyverns", 10, 40_000, 2000),
            new Hunt("minecraft:blaze", "Blazes", 12, 46_000, 2400),
            new Hunt("minecraft:magma_cube", "Magma Cubes", 20, 43_000, 2200),
            new Hunt("minecraft:wither_skeleton", "Wither Skeletons", 10, 50_000, 2600),
            new Hunt("arcaneguilds:sea_serpent", "Sea Serpents", 12, 46_000, 2400));

    /** The bounty week for a day counted from 1970-01-01 (a Thursday); weeks start on Monday. */
    public static long week(long epochDay) {
        return Math.floorDiv(epochDay + 3, 7);
    }

    /** The hunt for a week: the hunts in a fixed shuffled order, one per week, round and round, so two weeks in a
     *  row never share a hunt and every hunt comes up once per cycle. */
    public static Hunt huntFor(long week) {
        return HUNTS.get(ORDER[(int) Math.floorMod(week, (long) HUNTS.size())]);
    }

    private static final int[] ORDER = order();

    private static int[] order() {
        var idx = new java.util.ArrayList<Integer>();
        for (int i = 0; i < HUNTS.size(); i++) idx.add(i);
        java.util.Collections.shuffle(idx, new Random(7919L));
        return idx.stream().mapToInt(Integer::intValue).toArray();
    }

    /** "Hunt 40 Zombies (12/40)" style progress text. */
    public static String progress(Hunt h, int kills, boolean done) {
        return done ? "Weekly bounty done: " + h.count() + " " + h.name() + ". A new one comes on Monday."
                : "Weekly bounty: hunt " + h.count() + " " + h.name() + " (" + Math.min(kills, h.count()) + "/" + h.count()
                        + ") for " + String.format(java.util.Locale.ROOT, "%,d Jewel", h.jewel()) + " and " + h.xp() + " XP.";
    }

    /** The server-wide line for a first. {@code who} is one or more player names. */
    public static String firstLine(String who, String title) {
        return "\u2605 FIRST IN BRIGHTMARCH \u2605 " + who + (who.contains(", ") ? " are the first " : " is the first ") + title + "!";
    }

    /** The line for a founding guild, or null once all the founding places are taken. */
    public static String foundingLine(String guild, int number) {
        if (number < 1 || number > FOUNDING_GUILDS) return null;
        return "\u2605 [" + guild + "] is Founding Guild " + number + " of " + FOUNDING_GUILDS + "!";
    }
}
