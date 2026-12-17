package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Progression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
 * Step T1.3: Barrier Particle clouds drift through the Cube. Inside one, a mage's Ethernano drains and they sicken.
 * Any Dragon Slayer can crouch in a cloud for three seconds to breathe it all in, clearing it for everyone for five
 * minutes, at the cost of all their Ethernano and a hard sickness.
 *
 * <p>The clouds are server-side and cheap: one check per player per half second, and particles only for clouds with a
 * player within {@link #SHOW_RANGE}. Their state (which are cleared) is held in memory; a restart brings them all
 * back, which is fine.
 */
public final class BarrierClouds {
    private BarrierClouds() {}

    /** Particles are sent only for clouds with a player this close. */
    static final double SHOW_RANGE = 40;
    private static final DustParticleOptions CORE = new DustParticleOptions(new Vector3f(.30f, .12f, .42f), 3.8f);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(.52f, .26f, .70f), 2.2f);
    private static final DustParticleOptions SICKLY = new DustParticleOptions(new Vector3f(.55f, .66f, .28f), 1.6f);
    private static final int TOXIC = 0x9BC04A;

    /** Game time each cleared cloud gathers again, by cloud index. */
    private static final Map<Integer, Long> CLEARED = new HashMap<>();
    /** Each slayer's breath so far: which cloud and how many pulses. */
    private static final Map<UUID, int[]> BREATH = new HashMap<>();
    /** When each player was last told about the clouds (so the hint isn't spammed). */
    private static final Map<UUID, Long> WARNED = new HashMap<>();

    /** A cloud's current centre. */
    public record Cloud(int index, double x, double y, double z) {}

    /** Cloud indices per copy of the Cube: copy k's clouds are numbered from k * SLOTS (T1.8). */
    static final int SLOTS = 64;

    /** Every cloud of the shared Cube, drifted to where it is now. Cleared clouds are included. */
    public static List<Cloud> all(MinecraftServer server, long gameTime) {
        return all(server, gameTime, 0);
    }

    /** Every cloud of one copy of the Cube (each copy's clouds drift and clear on their own). */
    public static List<Cloud> all(MinecraftServer server, long gameTime, int instance) {
        List<Cloud> out = new ArrayList<>();
        var layout = TartarosBuilds.BUILDS.layout(server);
        int ox = CubeRunRules.offsetX(instance);
        for (int i = 0; i < SLOTS; i++) {        // read the layout itself: Tartaros.spot falls back to the arrival point
            BlockPos s = layout.spot("cloud_" + i);
            if (s == null) break;
            double[] d = TartarosRules.drift(i, gameTime);
            out.add(new Cloud(instance * SLOTS + i, s.getX() + ox + .5 + d[0], s.getY() + .5, s.getZ() + .5 + d[1]));
        }
        return out;
    }

    public static boolean cleared(int index, long gameTime) {
        Long until = CLEARED.get(index);
        return until != null && gameTime < until;
    }

    /** The cloud a player's body is in, or null. */
    public static Cloud cloudAt(List<Cloud> clouds, long gameTime, double x, double y, double z) {
        for (Cloud c : clouds) {
            if (cleared(c.index(), gameTime)) continue;
            if (TartarosRules.inCloud(x - c.x(), y - c.y(), z - c.z())) return c;
        }
        return null;
    }

    /** Called from {@link Tartaros#tick} every half second. */
    static void pulse(ServerLevel level) {
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        java.util.BitSet copies = new java.util.BitSet();
        for (ServerPlayer p : players) copies.set(Tartaros.instanceOf(p));
        List<Cloud> clouds = new ArrayList<>();
        for (int k = copies.nextSetBit(0); k >= 0; k = copies.nextSetBit(k + 1)) clouds.addAll(all(server, now, k));
        if (clouds.isEmpty()) return;
        for (Cloud c : clouds) {
            if (cleared(c.index(), now)) continue;
            for (ServerPlayer p : players) {
                if (p.distanceToSqr(c.x(), c.y(), c.z()) < SHOW_RANGE * SHOW_RANGE) {
                    show(level, c);
                    break;
                }
            }
        }
        for (ServerPlayer p : List.copyOf(players)) {
            if (p.isSpectator() || p.isCreative()) continue;
            Cloud c = cloudAt(clouds, now, p.getX(), p.getY() + 1, p.getZ());
            if (c == null) {
                BREATH.remove(p.getUUID());
                continue;
            }
            touch(level, p, c, now);
        }
    }

    private static void show(ServerLevel level, Cloud c) {
        double r = TartarosRules.CLOUD_RADIUS * .45, h = TartarosRules.CLOUD_HALF_HEIGHT * .45;
        // a dense dark heart, a violet haze round it, and a few sickly motes: about 34 particles a pulse
        level.sendParticles(CORE, c.x(), c.y(), c.z(), 9, r * .55, h * .6, r * .55, 0);
        level.sendParticles(VIOLET, c.x(), c.y(), c.z(), 18, r, h, r, 0);
        level.sendParticles(SICKLY, c.x(), c.y(), c.z(), 5, r * 1.1, h, r * 1.1, 0);
        level.sendParticles(ParticleTypes.WITCH, c.x(), c.y(), c.z(), 2, r, h, r, 0);
    }

    private static void touch(ServerLevel level, ServerPlayer p, Cloud c, long now) {
        var magic = PlayerStore.INSTANCE.magic(p);
        String school = magic.schoolId();
        boolean slayer = TartarosRules.canInhale(school);
        if (slayer && p.isShiftKeyDown()) {
            int[] breath = BREATH.computeIfAbsent(p.getUUID(), k -> new int[] {c.index(), 0});
            if (breath[0] != c.index()) {
                breath[0] = c.index();
                breath[1] = 0;
            }
            breath[1]++;
            breatheIn(level, p, c, breath[1]);
            if (breath[1] >= TartarosRules.INHALE_PULSES) {
                BREATH.remove(p.getUUID());
                clear(level, p, c, now);
            }
            return;
        }
        BREATH.remove(p.getUUID());
        if (magic.hasChosen() && magic.mana() > 0) {
            magic.drain(TartarosRules.cloudDrain(magic.maxMana()), now);
            ModNetwork.sync(p);
        }
        if (!TartarosRules.shrugsOffPoison(school)) p.addEffect(new MobEffectInstance(MobEffects.POISON, 50, 0));
        Long told = WARNED.get(p.getUUID());
        if (told == null || now - told > 200) {
            WARNED.put(p.getUUID(), now);
            p.displayClientMessage(Component.literal(slayer ? TartarosRules.CLOUD_HINT : TartarosRules.CLOUD_WARNING)
                    .withStyle(s -> s.withColor(TOXIC)), true);
        }
    }

    /** One pulse of breathing in: the cloud streams into the slayer's mouth. */
    private static void breatheIn(ServerLevel level, ServerPlayer p, Cloud c, int pulses) {
        double mx = p.getX(), my = p.getEyeY() - .15, mz = p.getZ();
        var rand = level.getRandom();
        for (int i = 0; i < 24; i++) {
            // A portal particle starts at (pos + velocity) and is drawn in to pos: here, from the cloud to the mouth.
            double ox = c.x() - mx + (rand.nextDouble() - .5) * TartarosRules.CLOUD_RADIUS * 1.4;
            double oy = c.y() - my + (rand.nextDouble() - .5) * TartarosRules.CLOUD_HALF_HEIGHT * 1.4;
            double oz = c.z() - mz + (rand.nextDouble() - .5) * TartarosRules.CLOUD_RADIUS * 1.4;
            level.sendParticles(ParticleTypes.PORTAL, mx, my, mz, 0, ox, oy, oz, 1);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, .8f,
                .6f + .1f * pulses);
        p.displayClientMessage(Component.literal(TartarosRules.inhaleLine(pulses)).withStyle(s -> s.withColor(TOXIC)), true);
    }

    /** The slayer has breathed the whole cloud in: it is gone for a while, and they pay for it. */
    private static void clear(ServerLevel level, ServerPlayer p, Cloud c, long now) {
        CLEARED.put(c.index(), now + TartarosRules.CLOUD_RETURN_TICKS);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.drain(magic.mana(), now);
        ModNetwork.sync(p);
        if (!TartarosRules.shrugsOffPoison(magic.schoolId())) {
            p.addEffect(new MobEffectInstance(MobEffects.POISON, TartarosRules.SICK_TICKS / 2, 1));
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, TartarosRules.SICK_TICKS, 0));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, TartarosRules.SICK_TICKS, 1));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TartarosRules.SICK_TICKS / 2, 0));
        }
        Progression.addXp(p, TartarosRules.INHALE_XP);
        level.playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, .7f, 1.3f);
        level.sendParticles(ParticleTypes.SNEEZE, p.getX(), p.getEyeY(), p.getZ(), 12, .3, .2, .3, .02);
        String who = p.getGameProfile().getName();
        Component line = Component.literal(who + " breathed in the Barrier Particles. The air here is clean, for now.")
                .withStyle(s -> s.withColor(TOXIC));
        for (ServerPlayer near : level.players())
            if (near.distanceToSqr(p) < 48 * 48) near.sendSystemMessage(line);
    }

    /** Staff: bring every cloud back at once. */
    public static void restore() {
        CLEARED.clear();
    }

    /** A party's run is over: its copy's clouds all gather again for the next party. */
    static void clearInstance(int instance) {
        CLEARED.keySet().removeIf(i -> i / SLOTS == instance);
    }

    public static void forget(ServerPlayer p) {
        BREATH.remove(p.getUUID());
        WARNED.remove(p.getUUID());
    }

    public static void reset() {
        CLEARED.clear();
        BREATH.clear();
        WARNED.clear();
    }
}
