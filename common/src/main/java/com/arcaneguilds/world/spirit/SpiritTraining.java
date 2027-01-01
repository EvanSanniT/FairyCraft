package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.magic.progress.XpCurve;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * S1.3: the training stay (Phase 5, step 5.8). Time spent in the Spirit World counts toward one Spirit Day
 * (20 real minutes) a real week; it may be split over several visits. When it is reached, the mage gets
 * "three months of training": 1.5 levels' worth of XP at their current level (see {@link SpiritRules}).
 * Progress is per player, saved with them, so many players can train at once.
 */
public final class SpiritTraining {
    private SpiritTraining() {}

    static final String WEEK = "arcaneguilds.spirit_week", TICKS = "arcaneguilds.spirit_ticks",
            CLAIMED = "arcaneguilds.spirit_claimed";

    /** Clock for tests: the current time in ms (UTC). */
    public static java.util.function.LongSupplier clock = System::currentTimeMillis;

    /** Adds {@code add} ticks of training to a player in the Spirit World and pays out when the day is done. */
    public static void tick(ServerPlayer p, long add) {
        var extra = PlayerStore.INSTANCE.extra(p);
        long now = SpiritRules.week(clock.getAsLong());
        long before = extra.contains(TICKS) ? extra.getLong(TICKS) : 0;
        long ticks = SpiritRules.stayTicks(extra.contains(WEEK) ? extra.getLong(WEEK) : Long.MIN_VALUE, before, now, add);
        extra.putLong(WEEK, now);
        extra.putLong(TICKS, ticks);
        if (ticks / 1200 != Math.max(0, ticks - add) / 1200) StarTasks.did(p, StarTaskRules.Type.STAY, -1);
        long claimed = extra.contains(CLAIMED) ? extra.getLong(CLAIMED) : Long.MIN_VALUE;
        if (claimed == now) return;
        if (SpiritRules.stayDue(ticks, claimed, now)) {
            extra.putLong(CLAIMED, now);
            pay(p);
        } else if (ticks / 1200 != Math.max(0, ticks - add) / 1200) {
            // once a minute
            p.displayClientMessage(Component.literal(SpiritRules.stayProgress(ticks)), true);
        }
    }

    /** XP between the mage's current level and the next (0 at the cap or with no magic). */
    static long xpToNext(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        var cfg = Progression.config();
        if (!d.hasChosen() || d.level() >= cfg.maxLevel()) return 0;
        return XpCurve.xpForLevel(d.level() + 1, d.prestige(), cfg) - XpCurve.xpForLevel(d.level(), d.prestige(), cfg);
    }

    static void pay(ServerPlayer p) {
        int got = Progression.addXp(p, SpiritRules.stayXp(xpToNext(p)));
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Three months of training")
                .withStyle(s -> s.withColor(0xE3B964))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(got > 0 ? "+" + got + " XP" : "")));
        p.sendSystemMessage(Component.literal(got > 0
                ? "Your Spirit Day is done: three months of training, " + got + " XP. Come back next week for more."
                : "Your Spirit Day is done. Come back next week."));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.2f);
    }

    /** Whole minutes trained this week, for /spiritworld. */
    public static String status(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        long now = SpiritRules.week(clock.getAsLong());
        if (extra.contains(CLAIMED) && extra.getLong(CLAIMED) == now) return "You have done this week's Spirit Day.";
        long ticks = extra.contains(WEEK) && extra.getLong(WEEK) == now ? extra.getLong(TICKS) : 0;
        return SpiritRules.stayProgress(ticks) + " this week.";
    }
}
