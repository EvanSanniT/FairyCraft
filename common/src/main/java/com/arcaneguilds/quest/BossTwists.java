package com.arcaneguilds.quest;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * What makes no rematch like the last (Evan, Dec 27: repeated fights must not be repetitive). Every rematch of a boss
 * with {@link BossParts} has two of these at random. They stay until the boss is beaten, so leaving doesn't roll easier
 * ones, and the more dangerous they are the more the boss drops.
 */
public enum BossTwists {
    FROZEN_FLOOR(1, "Frozen Floor", "The floor is slippery ice."),
    FEATHERWEIGHT(1, "Featherweight", "Everybody jumps high and falls slowly, the boss too."),
    TRADING_PLACES(1, "Trading Places", "The boss swaps places with you."),
    MIRROR_MAGIC(2, "Mirror Magic", "The boss casts your last spell back at you."),
    STARFALL(2, "Starfall", "Stars fall from the sky. They hurt the boss too."),
    GLASS(2, "Made of Glass", "Both sides hit much harder."),
    THIRST(2, "Thirst", "The boss heals when it hits you."),
    FURY(2, "Fury", "The boss flies into a rage, and is easier to hurt while it does.");

    /** How dangerous it is, and so how much more the boss drops. */
    public final int danger;
    public final String title, tells;

    BossTwists(int danger, String title, String tells) {
        this.danger = danger;
        this.title = title;
        this.tells = tells;
    }

    /** Two different ones. */
    public static List<BossTwists> roll(RandomSource random) {
        var all = values();
        int a = random.nextInt(all.length), b = random.nextInt(all.length - 1);
        return List.of(all[a], all[b < a ? b : b + 1]);
    }

    public static String save(List<BossTwists> twists) {
        return String.join(",", twists.stream().map(Enum::name).toList());
    }

    /** What {@link #save} wrote; unknown names are left out. */
    public static List<BossTwists> read(String saved) {
        var out = new ArrayList<BossTwists>();
        for (String s : saved.split(",")) for (var t : values()) if (t.name().equals(s)) out.add(t);
        return out;
    }

    public static int danger(List<BossTwists> twists) {
        return twists.stream().mapToInt(t -> t.danger).sum();
    }

    /** Basic materials for winning a rematch. */
    public static int pay(int level, List<BossTwists> twists) {
        return level + danger(twists);
    }

    /** The chance of the rare material for winning a rematch, on top of the one for its part. */
    public static double coreChance(int level, List<BossTwists> twists) {
        return .1 * level + .05 * danger(twists);
    }
}
