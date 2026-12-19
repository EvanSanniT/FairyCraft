package com.arcaneguilds.quest;

import com.arcaneguilds.land.Parties;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Quests done as a party (Evan, Dec 19 2026). The party is the one {@code /party} makes ({@link Parties}). Members
 * within {@link #RANGE} blocks, in the same world, share kill credit, and when one of them finishes a quest every
 * member there who is on it (or already finished it and came to help) finishes it too. Nothing is split: each
 * member is paid as if they had done it alone, by their own first-clear and repeat rules.
 */
public final class Party {
    private Party() {}

    public static final double RANGE = 64;
    /** A quest is shared by at most this many players (Evan, Dec 19 2026): /party and raids allow 6, quests 4. */
    public static final int QUEST_MAX = 4;

    /**
     * {@code p} and the online party mates within {@link #RANGE} blocks of them in the same world: the nearest ones,
     * so that at most {@link #QUEST_MAX} share a quest.
     */
    public static List<ServerPlayer> nearby(ServerPlayer p) {
        var mates = new ArrayList<ServerPlayer>();
        for (var other : Parties.mates(p))
            if (other.isAlive() && other.level() == p.level() && other.distanceToSqr(p) <= RANGE * RANGE) mates.add(other);
        mates.sort(java.util.Comparator.comparingDouble(other -> other.distanceToSqr(p)));
        var out = new ArrayList<ServerPlayer>();
        out.add(p);
        out.addAll(mates.subList(0, Math.min(mates.size(), QUEST_MAX - 1)));
        return out;
    }
}
