package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.SpiritQuests;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step S1.7: the gate ritual ({@link GateRitualRules}). {@code /spiritworld enter} no longer drops a mage straight
 * in: it opens a golden circle at their feet, and after five still seconds the mage goes through with whoever stands
 * in the circle. Guests are marked with their host ({@code arcaneguilds.spirit_host}) and go home when the host
 * leaves, quits, or isn't there any more.
 *
 * <p>Server cost: every other tick, only while someone is channelling; a guest check every two seconds while anyone
 * is in the Spirit World. Rituals in progress and cooldowns are not saved (a restart just cancels them).
 */
public final class GateRitual {
    private GateRitual() {}

    public static final String HOST = "arcaneguilds.spirit_host";
    private static final int GOLD = 0xF4C84A;

    private static final class Ritual {
        final ResourceKey<Level> level;
        final Vec3 centre;
        final int sign;
        /** True at a Celestial Gate block: the circle is centred on the block, the channel is shorter. */
        final boolean atGate;
        final int total;
        int ticks;

        Ritual(ResourceKey<Level> level, Vec3 centre, int sign, boolean atGate) {
            this.level = level;
            this.centre = centre;
            this.sign = sign;
            this.atGate = atGate;
            this.total = atGate ? GateRitualRules.GATE_CHANNEL_TICKS : GateRitualRules.CHANNEL_TICKS;
        }
    }

    private static final Map<UUID, Ritual> OPENING = new HashMap<>();
    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    public static boolean opening(ServerPlayer p) {
        return OPENING.containsKey(p.getUUID());
    }

    static List<String> arsenal(ServerPlayer p) {
        return PlayerStore.INSTANCE.magic(p).collection().arsenal();
    }

    /** {@code /spiritworld enter}: staff go straight in; a Celestial mage with a gold key begins the ritual, and so does anyone whose story leads there. */
    public static int begin(ServerPlayer p) {
        boolean staff = p.hasPermissions(2);
        int key = GateRitualRules.goldKey(arsenal(p));
        long now = p.server.overworld().getGameTime();
        String no = GateRitualRules.refusal(SpiritWorld.refusal(p), staff, key, SpiritQuests.leads(p), opening(p), now,
                READY_AT.getOrDefault(p.getUUID(), 0L));
        if (no != null) {
            p.sendSystemMessage(Component.literal(no));
            return 0;
        }
        if (staff && key < 0) return SpiritWorld.enter(p) ? 1 : 0;
        OPENING.put(p.getUUID(), new Ritual(p.level().dimension(), p.position(), key, false));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, 1.2f);
        p.sendSystemMessage(Component.literal(key < 0 ? "The Spirit King has heard why you come. Stand still in the circle and the gate opens for you."
                : "You raise the key of " + GateRitualRules.gateName(key) + ". Stand still in the circle; anyone beside you may come too.").withStyle(s -> s.withColor(GOLD)));
        return 1;
    }

    /**
     * Right-clicking a Celestial Gate block: inside the Spirit World it takes you home; anywhere else a Celestial
     * mage with a gold key opens it in {@link GateRitualRules#GATE_CHANNEL_TICKS} (staff go straight through).
     */
    public static int useGate(ServerPlayer p, BlockPos gate) {
        if (SpiritWorld.contains(p)) return SpiritWorld.leave(p) ? 1 : 0;
        boolean staff = p.hasPermissions(2);
        int key = GateRitualRules.goldKey(arsenal(p));
        if (opening(p)) {
            p.displayClientMessage(Component.literal(GateRitualRules.BUSY), true);
            return 0;
        }
        String no = GateRitualRules.gateRefusal(SpiritWorld.refusal(p), staff, SpiritWorld.celestialMage(p), key, SpiritQuests.leads(p), false);
        if (no != null) {
            p.displayClientMessage(Component.literal(no).withStyle(s -> s.withColor(0xE07A5F)), true);
            return 0;
        }
        if (staff && key < 0) return SpiritWorld.enter(p) ? 1 : 0;
        OPENING.put(p.getUUID(), new Ritual(p.level().dimension(), Vec3.atBottomCenterOf(gate), key, true));
        p.serverLevel().playSound(null, gate, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1f, 1.4f);
        p.sendSystemMessage(Component.literal(key < 0 ? "The Spirit King has heard why you come. Stay in the circle and the gate opens for you."
                : "You set the key of " + GateRitualRules.gateName(key) + " to the gate. Stay in the circle; anyone in it may come too.").withStyle(s -> s.withColor(GOLD)));
        return 1;
    }

    public static void cancel(ServerPlayer p, String why) {
        if (OPENING.remove(p.getUUID()) != null && why != null) {
            p.displayClientMessage(Component.literal(why).withStyle(s -> s.withColor(0xE07A5F)), true);
            com.mojang.logging.LogUtils.getLogger().debug("Gate ritual for {} cancelled: {}", p.getScoreboardName(), why);
        }
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        int t = server.getTickCount();
        if (t % 40 == 9) guests(server);
        if (OPENING.isEmpty() || t % 2 != 0) return;
        for (var e : List.copyOf(OPENING.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Ritual r = e.getValue();
            if (p == null || !p.isAlive() || p.level().dimension() != r.level) {
                OPENING.remove(e.getKey());
                continue;
            }
            if (!GateRitualRules.holds(p.getX() - r.centre.x, p.getZ() - r.centre.z, r.atGate)
                    || Math.abs(p.getY() - r.centre.y) > (r.atGate ? 2.5 : 1.5)) {
                cancel(p, GateRitualRules.MOVED);
                continue;
            }
            if (p.hurtTime > 0) {
                cancel(p, GateRitualRules.HURT);
                continue;
            }
            r.ticks += 2;
            draw(p.serverLevel(), r);
            p.displayClientMessage(Component.literal(GateRitualRules.progressLine(r.sign, r.ticks, r.total)).withStyle(s -> s.withColor(GOLD)), true);
            if (r.ticks % 20 == 0)
                p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                        .8f, .7f + r.ticks / (float) r.total);
            if (r.ticks >= r.total) open(p, r);
        }
    }

    /** The circle: a gold ring guests stand in, the key's sign-coloured ring at the mage's feet, light rising. */
    private static void draw(ServerLevel level, Ritual r) {
        double u = r.ticks / (double) r.total;
        var gold = new DustParticleOptions(new Vector3f(.96f, .78f, .29f), 1.4f);
        int c = r.sign < 0 ? GOLD : ZodiacRules.COLOURS[r.sign];
        var sign = new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f), 1.2f);
        double y = r.centre.y + .1;
        int n = 28;
        for (int i = 0; i < n; i += 2) {
            double a = i * Math.PI * 2 / n + r.ticks * .03;
            level.sendParticles(gold, r.centre.x + Math.cos(a) * GateRitualRules.CIRCLE_RADIUS, y,
                    r.centre.z + Math.sin(a) * GateRitualRules.CIRCLE_RADIUS, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i < 12; i++) {                                   // twelve points: the zodiac round the mage
            double a = i * Math.PI / 6 - r.ticks * .05;
            level.sendParticles(i == r.sign ? gold : sign, r.centre.x + Math.cos(a) * 1.6, y, r.centre.z + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
        }
        double h = .2 + u * 3.2;                                         // a spiral climbing as the gate opens
        for (int k = 0; k < 2; k++) {
            double a = r.ticks * .35 + k * Math.PI;
            level.sendParticles(ParticleTypes.END_ROD, r.centre.x + Math.cos(a) * .9, y + h, r.centre.z + Math.sin(a) * .9, 1, 0, 0, 0, 0);
        }
        if (u > .8) level.sendParticles(ParticleTypes.END_ROD, r.centre.x, y + 1, r.centre.z, 3, .25, .8, .25, .02);
    }

    private static void open(ServerPlayer host, Ritual r) {
        OPENING.remove(host.getUUID());
        ServerLevel from = host.serverLevel();
        // who stands in the circle: the nearest few come as guests
        List<ServerPlayer> near = new ArrayList<>();
        List<GateRitualRules.Near> cand = new ArrayList<>();
        if (r.sign >= 0) for (ServerPlayer o : from.players()) {         // only a key brings guests
            if (o == host || o.isSpectator() || !o.isAlive() || SpiritWorld.contains(o)) continue;
            double dx = o.getX() - r.centre.x, dy = o.getY() - r.centre.y, dz = o.getZ() - r.centre.z;
            if (!GateRitualRules.inCircle(dx, dy, dz)) continue;
            cand.add(new GateRitualRules.Near(near.size(), Math.hypot(dx, dz)));
            near.add(o);
        }
        from.sendParticles(ParticleTypes.FLASH, r.centre.x, r.centre.y + 1, r.centre.z, 1, 0, 0, 0, 0);
        from.sendParticles(ParticleTypes.END_ROD, r.centre.x, r.centre.y + 1, r.centre.z, 40, 1.5, 1.2, 1.5, .05);
        from.playSound(null, host.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, .7f, 1.6f);
        if (!SpiritWorld.enter(host)) return;
        if (!r.atGate && r.sign >= 0) READY_AT.put(host.getUUID(), host.server.overworld().getGameTime() + GateRitualRules.COOLDOWN_TICKS);
        int brought = 0;
        String hostName = host.getGameProfile().getName();
        for (int i : GateRitualRules.guests(cand)) {
            ServerPlayer g = near.get(i);
            if (!SpiritWorld.enter(g)) continue;
            PlayerStore.INSTANCE.extra(g).putString(HOST, host.getUUID().toString());
            g.sendSystemMessage(Component.literal(hostName + " brought you through the gate of " + GateRitualRules.gateName(r.sign)
                    + ". You're their guest: when they leave, so do you.").withStyle(s -> s.withColor(GOLD)));
            brought++;
        }
        if (brought > 0)
            host.sendSystemMessage(Component.literal("You brought " + brought + (brought == 1 ? " guest" : " guests")
                    + " through the gate.").withStyle(s -> s.withColor(GOLD)));
    }

    // ---- guests ----

    public static UUID hostOf(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(HOST)) return null;
        try {
            return UUID.fromString(extra.getString(HOST));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Guests whose host has gone (left, quit, or a restart) go home too. */
    private static void guests(MinecraftServer server) {
        ServerLevel level = server.getLevel(SpiritWorld.LEVEL);
        if (level == null || level.players().isEmpty()) return;
        for (ServerPlayer g : List.copyOf(level.players())) {
            UUID host = hostOf(g);
            if (host == null) continue;
            ServerPlayer h = server.getPlayerList().getPlayer(host);
            if (h != null && (SpiritWorld.contains(h) || StoryBattles.contains(h))) continue;      // a story battle brings the host back here
            if (ownWay(g)) continue;
            g.sendSystemMessage(Component.literal("Your host has gone, and the gate closes behind them.").withStyle(s -> s.withColor(GOLD)));
            SpiritWorld.leave(g);
        }
    }

    /** A guest whose own story leads here stays when their host goes, and is a guest no more. */
    private static boolean ownWay(ServerPlayer g) {
        if (!SpiritQuests.leads(g)) return false;
        PlayerStore.INSTANCE.extra(g).remove(HOST);
        return true;
    }

    /** Called when anyone leaves the Spirit World: forget their guest mark; send home anyone they brought. */
    static void left(ServerPlayer p) {
        PlayerStore.INSTANCE.extra(p).remove(HOST);
        ServerLevel level = p.server.getLevel(SpiritWorld.LEVEL);
        if (level == null) return;
        for (ServerPlayer g : List.copyOf(level.players())) {
            if (g == p || !p.getUUID().equals(hostOf(g)) || ownWay(g)) continue;
            g.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " left, and the gate closes behind them.")
                    .withStyle(s -> s.withColor(GOLD)));
            SpiritWorld.leave(g);
        }
    }

    public static void forget(ServerPlayer p) {
        OPENING.remove(p.getUUID());
    }

    public static void reset() {
        OPENING.clear();
        READY_AT.clear();
    }

    /** Clears a mage's cooldown (tests, staff). */
    public static void ready(ServerPlayer p) {
        READY_AT.remove(p.getUUID());
    }
}
