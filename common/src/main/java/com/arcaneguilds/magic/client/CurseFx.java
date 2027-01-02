package com.arcaneguilds.magic.client;

import com.arcaneguilds.curse.Curse;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** A waking cursed treasure hovers by its owner's shoulder, the crown over the head, and looks where they look. */
final class CurseFx {
    private CurseFx() {}

    /** The server says so every two seconds. */
    private static final int LASTS = 50;

    private record Worn(Curse curse, int born, int told) {}

    private static final Map<Integer, Worn> WORN = new HashMap<>();
    private static final Matrix4f VIEW = new Matrix4f();
    private static final FxParticles.Style WISP = new FxParticles.Style(SchoolFx.CELESTIAL_SPIRIT, .015, .45, 1, 0, 1, .16f, 18, 26, Sprite.GLINT, 0xFFFFFF);
    private static Level world;
    private static int ticks;

    static void receive(CompoundTag t) {
        var c = Curse.of(t.getString("curse"));
        if (c == null) return;
        var old = WORN.get(t.getInt("owner"));
        WORN.put(t.getInt("owner"), new Worn(c, old == null || old.curse != c ? ticks : old.born, ticks));
    }

    static boolean idle() {
        return WORN.isEmpty();
    }

    static void tick(Minecraft mc) {
        ticks++;
        if (mc.level != world) {
            WORN.clear();
            world = mc.level;
        }
        if (mc.level == null) return;
        WORN.entrySet().removeIf(e -> ticks - e.getValue().told > LASTS);
        if (LedgerEffects.low()) return;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        for (var e : WORN.entrySet()) {
            if (!(world.getEntity(e.getKey()) instanceof LivingEntity owner) || hidden(mc, owner) || world.random.nextInt(9) > 0) continue;
            var at = place(owner, e.getValue().curse, ticks, 1);
            if (at.distanceToSqr(eye) > 24 * 24) continue;
            var r = world.random;
            MagicFx.PARTICLES.burst(WISP, 1, at.x + (r.nextDouble() - .5) * .4, at.y + r.nextDouble() * .4, at.z + (r.nextDouble() - .5) * .4, 0, 0, 0, eye.distanceTo(at),
                    -7300 - owner.getId(), e.getValue().born, owner == mc.player, false, 0xB06CF0);
        }
    }

    private static boolean hidden(Minecraft mc, LivingEntity owner) {
        return owner.isInvisible() || owner.isSpectator() || owner == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static Vec3 place(LivingEntity owner, Curse c, double t, float partial) {
        double yaw = Math.toRadians(net.minecraft.util.Mth.rotLerp(partial, owner.yBodyRotO, owner.yBodyRot)), bob = Math.sin(t * .1) * .05;
        if (c == Curse.CROWN) return owner.getPosition(partial).add(0, owner.getBbHeight() + .22 + bob, 0);
        double side = .72, back = .22;
        return owner.getPosition(partial).add(-Math.cos(yaw) * side + Math.sin(yaw) * back, owner.getBbHeight() * .78 + bob, -Math.sin(yaw) * side - Math.cos(yaw) * back);
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (WORN.isEmpty() || world == null) return;
        var mc = Minecraft.getInstance();
        for (var e : WORN.entrySet()) {
            var w = e.getValue();
            var model = VoxelModel.get("curse", w.curse.id());
            if (!(world.getEntity(e.getKey()) instanceof LivingEntity owner) || model == null || hidden(mc, owner)) continue;
            double t = ticks + partial;
            Vec3 at = place(owner, w.curse, t, partial), p = at.subtract(camera);
            if (!FxBudget.inRange(p.length())) continue;
            float size = (float) Math.clamp((t - w.born) / 10, .01, 1) * (w.curse == Curse.CROWN ? .62f : .5f);
            model.reset();
            var stack = new PoseStack();
            canvas.copyPose(stack);
            stack.last().pose().invert(VIEW);
            stack.translate(p.x, p.y, p.z);
            stack.mulPose(Axis.YP.rotationDegrees(180 - owner.getViewYRot(partial)));
            stack.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(t * .07) * 7));
            stack.scale(-size, -size, size);
            stack.translate(0, -1.5, 0);
            SpiritFx.draw(model, stack, LevelRenderer.getLightColor(world, net.minecraft.core.BlockPos.containing(at)), 0xFFFFFF, 1, false);
            if (p.length() < 24 && com.arcaneguilds.magic.client.fx.Warmth.inked()) model.ink(stack, VIEW, canvas, .016f);
        }
    }
}
