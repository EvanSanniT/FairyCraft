package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.TravelModes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Step 2.20 (Evan, Dec 12): Heavenly Body's Meteor, Card Glide and Doll Ride hover a little above the ground and
 * float up ledges up to one block high, the way a horse steps up, instead of walking. Also Wind Ride's air jump and
 * Water Ride skating on water.
 *
 * <p>Players move themselves in Minecraft, so this runs on the mage's own game, before their move each tick: it
 * looks for the ground under the body and a little ahead (where they are heading), then eases them toward
 * {@link TravelModes#hover} blocks above the highest ground within one step. A wall taller than a step is left
 * alone, and over a real drop they fall as usual. Everyone else sees the real position the server passes on, so
 * the hover shows on every screen with no extra packets. While hovering the mage counts as standing for walking
 * speed and jumping, so the form's speed bonus still applies and space still jumps.
 */
final class HoverMotion {
    private HoverMotion() {}

    /** How far below the hover we still look for ground; past this the mage simply falls. */
    static final double PROBE = 2.0;
    /** How quickly the hover catches up with its height (a share of the gap a tick), and its speed limits. */
    static final double RISE = .45, SINK = .4, MAX_RISE = .42, MAX_SINK = .45;

    /** Wind Ride's air jump: how hard it lifts, and whether it is spent until the mage lands. */
    static final double AIR_JUMP = .55, AIR_JUMP_PUSH = 1.15;
    private static boolean jumpWasDown, airJumpSpent;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        String look = TravelFx.kind(p.getId());
        boolean jump = p.input != null && p.input.jumping, fresh = jump && !jumpWasDown;
        jumpWasDown = jump;
        if (p.onGround()) airJumpSpent = false;
        if (p.isSpectator() || p.getAbilities().flying || p.isFallFlying() || p.isPassenger()) return;
        if ("ride".equals(look)) {
            airJump(p, fresh);
            return;
        }
        if (TravelModes.skatesOnWater(look)) {
            skate(p);
            return;
        }
        double hover = TravelModes.hover(look);
        if (hover <= 0 || p.isInWater() || p.isInLava() || p.onClimbable()) return;
        double top = groundTop(p, hover);
        if (Double.isNaN(top)) return;
        double err = top + hover - p.getY();
        Vec3 v = p.getDeltaMovement();
        double vy;
        if (err > 0) {
            // Below the hover (or a ledge ahead): float up, never cutting a jump short.
            vy = Math.max(v.y, Math.min(MAX_RISE, err * RISE + .04));
        } else if (v.y > .05) {
            // Still rising from a jump: let it arc.
            return;
        } else {
            vy = Math.max(-MAX_SINK, err * SINK);
        }
        p.setDeltaMovement(v.x, vy, v.z);
        // Close to the hover height counts as standing: ground speed (so the form's speed bonus works) and jumps.
        if (err > -.25) p.setOnGround(true);
        p.resetFallDistance();
    }

    /**
     * Step 2.20 (Evan picked it, Dec 12): Wind Ride gets one air jump. Press jump again in the air and the wind
     * lifts the mage once more, pushing them a little along the way they drift; it comes back on landing.
     * Everyone sees the lift and its wind burst (TravelFx spots the sudden rise).
     */
    private static void airJump(LocalPlayer p, boolean fresh) {
        if (!fresh || airJumpSpent || p.onGround() || p.isInWater() || p.onClimbable()) return;
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x * AIR_JUMP_PUSH, Math.max(v.y, AIR_JUMP), v.z * AIR_JUMP_PUSH);
        p.resetFallDistance();
        airJumpSpent = true;
    }

    /**
     * Step 2.20 (Evan picked it, Dec 12): Water Ride skates on top of water like it's ice; since Dec 13 High Speed:
     * Run does too (Evan: "highspeed should run on water"). The mage is held just
     * above the surface and counts as standing, so the form's speed bonus applies; sneak to sink in and swim (the
     * dolphin's grace is still there). Never touches terrain: no block is placed.
     */
    private static void skate(LocalPlayer p) {
        if (p.isShiftKeyDown() || p.isInLava()) return;
        var level = p.level();
        var pos = net.minecraft.core.BlockPos.containing(p.getX(), p.getY() + .6, p.getZ()).mutable();
        double surface = Double.NaN;
        for (int i = 0; i < 3; i++, pos.move(net.minecraft.core.Direction.DOWN)) {
            var fluid = level.getFluidState(pos);
            if (fluid.is(net.minecraft.tags.FluidTags.WATER)
                    && !level.getFluidState(pos.above()).is(net.minecraft.tags.FluidTags.WATER)) {
                surface = pos.getY() + fluid.getHeight(level, pos);
                break;
            }
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return; // solid ground first
        }
        if (Double.isNaN(surface)) return;
        double err = surface + SKATE_LIFT - p.getY();
        if (err < -.9 || err > 1.2) return;
        Vec3 v = p.getDeltaMovement();
        if (err < 0 && v.y > .05) return; // mid-jump
        p.setDeltaMovement(v.x, Math.clamp(err * .5, -.3, .35), v.z);
        if (err > -.25) p.setOnGround(true);
        p.resetFallDistance();
    }

    /** How far above the water Water Ride holds the feet (clear of the water, so it isn't swimming). */
    static final double SKATE_LIFT = .05;

    /**
     * The highest ground under the body's corners and centre and one stride ahead, at most a step above the ground
     * the mage hovers over now; NaN if there is none within {@link #PROBE} blocks below.
     */
    static double groundTop(LocalPlayer p, double hover) {
        var box = p.getBoundingBox();
        double base = p.getY() - hover, x = p.getX(), z = p.getZ(), half = (box.maxX - box.minX) / 2 - .05;
        double top = Double.NaN;
        double[][] spots = {{x, z}, {x - half, z - half}, {x + half, z - half}, {x - half, z + half},
                {x + half, z + half}, null};
        // Where the mage is heading: their keys (velocity drops to nothing against a ledge), else their drift.
        double ax = 0, az = 0;
        if (p.input != null && (p.input.forwardImpulse != 0 || p.input.leftImpulse != 0)) {
            double yaw = Math.toRadians(p.getYRot()), f = p.input.forwardImpulse, l = p.input.leftImpulse;
            ax = l * Math.cos(yaw) - f * Math.sin(yaw);
            az = f * Math.cos(yaw) + l * Math.sin(yaw);
        } else {
            ax = p.getDeltaMovement().x;
            az = p.getDeltaMovement().z;
        }
        double al = Math.hypot(ax, az);
        if (al > 1e-4) spots[5] = new double[] {x + ax / al * (half + .5), z + az / al * (half + .5)};
        for (double[] s : spots) {
            if (s == null) continue;
            Vec3 from = new Vec3(s[0], base + TravelModes.HOVER_STEP + .01, s[1]);
            Vec3 to = new Vec3(s[0], base - PROBE, s[1]);
            var hit = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            // Starting inside a block means a wall taller than a step there: not ground to float onto.
            if (hit.getType() == HitResult.Type.MISS || hit.isInside()) continue;
            double y = hit.getLocation().y;
            if (Double.isNaN(top) || y > top) top = y;
        }
        return top;
    }
}
