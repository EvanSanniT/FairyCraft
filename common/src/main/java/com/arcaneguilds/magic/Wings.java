package com.arcaneguilds.magic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.function.Predicate;

/**
 * Satan Soul's wings fly (Evan, 2026-12-07): not creative flight, but winged flight lying flat,
 * built on the game's own gliding state (the elytra pose and physics) without an elytra. Jump in
 * the air to spread the wings, hold forward to beat them and speed up, hold jump to climb. It ends
 * on landing, in water, or when the form ends. Each loader's mixin asks {@link #active} so the
 * game keeps the glide going; the client adds the wing beats (WingsClient).
 */
public final class Wings {
    private Wings() {}

    private static Predicate<Player> client = p -> false;

    /** Set by the client: whether a player in the client's world wears Satan Soul now. */
    public static void client(Predicate<Player> form) {
        client = form;
    }

    /** Whether this entity has working wings right now. */
    public static boolean active(LivingEntity e) {
        if (!(e instanceof Player p)) return false;
        if (p.level().isClientSide) return client.test(p);
        return p instanceof ServerPlayer mage
                && (Casting.hasFormFlag(mage, "wings") || Casting.hasFormFlag(mage, "fly")
                || TravelModes.isActive(mage, TravelModes.Kind.GLIDE)
                || Exceeds.isCarrying(mage));
    }

    /** Whether a winged player may spread the wings now (in the air, not swimming or levitating). */
    public static boolean canTakeOff(Player p) {
        return !p.onGround()
                && !p.isFallFlying()
                && !p.isInWater()
                && !p.isPassenger()
                && !p.getAbilities().flying
                && !p.hasEffect(MobEffects.LEVITATION)
                && active(p);
    }

    /** Whether a flight in progress must stop (landed, in water, or the wings are gone). */
    public static boolean mustLand(Player p) {
        boolean grounded = p.onGround() && !(p instanceof ServerPlayer mage && Exceeds.launching(mage));
        return grounded || p.isInWater() || p.isPassenger() || p.hasEffect(MobEffects.LEVITATION);
    }
}
