package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Phantom Lord's Magic Convergent Cannon, Jupiter. When its master is hurt enough, the great gun over the summit starts
 * to charge and shields him. The mages have until it is full to break its lacrima cores. If they do it blows up in his
 * face; if they don't, it fires at them. A core stands the same number of hits whatever the magic, so nobody's school
 * decides it.
 */
final class JupiterCannon {
    static final String LOOK = "jupiter_core";
    /** Ticks to charge, hits a core stands, and the least and most cores. */
    static final int CHARGE = 500, HITS = 4, CORES = 3, MOST = 5;
    /** The share of a mage's health the beam takes, never the last of it, and of the master's when the cannon bursts. */
    static final float BEAM = .7f, BURST = .1f;
    /** What of a hit gets through his shield while the cannon charges. */
    static final float SHIELDED = .1f;
    /** Where the muzzle is over the summit, from the corner of the arena. */
    private static final Vec3 MUZZLE = new Vec3(48, 13, 34);

    /** Every core there is; one that isn't here (the server stopped in the middle of a fight) goes away by itself. */
    private static final Set<UUID> LIVE = new HashSet<>();

    enum State { IDLE, CHARGING, BROKEN, FIRED }

    final List<UUID> cores = new ArrayList<>();
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private long since;
    private int charges, count, left;
    private State state = State.IDLE;

    static boolean core(Entity e) {
        return e instanceof StoryBeast b && LOOK.equals(b.look());
    }

    static boolean live(UUID id) {
        return LIVE.contains(id);
    }

    boolean charging() {
        return state == State.CHARGING;
    }

    /** At which share of the master's health the cannon charges for the {@code nth} time (from 0); below 0 it doesn't. */
    static float below(int nth, int level) {
        return nth == 0 ? .55f : nth == 1 && level >= BossRematchRules.NIGHTMARE ? .25f : -1;
    }

    static int cores(int players) {
        return Math.min(MOST, CORES + Math.max(0, players - 1));
    }

    /** One tick. Returns {@link State#BROKEN} or {@link State#FIRED} in the tick that happens. */
    State tick(ServerLevel level, StoryBattles.Battle b, float health, List<ServerPlayer> inside, long now) {
        if (state != State.CHARGING) {
            if (health > below(charges, b.rematchLevel)) return State.IDLE;
            start(level, b, inside, now);
            return State.IDLE;
        }
        for (var p : List.copyOf(bar.getPlayers())) if (!inside.contains(p)) bar.removePlayer(p);
        inside.forEach(bar::addPlayer);
        int alive = 0;
        for (UUID id : cores) if (level.getEntity(id) instanceof StoryBeast c && c.isAlive()) alive++;
        if (alive != left) {
            left = alive;
            name();
        }
        bar.setProgress(Math.clamp((now - since) / (float) CHARGE, 0, 1));
        if ((now - since) % 40 == 0) level.playSound(null, b.origin.offset(48, 8, 44), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE,
                1.4f, .6f + (now - since) / (float) CHARGE);
        if (left > 0 && now - since < CHARGE) return State.CHARGING;
        var end = left == 0 ? State.BROKEN : State.FIRED;
        clear(level);
        return end;
    }

    private void start(ServerLevel level, StoryBattles.Battle b, List<ServerPlayer> inside, long now) {
        charges++;
        since = now;
        count = cores(inside.size());
        for (int i = 0; i < count; i++) {
            var c = ModRegistry.STORY_BEAST.get().create(level);
            if (c == null) continue;
            c.setLook(LOOK);
            c.setNoAi(true);
            c.setNoGravity(true);
            c.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HITS);
            c.setHealth(HITS);
            c.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            var at = b.origin.offset(b.arena.minionSpawn(i));
            c.moveTo(at.getX() + .5, at.getY() + .4, at.getZ() + .5, 0, 0);
            LIVE.add(c.getUUID());
            cores.add(c.getUUID());
            level.addFreshEntity(c);
        }
        left = cores.size();
        state = State.CHARGING;
        name();
        bar.setProgress(0);
        level.playSound(null, b.origin.offset(48, 8, 44), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2, .5f);
        for (var p : inside) p.sendSystemMessage(Component.literal("The Jupiter cannon is charging! Break its " + count
                + " lacrima cores before it fires.").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
    }

    private void name() {
        bar.setName(Component.literal("Jupiter cannon: " + left + (left == 1 ? " core left" : " cores left")).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    void clear(ServerLevel level) {
        state = State.IDLE;
        bar.removeAllPlayers();
        for (UUID id : cores) {
            LIVE.remove(id);
            var c = level.getEntity(id);
            if (c != null) c.discard();
        }
        cores.clear();
    }

    /** What the players' games draw: the muzzle, the cores, and how full the cannon is. */
    CompoundTag tag(ServerLevel level, StoryBattles.Battle b, long now) {
        var t = new CompoundTag();
        var muzzle = Vec3.atLowerCornerOf(b.origin).add(MUZZLE);
        t.putDouble("x", muzzle.x);
        t.putDouble("y", muzzle.y);
        t.putDouble("z", muzzle.z);
        t.putBoolean("charging", charging());
        t.putInt("age", (int) (now - since));
        t.putInt("full", CHARGE);
        t.putIntArray("cores", cores.stream().map(level::getEntity).filter(e -> e != null && e.isAlive()).mapToInt(Entity::getId).toArray());
        return t;
    }
}
