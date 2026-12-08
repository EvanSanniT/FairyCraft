package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Contract implemented by each reusable server-side magic behavior in {@link BehaviorRegistry}.
 */
public interface SpellBehavior {
    String id();

    /**
     * Validates move-specific prerequisites at cast start (active form, target lock, floor clip).
     * Returns {@link PreCast#ok(LivingEntity, Vec3)} on success or an aborted result with a player hint.
     */
    default PreCast preCast(ServerPlayer p, MoveDef m, BehaviorDef b, LivingEntity lockedTarget, Vec3 aimedFloor,
                            String activeFormId, boolean finisherSpent) {
        return PreCast.ok(lockedTarget, aimedFloor);
    }

    /** True if this behavior ignores per-move cooldown checks on cast start (e.g. once-per-form finisher). */
    default boolean bypassesCooldown() {
        return false;
    }

    /**
     * Executes the move once its wind-up completes. Returns {@code true} when the move committed
     * and should spend Ethernano / start cooldown, or {@code false} if aborted with a hint.
     */
    boolean execute(BehaviorContext ctx);

    record PreCast(boolean allowed, String hint, LivingEntity target, Vec3 floor) {
        public static PreCast ok(LivingEntity target, Vec3 floor) {
            return new PreCast(true, null, target, floor);
        }

        public static PreCast deny(String hint) {
            return new PreCast(false, hint, null, null);
        }
    }
}
