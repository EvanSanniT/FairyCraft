package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Role;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The numbers of the Pandemonium dungeon. One hundred monsters live in the castle: fifty of class D, thirty C, fifteen B,
 * four A and one S. Each round you say how many you take on, and nobody knows which ones come. The more at once, the more
 * each is worth, and that bonus is lost if you fall.
 */
public final class PandemoniumRules {
    private PandemoniumRules() {}

    public static final int TOTAL = 100;
    /** Leaving with this many beaten warms a Mystery Egg, and may turn one up. */
    public static final int EGG = 30;
    /** From this Level on (or with any Prestige) the castle lets you in. */
    public static final int LEVEL = 20;
    /** So many times as much for each monster when all hundred come at once. */
    public static final double MOST = 3;
    /** What the golden monster is worth, how long it stays, and how likely a round is to bring it. */
    public static final int GOLDEN = 25, GOLDEN_TICKS = 20 * 25;
    public static final double GOLDEN_CHANCE = .35;
    /** At most so many stand in the hall at once; the others wait behind the gates. */
    private static final int CROWD = 8, CROWD_EACH = 4;
    /** Points for one material, and for one rare one. */
    private static final int BASIC = 20, CORE = 150;
    /** The first run of the day pays this share of a boss's Jewel for a hundred monsters taken one by one; later runs a quarter of it. */
    private static final double SHARE = .5, AGAIN = .25;

    /** {@code tint} is the glow that tells them apart. */
    public enum Rank {
        D(50, 1, Role.MINION, .55, 0xAAAAAA, "goblin", "mandragora", "horned_toad", "rollidillo"),
        C(30, 2, Role.MINION, .8, 0x55FF55, "dire_wolf", "lizardman", "giant_scorpion"),
        B(15, 5, Role.MINION, 1.6, 0x5555FF, "weretiger", "iron_boar", "sand_beast"),
        A(4, 12, Role.MINIBOSS, .8, 0xFFAA00, "ogre", "golem", "doscadon"),
        S(1, 40, Role.BOSS, .8, 0xFF5555, "story_mage");

        public final int count, points, tint;
        public final Role role;
        /** Its health beside other foes of its role. */
        public final double health;
        public final List<String> bodies;

        Rank(int count, int points, Role role, double health, int tint, String... bodies) {
            this.count = count;
            this.points = points;
            this.role = role;
            this.health = health;
            this.tint = tint;
            this.bodies = List.of(bodies);
        }
    }

    public static int[] full() {
        var out = new int[Rank.values().length];
        for (var r : Rank.values()) out[r.ordinal()] = r.count;
        return out;
    }

    public static int left(int[] castle) {
        int n = 0;
        for (int c : castle) n += c;
        return n;
    }

    /** Takes {@code n} monsters out of the castle, any of them with the same chance. */
    public static List<Rank> draw(int[] castle, int n, RandomSource random) {
        var out = new ArrayList<Rank>();
        for (int i = Math.min(n, left(castle)); i > 0; i--) {
            int at = random.nextInt(left(castle));
            for (var r : Rank.values()) {
                if (at < castle[r.ordinal()]) {
                    castle[r.ordinal()]--;
                    out.add(r);
                    break;
                }
                at -= castle[r.ordinal()];
            }
        }
        return out;
    }

    /** What each monster is worth when {@code n} are taken on in one round. */
    public static double times(int n) {
        return 1 + (MOST - 1) * (Math.clamp(n, 1, TOTAL) - 1) / (TOTAL - 1);
    }

    /** What a round of {@code n} brings on average from this castle, bonus and all. */
    public static int worth(int[] castle, int n) {
        int all = left(castle);
        if (all == 0) return 0;
        double points = 0;
        for (var r : Rank.values()) points += r.points * castle[r.ordinal()];
        return (int) Math.round(points / all * Math.min(n, all) * times(n));
    }

    public static int crowd(int players) {
        return CROWD + CROWD_EACH * (Math.max(1, players) - 1);
    }

    /** Ordinary monsters are this much tougher for a party. */
    public static double partyHealth(int players) {
        return 1 + .5 * (Math.max(1, players) - 1);
    }

    /** Jewel for {@code points} at this rating. */
    public static int jewel(int points, int rating, boolean firstToday) {
        int all = 0;
        for (var r : Rank.values()) all += r.count * r.points;
        return (int) Math.round(points / (double) all * SHARE * QuestPay.jewel(rating, 6) * (firstToday ? 1 : AGAIN) / 10) * 10;
    }

    public static int materials(int points) {
        return points / BASIC;
    }

    public static int cores(int points) {
        return points / CORE;
    }
}
