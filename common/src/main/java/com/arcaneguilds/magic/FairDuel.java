package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.balance.RealPower;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.server.level.ServerPlayer;

import java.util.EnumMap;

/**
 * Fair duels ({@code /duel fair}, power balance step B5): both mages fight as if they had the lower level and prestige
 * of the two, with automatic stats and no armour. Their schools, spells and skill still count.
 */
public final class FairDuel {
    private FairDuel() {}

    /** The level and prestige both sides are brought to. */
    public record Terms(int level, int prestige) {}

    public static Terms terms(ServerPlayer a, ServerPlayer b) {
        var x = PlayerStore.INSTANCE.magic(a);
        var y = PlayerStore.INSTANCE.magic(b);
        return new Terms(Math.min(x.level(), y.level()), Math.min(x.prestige(), y.prestige()));
    }

    /** The player's real power, gear included; null before choosing a magic. */
    public static RealPower power(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen()) return null;
        var points = new EnumMap<Stat, Integer>(Stat.class);
        for (Stat s : Stat.values()) points.put(s, d.stat(s));
        return RealPower.of(points, d.prestige(), MagicKits.role(d), d.schoolId(), Armour.totals(p).defense(), MagicKits.power(), Stats.config());
    }

    private static RealPower even(ServerPlayer p, Terms t) {
        var d = PlayerStore.INSTANCE.magic(p);
        return RealPower.of(Stats.allocateFor(t.level(), d.schoolId(), Stats.config()), t.prestige(), MagicKits.role(d), d.schoolId(), 0,
                MagicKits.power(), Stats.config());
    }

    /** What a hit is multiplied by in a fair duel; 1 when either side has no magic. */
    static double scale(ServerPlayer attacker, ServerPlayer victim, Terms t, boolean melee) {
        RealPower a = power(attacker), v = power(victim);
        return a == null || v == null ? 1 : RealPower.evenHit(a, even(attacker, t), v, even(victim, t), melee);
    }

    /** The Speed points that count for this mage's waits and cast times: the usual ones in a fair duel. */
    static int speed(ServerPlayer p, MagicData d) {
        var fair = com.arcaneguilds.land.Duels.fairTerms(p);
        return fair == null ? d.stat(Stat.SPEED)
                : Stats.allocateFor(fair.level(), d.schoolId(), Stats.config()).getOrDefault(Stat.SPEED, 0);
    }

    /** {@code m} with the reach this mage's progress gives it; a fair duel counts both at its even level. */
    static com.arcaneguilds.magic.kit.MoveDef grown(ServerPlayer p, MagicData d, com.arcaneguilds.magic.kit.MoveDef m) {
        var fair = com.arcaneguilds.land.Duels.fairTerms(p);
        return com.arcaneguilds.magic.balance.FairFights.grown(m,
                fair != null ? Math.min(fair.prestige(), d.prestige()) : d.prestige(), fair != null ? fair.level() : d.level());
    }

    /** Keeps a fair duellist from using more Mana than the even level would hold. */
    public static void capMana(ServerPlayer p, Terms t) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen()) return;
        var points = Stats.allocateFor(t.level(), d.schoolId(), Stats.config());
        float cap = Stats.maxMana(true, points.get(Stat.ETHERNANO), MagicKits.power(), Stats.config());
        if (SecondOrigin.open(d) && t.prestige() > 0) cap *= SecondOrigin.MANA_MULT;
        if (d.mana() > cap) d.bleed(d.mana() - cap);
    }

    /** True when {@code winner} is so much stronger that beating {@code loser} earns nothing. */
    public static boolean farAbove(ServerPlayer winner, ServerPlayer loser) {
        RealPower w = power(winner), l = power(loser);
        return w != null && l != null && w.farAbove(l);
    }
}
