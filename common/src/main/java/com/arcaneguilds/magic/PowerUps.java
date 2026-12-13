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

    private record Held(String id, School school, PowerUpDef def) {}
    private static final Map<ServerPlayer, Held> HELD = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> DRAINED_UNTIL = new WeakHashMap<>();

    private PowerUps() {}

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    public static boolean active(ServerPlayer p) {
        var held = HELD.get(p);
        return held != null && p.isAlive() && !p.isSpectator()
                && PlayerStore.INSTANCE.magic(p).school == held.school();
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
            stop(p, true);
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

        var held = new Held(id, d.school, def);
        HELD.put(p, held);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && def.mods().speed() > 0) {
            speed.removeModifier(SPEED);
            speed.addTransientModifier(new AttributeModifier(SPEED, def.mods().speed(),
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        broadcast(p, held, "powerup_start");
        ModNetwork.sync(p);
        return true;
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
