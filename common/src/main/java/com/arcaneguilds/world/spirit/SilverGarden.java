package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.progress.Progression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step S1.5: the Silver Garden's daily chores (a chance at a silver key) and the Banquet Terrace's feast (an hour of
 * boosted training). See {@link GardenRules} for the numbers.
 *
 * <p>Server cost: every half second, only for players within {@link #NEAR} blocks of the garden. Saved per player in
 * the extra data: the day, the chores done, the day paid, the days without a key, and the feast.
 */
public final class SilverGarden {
    private SilverGarden() {}

    static final String DAY = "arcaneguilds.garden_day", DONE = "arcaneguilds.garden_done",
            PAID = "arcaneguilds.garden_paid", MISSES = "arcaneguilds.garden_misses",
            FEAST_UNTIL = "arcaneguilds.feast_until", FEAST_STAY = "arcaneguilds.feast_stay";
    static final double NEAR = 40;
    private static final DustParticleOptions WILT = new DustParticleOptions(new Vector3f(.78f, .80f, .86f), 1.1f);
    private static final int SILVER = 0xD8DEE9;

    /** Each player's crouch in progress: which spot, how many pulses. */
    private static final Map<UUID, int[]> TENDING = new HashMap<>();

    /** Swap for tests; the real clock otherwise. Shares the training stay's clock. */
    static long now() {
        return SpiritTraining.clock.getAsLong();
    }

    private static long seed(ServerPlayer p) {
        return p.getUUID().getMostSignificantBits() ^ p.getUUID().getLeastSignificantBits();
    }

    /** The spots this player tends today, and starts a new day's chores when the day has turned. */
    public static List<Integer> today(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        long day = GardenRules.day(now());
        if (extra.getLong(DAY) != day || !extra.contains(DAY)) {
            extra.putLong(DAY, day);
            extra.putInt(DONE, 0);
        }
        return GardenRules.chores(day, seed(p));
    }

    public static int doneMask(ServerPlayer p) {
        today(p);
        return PlayerStore.INSTANCE.extra(p).getInt(DONE);
    }

    public static boolean paidToday(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        return extra.contains(PAID) && extra.getLong(PAID) == GardenRules.day(now());
    }

    public static BlockPos spot(MinecraftServer server, String name) {
        return SpiritBuilds.layout(server).spot(name);
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 7) return;
        ServerLevel level = server.getLevel(SpiritWorld.LEVEL);
        if (level == null) return;
        BlockPos centre = spot(server, "gardener");
        if (centre == null) return;
        for (ServerPlayer p : List.copyOf(level.players())) {
            if (p.isSpectator() || p.distanceToSqr(centre.getX(), centre.getY(), centre.getZ()) > NEAR * NEAR) {
                TENDING.remove(p.getUUID());
                continue;
            }
            if (paidToday(p)) continue;
            chores(level, p);
        }
    }

    private static void chores(ServerLevel level, ServerPlayer p) {
        List<Integer> todo = today(p);
        var extra = PlayerStore.INSTANCE.extra(p);
        int done = extra.getInt(DONE);
        int near = -1;
        for (int i : todo) {
            if ((done & 1 << i) != 0) continue;
            BlockPos s = spot(p.server, "tend_" + i);
            if (s == null) continue;
            double x = s.getX() + .5, z = s.getZ() + .5;
            // the wilting spots shed grey dust, for this player only
            double ox = i < GardenRules.BEDS ? -2 : -1;           // the bed or lamp stands west of its spot
            level.sendParticles(p, WILT, true, x + ox, s.getY() + 1.4, z, 3, .4, .3, .6, 0);
            double dx = p.getX() - x, dz = p.getZ() - z;
            if (dx * dx + dz * dz <= GardenRules.TEND_REACH * GardenRules.TEND_REACH && Math.abs(p.getY() - s.getY()) < 1.5)
                near = i;
        }
        if (near < 0 || !p.isShiftKeyDown()) {
            TENDING.remove(p.getUUID());
            return;
        }
        int[] t = TENDING.computeIfAbsent(p.getUUID(), k -> new int[] {-1, 0});
        if (t[0] != near) {
            t[0] = near;
            t[1] = 0;
        }
        t[1]++;
        BlockPos s = spot(p.server, "tend_" + near);
        p.displayClientMessage(Component.literal("Tending " + "■".repeat(t[1]) + "□".repeat(GardenRules.TEND_PULSES - t[1]))
                .withStyle(st -> st.withColor(SILVER)), true);
        level.playSound(null, s, near < GardenRules.BEDS ? SoundEvents.BONE_MEAL_USE : SoundEvents.AMETHYST_BLOCK_STEP,
                SoundSource.PLAYERS, .6f, 1.2f);
        if (t[1] < GardenRules.TEND_PULSES) return;
        TENDING.remove(p.getUUID());
        done |= 1 << near;
        extra.putInt(DONE, done);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, s.getX() + .5 + (near < GardenRules.BEDS ? -2 : -1),
                s.getY() + 1, s.getZ() + .5, 10, .5, .4, .8, 0);
        level.playSound(null, s, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
        int count = Integer.bitCount(done);
        p.displayClientMessage(Component.literal(GardenRules.tendLine(near) + " (" + GardenRules.progress(count) + ")")
                .withStyle(st -> st.withColor(SILVER)), true);
        if (count >= GardenRules.CHORES) pay(p);
    }

    /** Today's chores are finished: XP, and maybe a silver key. */
    static void pay(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        extra.putLong(PAID, GardenRules.day(now()));
        Progression.addXp(p, GardenRules.CHORE_XP);
        StarTasks.did(p, StarTaskRules.Type.TEND, -1);
        int misses = extra.getInt(MISSES);
        boolean found = GardenRules.keyFound(p.getRandom().nextDouble(), misses);
        String gardener = GardenRules.GARDENER + ": ";
        if (!found) {
            extra.putInt(MISSES, misses + 1);
            p.sendSystemMessage(say(ZodiacHost.GARDENER, "The garden thanks you. No key surfaced in the beds today; come back tomorrow."));
            return;
        }
        ArsenalEntry key = silverKey(p);
        if (key == null) {
            // nothing to give (every silver key already held, or the Arsenal is full): the luck is kept for tomorrow
            Progression.addXp(p, GardenRules.CHORE_XP);
            p.sendSystemMessage(say(ZodiacHost.GARDENER, "A silver key glinted in the soil, but you have no room for it. "
                    + "Make room, and come back tomorrow."));
            return;
        }
        extra.putInt(MISSES, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        ArsenalRules.grant(MagicKits.active(), d, key.id());
        ModNetwork.sync(p);
        com.arcaneguilds.magic.progress.Mastery.banner(p, "Found " + key.title() + "!");
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .9f, 1.3f);
        p.sendSystemMessage(say(ZodiacHost.GARDENER, "Look what the starflowers were hiding: " + key.title()
                + ". It's yours. " + "(" + key.source() + ")"));
    }

    /** A silver key this mage can still take, chosen at random, or null. */
    static ArsenalEntry silverKey(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (d.school == null) return null;
        var catalog = MagicKits.active();
        var school = catalog.schools().get(d.school.id);
        if (school == null) return null;
        List<ArsenalEntry> open = new ArrayList<>();
        for (ArsenalEntry e : school.arsenal())
            if (e.source() != null && e.source().startsWith("Silver key") && ArsenalRules.problem(catalog, d, e.id()) == null)
                open.add(e);
        return open.isEmpty() ? null : open.get(p.getRandom().nextInt(open.size()));
    }

    // ---- the feast ----

    /** The XP multiplier for a player (from {@link Progression#addXp}). */
    public static double xpBoost(ServerPlayer p) {
        CompoundTag extra = PlayerStore.INSTANCE.extra(p);
        return extra.contains(FEAST_UNTIL) ? GardenRules.boost(now(), extra.getLong(FEAST_UNTIL)) : 1.0;
    }

    /** Serves the feast, once per stay. Returns false if this stay's feast was already eaten. */
    public static boolean feast(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        long stay = extra.getLong(SpiritWorld.ENTERED_AT);
        if (extra.contains(FEAST_STAY) && extra.getLong(FEAST_STAY) == stay) {
            String left = GardenRules.feastLeft(now(), extra.getLong(FEAST_UNTIL));
            p.sendSystemMessage(say(ZodiacHost.STEWARD, "One feast to a stay, I'm afraid."
                    + (left != null ? " Yours still warms you for " + left + "." : " Come back on your next visit.")));
            return false;
        }
        extra.putLong(FEAST_STAY, stay);
        extra.putLong(FEAST_UNTIL, now() + GardenRules.FEAST_MILLIS);
        p.addEffect(new MobEffectInstance(MobEffects.SATURATION, 20, 4));
        p.addEffect(new MobEffectInstance(MobEffects.LUCK, (int) (GardenRules.FEAST_MILLIS / 50), 0, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 3; i++)
            level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, .8f, .9f + i * .1f);
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, .6f, 1f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.2, p.getZ(), 16, .5, .5, .5, 0);
        p.sendSystemMessage(say(ZodiacHost.STEWARD, "Sit, eat, and train well. For the next hour your training counts "
                + Math.round((GardenRules.FEAST_BOOST - 1) * 100) + "% more."));
        return true;
    }

    // ---- talking ----

    private static Component say(int role, String text) {
        return Component.literal(ZodiacHost.title(role) + ": ").withStyle(s -> s.withColor(ZodiacHost.colour(role)))
                .append(Component.literal(text).withStyle(s -> s.withColor(0xEDE7FF)));
    }

    public static void talk(ServerPlayer p, int role) {
        if (role == ZodiacHost.STEWARD) {
            feast(p);
            return;
        }
        if (paidToday(p)) {
            p.sendSystemMessage(say(role, "That's the day's work done. The beds will want you again tomorrow."));
            return;
        }
        int done = Integer.bitCount(doneMask(p));
        List<Integer> todo = today(p);
        int beds = 0, lamps = 0;
        for (int i : todo) {
            if ((doneMask(p) & 1 << i) != 0) continue;
            if (i < GardenRules.BEDS) beds++;
            else lamps++;
        }
        p.sendSystemMessage(say(role, done == 0
                ? "Ah, a helper. The starflowers wilt without care. Today I need " + beds + " beds watered and " + lamps
                        + " lamps polished: they're the ones shedding grey dust. Crouch beside each for a moment. "
                        + "Finish, and you may find a silver key in the soil."
                : "Keep going: " + GardenRules.progress(done) + ". " + beds + " beds and " + lamps + " lamps still want you."));
    }

    // ---- lifecycle ----

    public static void forget(ServerPlayer p) {
        TENDING.remove(p.getUUID());
    }

    public static void reset() {
        TENDING.clear();
    }
}
