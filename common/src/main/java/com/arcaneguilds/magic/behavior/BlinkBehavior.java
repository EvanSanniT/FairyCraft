package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Spatial blink behavior: teleports behind a locked foe and strikes ({@code behind_target}),
 * or blinks self / swaps an ally out of danger ({@code rescue}).
 */
public final class BlinkBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.BLINK;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        double range = Math.max(1.0, ctx.move().range());
        String kind = b.text("kind", "behind");
        Vec3 eye = ctx.eye(), dir = ctx.look();

        if ("rescue".equals(kind)) {
            Vec3 end = ctx.clip(eye, eye.add(dir.scale(range)));
            LivingEntity ally = b.flag("swap_ally", true) ? ctx.firstAllyIn(eye, end, b.num("width", 1.2)) : null;
            Vec3 casterStart = ctx.caster().position();
            if (ally != null) {
                Vec3 allyPos = ally.position();
                ctx.clearPins(ally);
                ctx.clearPins(ctx.caster());
                ctx.teleportEntitySafe(ally, casterStart);
                ctx.teleportEntitySafe(ctx.caster(), allyPos);
                ctx.fx("guard", casterStart.add(0, 1, 0), allyPos.add(0, 1, 0), 14, ctx.netRadius());
                return true;
            }
            ctx.clearPins(ctx.caster());
            Vec3 flat = ctx.flatDir();
            double safeReach = Math.max(0, Math.min(range, eye.distanceTo(end) - 0.6));
            ctx.dashCaster(flat, safeReach);
            Vec3 dest = ctx.caster().position();
            ctx.fx("guard", casterStart.add(0, 1, 0), dest.add(0, 1, 0), 14, ctx.netRadius());
            return true;
        }

        Vec3 end = ctx.clip(eye, eye.add(dir.scale(range)));
        LivingEntity target = ctx.firstIn(eye, end, b.num("width", 0.75));
        Vec3 from = eye;
        if (target != null) {
            Vec3 aimHorizontal = target.position().subtract(ctx.caster().position());
            Vec3 stepDir = new Vec3(aimHorizontal.x, 0, aimHorizontal.z);
            stepDir = stepDir.lengthSqr() < 1e-4 ? ctx.flatDir() : stepDir.normalize();
            double behindDist = b.num("behind_offset", 1.5);
            Vec3 behind = target.position().add(stepDir.scale(behindDist));
            if (!ctx.teleportEntitySafe(ctx.caster(), behind)) {
                Vec3 inFront = target.position().subtract(stepDir.scale(1.1));
                ctx.teleportEntitySafe(ctx.caster(), inFront);
            }
            ctx.caster().lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            Vec3 impact = target.getBoundingBox().getCenter();
            ctx.fx("strike", from, impact, 12, 1);
            ctx.hit(target, ctx.move().damage());
            return true;
        }

        ctx.dashCaster(ctx.flatDir(), Math.max(0, Math.min(range, eye.distanceTo(end) - 0.6)));
        ctx.fx("strike", from, ctx.caster().getEyePosition(), 10, 1);
        return true;
    }
}
