package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.PowerUpDef;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;
import java.util.WeakHashMap;

/** The held power-up slot, independent of the spell bar, full form and movement form. */
public final class PowerUps {
    public static final int COOLDOWN = 90 * 20;
    public static final int DRAINED = 100;
    private static final int WATCH_TICKS = 20;
    private static final net.minecraft.resources.ResourceLocation SPEED = ArcaneGuilds.id("powerup_speed");

    private record Held(String id, School school, PowerUpDef def, long since) {}
    /**
     * Evan's pick 1 (Dec 13, round 2): powering up is a moment. For this long after a power-up starts the aura
     * erupts round the mage (everyone sees it) and they can't cast yet.
     */
    public static final int ERUPT_TICKS = 20;
    private static final Map<ServerPlayer, Held> HELD = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> DRAINED_UNTIL = new WeakHashMap<>();
    /** Players whose power-up's first landing spell has not burst yet (Evan's pick 5, Dec 13). */
    private static final Map<ServerPlayer, Boolean> FINISHER = new WeakHashMap<>();

    /**
     * Evan's pick 4 (Dec 13), like Natsu eating Etherion: a Slayer at or under this share of their health who eats
     * their element (a spell, the world's element or an item, not the open air or darkness they breathe) bursts
     * into their equipped power-up for free, ignoring the shared cooldown, once every {@link #FEAST_COOLDOWN}.
     */
    public static final float FEAST_HEALTH = 0.3f;
    public static final int FEAST_COOLDOWN = 24000;
    /** The finisher's shockwave: how far round the first hit it reaches and what share of that hit it deals. */
    public static final double FINISHER_RADIUS = 3.5;
    public static final float FINISHER_SHARE = 0.5f;

    private PowerUps() {}

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    public static boolean active(ServerPlayer p) {
        var held = HELD.get(p);
        return held != null && p.isAlive() && !p.isSpectator()
                && PlayerStore.INSTANCE.magic(p).school == held.school();
    }

    /** True while the power-up that just started is still erupting: no casting yet (pick 1). */
    public static boolean transforming(ServerPlayer p) {
        var held = HELD.get(p);
        return held != null && active(p) && now(p) < held.since() + ERUPT_TICKS;
    }

    /** GameTests: skip the eruption so a spell can be cast at once. */
    public static void skipEruptionForTest(ServerPlayer p) {
        var held = HELD.get(p);
        if (held != null) HELD.put(p, new Held(held.id(), held.school(), held.def(), held.since() - ERUPT_TICKS));
    }

    static PowerUpDef.Mods mods(ServerPlayer p) {
        return active(p) ? HELD.get(p).def().mods() : PowerUpDef.Mods.NONE;
    }

    /** An unlocked entry is still subject to the shared timer and the available Mana on activation. */
    public static Component lockReason(PowerUpDef def, String school, int generation, int level) {
        if (def == null || !def.matches(school)) return Component.translatable("powerup.arcaneguilds.wrong_school");
        if (!def.locked().isEmpty()) {
            return def.locked().equals("phase4") ? Component.translatable("powerup.arcaneguilds.phase4")
                    : Component.translatable("powerup.arcaneguilds.locked");
        }
        var rank = def.minimumRank(generation);
        return level < rank.minLevel ? Component.translatable("powerup.arcaneguilds.rank", rank.letter) : null;
    }

    public static boolean equip(ServerPlayer p, String id) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (!readyPlayer(p, d)) return false;
        if (active(p)) return fail(p, Component.translatable("powerup.arcaneguilds.equip_active"));
        var reason = lockReason(MagicKits.active().powerUps().get(id), d.schoolId(), d.lost().generation(), d.level());
        if (reason != null) return fail(p, reason);
        d.setLost(d.lost().withPowerUp(id, d.lost().powerupReady()));
        ModNetwork.sync(p);
        return true;
    }

    public static boolean toggle(ServerPlayer p) {
        if (active(p)) {
            // Evan's pick 2 (Dec 13): letting go early with H is clean; only running out of Mana leaves you Drained.
            stop(p, false);
            return true;
        }
        if (HELD.containsKey(p)) stop(p, false);
        var d = PlayerStore.INSTANCE.magic(p);
        if (!readyPlayer(p, d)) return false;
        var id = d.lost().equippedPowerup();
        if (id.isEmpty()) return fail(p, Component.translatable("powerup.arcaneguilds.choose"));
        var def = MagicKits.active().powerUps().get(id);
        var reason = lockReason(def, d.schoolId(), d.lost().generation(), d.level());
        if (reason != null) return fail(p, reason);
        long time = now(p);
        if (time < d.lost().powerupReady())
            return fail(p, Component.translatable("powerup.arcaneguilds.cooldown",
                    (d.lost().powerupReady() - time + 19) / 20));
        if (d.mana() < def.startCost() + def.drainPerSec() / 20 || !d.spend(def.startCost(), time))
            return fail(p, Component.translatable("powerup.arcaneguilds.mana"));
        begin(p, id, d, def);
        return true;
    }

    /**
     * Evan's pick 4 (Dec 13): eating your element at low health starts your equipped power-up for free, past the
     * shared cooldown, once a day. Called after a Slayer meal. True when it started.
     */
    public static boolean feast(ServerPlayer p) {
        if (active(p) || p.getHealth() > p.getMaxHealth() * FEAST_HEALTH) return false;
        var d = PlayerStore.INSTANCE.magic(p);
        if (!readyPlayer(p, d)) return false;
        var id = d.lost().equippedPowerup();
        if (id.isEmpty()) return false;
        var def = MagicKits.active().powerUps().get(id);
        if (lockReason(def, d.schoolId(), d.lost().generation(), d.level()) != null) return false;
        long time = now(p);
        if (time < d.lost().feastReady()) return false;
        if (HELD.containsKey(p)) stop(p, false);
        d.setLost(d.lost().withFeast(time + FEAST_COOLDOWN));
        begin(p, id, d, def);
        p.displayClientMessage(Component.translatable("powerup.arcaneguilds.feast", Component.translatableWithFallback("powerup." + id.replace(':', '.'), def.title())), true);
        return true;
    }

    private static void begin(ServerPlayer p, String id, MagicData d, PowerUpDef def) {
        var held = new Held(id, d.school, def, now(p));
        HELD.put(p, held);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && def.mods().speed() > 0) {
            speed.removeModifier(SPEED);
            speed.addTransientModifier(new AttributeModifier(SPEED, def.mods().speed(),
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        FINISHER.put(p, true);
        broadcast(p, held, "powerup_start");
        ModNetwork.sync(p);
    }

    /**
     * Evan's pick 5 (Dec 13): the first spell that lands in a power-up bursts. A shockwave in the power-up's colour
     * hits every other enemy within {@link #FINISHER_RADIUS} blocks for {@link #FINISHER_SHARE} of that hit, and
     * the ground shakes for players nearby. The spell's own target takes its normal hit.
     */
    static void finisher(ServerPlayer p, LivingEntity target, float hit) {
        if (!active(p) || FINISHER.remove(p) == null) return;
        // The burst goes off on the next tick, after the spell has finished its own hits: run inside the spell's
        // hit loop it could change which foes an area spell reached (and so its slows; Ice Devil's Rage on CI).
        BURSTS.put(p, new Burst(target, hit));
    }

    private record Burst(LivingEntity target, float hit) {}
    private static final Map<ServerPlayer, Burst> BURSTS = new WeakHashMap<>();

    private static void burst(ServerPlayer p, LivingEntity target, float hit) {
        var held = HELD.get(p);
        if (held == null || target.level() != p.level()) return;
        var at = target.position().add(0, target.getBbHeight() * .5, 0);
        var box = target.getBoundingBox().inflate(FINISHER_RADIUS);
        for (var e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != target && e != p && e.isAlive() && Casting.enemy(p, e)
                        && e.position().distanceTo(target.position()) <= FINISHER_RADIUS)) {
            // The burst never uses up the foe's hurt cooldown, so a spell's later hits still land.
            int invulnerable = e.invulnerableTime;
            e.hurt(p.damageSources().indirectMagic(p, p), hit * FINISHER_SHARE);
            e.invulnerableTime = invulnerable;
        }
        p.level().playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, .7f, 1.25f);
        var tag = effect(p, held, "powerup_finisher");
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        tag.putFloat("size", (float) FINISHER_RADIUS);
        for (var viewer : p.serverLevel().players())
            if (viewer.distanceToSqr(at.x, at.y, at.z) <= 64 * 64) ModNetwork.sendEffect(viewer, tag);
    }

    private static boolean readyPlayer(ServerPlayer p, MagicData d) {
        return p.isAlive() && !p.isSpectator() && !PracticeArena.active(p) && d.hasChosen()
                && ServerSettings.schoolEnabled(d.school) && MagicKits.active().isEnabled(d.schoolId());
    }

    private static boolean fail(ServerPlayer p, Component reason) {
        p.displayClientMessage(reason, true);
        ModNetwork.sync(p);
        return false;
    }

    static void tick(ServerPlayer p) {
        var burst = BURSTS.remove(p);
        if (burst != null) burst(p, burst.target(), burst.hit());
        var held = HELD.get(p);
        if (held == null) return;
        var d = PlayerStore.INSTANCE.magic(p);
        if (!readyPlayer(p, d) || held.school() != d.school
                || !held.def().equals(MagicKits.active().powerUps().get(held.id()))
                || lockReason(held.def(), d.schoolId(), d.lost().generation(), d.level()) != null) {
            stop(p, false);
            return;
        }
        long time = now(p);
        if (!d.drain(held.def().drainPerSec() / 20, time)) {
            stop(p, true);
            return;
        }
        if (time % 10 == 0) ModNetwork.sync(p);
        if (time % WATCH_TICKS == 0) broadcast(p, held, "powerup_track");
    }

    public static void stop(ServerPlayer p, boolean drained) {
        var held = HELD.remove(p);
        FINISHER.remove(p);
        if (held == null) return;
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED);
        long time = now(p);
        var d = PlayerStore.INSTANCE.magic(p);
        d.setLost(d.lost().withPowerUp(d.lost().equippedPowerup(), time + COOLDOWN));
        if (drained) {
            DRAINED_UNTIL.put(p, time + DRAINED);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DRAINED, 0));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DRAINED, 0));
        }
        broadcast(p, held, "powerup_end");
        ModNetwork.sync(p);
    }

    static float damage(ServerPlayer p, LivingEntity target) {
        var mods = mods(p);
        float bonus = mods.damage();
        if (mods.demonDamage() > 0 && SlayerPassives.slays(target, SlayerPassives.DEMONS))
            bonus += mods.demonDamage();
        return 1 + bonus;
    }

    static double defense(DamageSource source, double reduction) {
        return source.getEntity() instanceof ServerPlayer p ? reduction * (1 - mods(p).defensePierce()) : reduction;
    }

    static double range(ServerPlayer p, MoveDef move) {
        boolean roar = move.behavior().flag("clash_roar", false) || move.id().endsWith("_dragons_roar");
        return roar ? move.range() * (1 + mods(p).roarRange()) : move.range();
    }

    static float iceSlow(ServerPlayer p, MoveDef move) {
        return move.element().equals("ice") ? 1 + mods(p).iceSlow() : 1;
    }

    public static void writeState(ServerPlayer p, MagicData data, CompoundTag tag) {
        var held = HELD.get(p);
        tag.putString("powerup_equipped", data.lost().equippedPowerup());
        tag.putLong("powerup_ready", data.lost().powerupReady());
        tag.putInt("slayer_generation", data.lost().generation());
        tag.putLong("powerup_drained", DRAINED_UNTIL.getOrDefault(p, 0L));
        // Pick 4 (Dec 13, round 2): the Forms tab shows when the daily feast is back.
        tag.putLong("powerup_feast", data.lost().feastReady());
        if (held != null && active(p)) {
            tag.putString("powerup_active", held.id());
            tag.putFloat("powerup_drain", held.def().drainPerSec());
        }
    }

    static void track(ServerPlayer viewer, ServerPlayer owner) {
        var held = HELD.get(owner);
        if (held != null && active(owner))
            ModNetwork.sendEffect(viewer, effect(owner, held, "powerup_track"));
    }

    private static CompoundTag effect(ServerPlayer owner, Held held, String phase) {
        var tag = new CompoundTag();
        tag.putString("phase", phase);
        tag.putInt("owner", owner.getId());
        tag.putString("powerup", held.id());
        tag.putString("school", held.school().id);
        return tag;
    }

    private static void broadcast(ServerPlayer owner, Held held, String phase) {
        var tag = effect(owner, held, phase);
        for (var viewer : owner.serverLevel().players()) {
            if (viewer.distanceToSqr(owner) <= 64 * 64) ModNetwork.sendEffect(viewer, tag);
        }
    }
}
