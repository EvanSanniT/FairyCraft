package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.world.edolas.EdolasSpawn;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Spatial blink behavior: teleports behind a locked foe and strikes ({@code behind_target}),
 * or blinks self / swaps an ally out of danger ({@code rescue}).
 */
public final class BlinkBehavior implements SpellBehavior {
    private record Mark(ResourceKey<Level> level, Vec3 position, long until) {}

    private final WeakHashMap<ServerPlayer, Map<String, Mark>> marks = new WeakHashMap<>();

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

        if (b.flag("dodge", false)) {
            ctx.grantDodgePass(b.integer("pass_through_ticks", com.arcaneguilds.magic.MovementSpells.DEFAULT_PASS_THROUGH_TICKS));
            Vec3 moveDir = "back".equals(kind) ? ctx.flatDir().scale(-1) : DashBehavior.dodgeVector(ctx);
            Vec3 start = ctx.caster().position();
            ctx.clearPins(ctx.caster());
            Vec3 feet = start.add(0, 0.2, 0);
            Vec3 stop = ctx.clip(feet, feet.add(moveDir.scale(range)));
            ctx.dashCaster(moveDir, Math.max(0, feet.distanceTo(stop) - 0.6));
            ctx.liftCaster(b.num("lift", 0.0));
            Vec3 dest = ctx.caster().position();
            Vec3 to = dest.distanceToSqr(start) > 0.04 ? dest.add(0, 1, 0) : start.add(moveDir.scale(range)).add(0, 1, 0);
            ctx.fx("strike", start.add(0, 1, 0), to, b.integer("duration_ticks", 12), Math.max(0.8, ctx.netRadius()));
            return true;
        }

        if ("waystone".equals(kind)) return waystone(ctx, range);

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

        if ("back".equals(kind)) {
            // Step 2.7 Direct Line: Recall: warp straight back, away from where you face.
            Vec3 start = ctx.caster().position();
            ctx.clearPins(ctx.caster());
            Vec3 back = ctx.flatDir().scale(-1);
            Vec3 feet = start.add(0, 0.2, 0);
            Vec3 stop = ctx.clip(feet, feet.add(back.scale(range)));
            ctx.dashCaster(back, Math.max(0, feet.distanceTo(stop) - 0.6));
            ctx.fx("guard", start.add(0, 1, 0), ctx.caster().position().add(0, 1, 0), 14, ctx.netRadius());
            return true;
        }

        Vec3 end = ctx.clip(eye, eye.add(dir.scale(range)));
        LivingEntity target = ctx.firstIn(eye, end, b.num("width", 0.75));
        Vec3 from = eye;
        if ("drop".equals(kind)) {
            // Step 2.7 Direct Line: Drop: warp a foe a few blocks up and let it fall.
            if (target == null) return false;
            Vec3 up = target.position().add(0, b.num("lift", 4.0), 0);
            Vec3 clear = ctx.clip(target.position().add(0, 1, 0), up.add(0, 1, 0));
            Vec3 dest = new Vec3(up.x, Math.min(up.y, clear.y - 1.2), up.z);
            ctx.clearPins(target);
            ctx.teleportEntitySafe(target, dest);
            ctx.fx("strike", from, target.getBoundingBox().getCenter(), 12, 1);
            ctx.hit(target, ctx.move().damage());
            return true;
        }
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
            // Step 2.16 (playtest, Dec 10): a rookie Direct Line staggers its caster for a moment on landing;
            // the drawback goes at move Level 5.
            int slow = com.arcaneguilds.magic.progress.Mastery.selfSlowTicks(ctx.move(),
                    com.arcaneguilds.magic.progress.Mastery.level(ctx.data(), ctx.move()));
            if (slow > 0)
                ctx.caster().addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, slow, 1, false, false, true));
            return true;
        }

        ctx.dashCaster(ctx.flatDir(), Math.max(0, Math.min(range, eye.distanceTo(end) - 0.6)));
        ctx.fx("strike", from, ctx.caster().getEyePosition(), 10, 1);
        return true;
    }

    private boolean waystone(BehaviorContext ctx, double range) {
        var player = ctx.caster();
        var level = player.serverLevel();
        var here = player.position();
        int combatLock = ctx.params().integer("combat_lock_ticks", 0);
        boolean blink = combatLock > 0;
        if (blink && EdolasSpawn.foughtWithin(player, combatLock)) {
            player.displayClientMessage(Component.translatable("magic.arcaneguilds.blink_combat"), true);
            return false;
        }
        var playerMarks = marks.computeIfAbsent(player, ignored -> new HashMap<>());
        playerMarks.values().removeIf(mark -> mark.until() < ctx.now());
        String moveId = ctx.move().id();
        var mark = playerMarks.get(moveId);
        if (mark == null || !level.dimension().equals(mark.level())) {
            playerMarks.put(moveId, new Mark(level.dimension(), here, ctx.now() + 400));
            player.displayClientMessage(Component.translatable(blink ? "magic.arcaneguilds.blink_marked"
                    : "item.arcaneguilds.waystone_marked"), true);
            ctx.fx("guard", here.add(0, 1, 0), here.add(0, 1, 0), 14, ctx.netRadius());
            return true;
        }
        if (here.distanceToSqr(mark.position()) > range * range
                || !ctx.teleportEntitySafe(player, mark.position())) {
            player.displayClientMessage(Component.translatable(blink ? "magic.arcaneguilds.blink_blocked"
                    : "item.arcaneguilds.waystone_blocked"), true);
            return false;
        }
        playerMarks.remove(moveId);
        if (playerMarks.isEmpty()) marks.remove(player);
        ctx.clearPins(player);
        ctx.fx("guard", here.add(0, 1, 0), player.position().add(0, 1, 0), 14, ctx.netRadius());
        return true;
    }
}
