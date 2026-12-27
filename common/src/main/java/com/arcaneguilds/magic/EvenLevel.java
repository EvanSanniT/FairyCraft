package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;

/**
 * Lends a mage another level and prestige, with automatic stats, for a duel event. {@link FairDuel} only scales hits, which
 * can't give a lower mage more health, Mana or move slots; this makes two mages truly equal. What they had is saved with
 * them from the first moment and comes back when the duel ends, when they leave, or at their next login after a crash.
 */
public final class EvenLevel {
    private EvenLevel() {}

    private static final String KEY = "arcaneguilds.even_level";

    public static boolean lent(ServerPlayer p) {
        return p != null && PlayerStore.INSTANCE.extra(p).contains(KEY);
    }

    public static void lend(ServerPlayer p, FairDuel.Terms terms) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (lent(p) || !d.hasChosen()) return;
        var t = new CompoundTag();
        t.putInt("level", d.level());
        t.putLong("xp", d.xp());
        t.putInt("prestige", d.prestige());
        t.putBoolean("manual", d.isManualStats());
        t.putInt("unspent", d.unspentPoints());
        var stats = new CompoundTag();
        for (Stat s : Stat.values()) stats.putInt(s.id, d.stat(s));
        t.put("stats", stats);
        t.put("loadout", MagicData.Loadout.CODEC.encodeStart(NbtOps.INSTANCE, d.loadout()).getOrThrow());
        var extra = PlayerStore.INSTANCE.extra(p);
        if (extra.contains(SecondOrigin.SAVE_KEY)) t.put("origin", extra.getCompound(SecondOrigin.SAVE_KEY).copy());
        extra.put(KEY, t);
        d.setProgress(terms.level(), XpCurve.xpForLevel(terms.level(), terms.prestige(), Progression.config()), terms.prestige());
        d.recomputeAutoStats(Stats.config());
        refresh(p);
        fresh(p);
    }

    /** Full health and Mana, and nothing on cooldown. */
    public static void fresh(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        d.clearCooldownsForTest();
        d.regen(d.maxMana());
        p.setHealth(p.getMaxHealth());
        ModNetwork.sync(p);
    }

    /** Gives the mage's own level, stats and loadout back, then any XP earned meanwhile. Does nothing if none is lent. */
    public static void giveBack(ServerPlayer p) {
        if (!lent(p)) return;
        var extra = PlayerStore.INSTANCE.extra(p);
        var t = extra.getCompound(KEY);
        extra.remove(KEY);
        if (t.contains("origin")) extra.put(SecondOrigin.SAVE_KEY, t.getCompound("origin"));
        else extra.remove(SecondOrigin.SAVE_KEY);            // a Second Origin released on a lent prestige isn't theirs yet
        PowerUps.stop(p, false);                             // nothing the lent prestige opened outlasts it
        Casting.clear(p);
        var d = PlayerStore.INSTANCE.magic(p);
        d.setProgress(t.getInt("level"), t.getLong("xp"), t.getInt("prestige"));
        var stats = Stats.emptyMap();
        var saved = new HashMap<String, Integer>();
        for (String id : t.getCompound("stats").getAllKeys()) saved.put(id, t.getCompound("stats").getInt(id));
        Stats.copyFromMap(saved, stats);
        d.setStats(stats, t.getBoolean("manual"), t.getInt("unspent"));
        MagicData.Loadout.CODEC.parse(NbtOps.INSTANCE, t.getCompound("loadout")).result()
                .ifPresent(l -> d.setLoadout(l.withLearned(d.loadout().learned())));
        d.clampMana();
        refresh(p);
        if (t.getLong("earned") > 0) Progression.addXp(p, t.getLong("earned"));
    }

    /** Keeps XP earned on a lent level for later. False when the mage is on their own level. */
    public static boolean bank(ServerPlayer p, long xp) {
        if (!lent(p)) return false;
        var t = PlayerStore.INSTANCE.extra(p).getCompound(KEY);
        t.putLong("earned", t.getLong("earned") + xp);
        return true;
    }

    /** The mage's own level, whatever they are lent. */
    public static int level(ServerPlayer p) {
        return lent(p) ? PlayerStore.INSTANCE.extra(p).getCompound(KEY).getInt("level") : PlayerStore.INSTANCE.magic(p).level();
    }

    public static int prestige(ServerPlayer p) {
        return lent(p) ? PlayerStore.INSTANCE.extra(p).getCompound(KEY).getInt("prestige") : PlayerStore.INSTANCE.magic(p).prestige();
    }

    private static void refresh(ServerPlayer p) {
        Power.syncAttributes(p);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
        PlayerStore.INSTANCE.refreshName(p);
    }
}
