package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 4.13 (Requip revamp): ~0.35s ("Requip moment") flash of light + snapping armour plates +
 * crisp pixel sparks in the drawn armour's palette. Purely client-side visual effect; changes no terrain.
 */
final class RequipFx {
    private RequipFx() {}

    static final int DURATION = 7;

    private record Swap(int owner, int primary, int accent, long start) {}

    private static final Map<Integer, Swap> SWAPS = new HashMap<>();
    private static final FxPose POSE = new FxPose();
    private static final FxMesh PLATE = Primitives.slab(1, 1, 1);
    private static final FxMesh RING = Primitives.ring(1, .06, 20, 3);
    private static final FxParticles.Style SPARK = new FxParticles.Style(
            SchoolFx.SWORD_MAGIC, .13, .45, .05, .003f, .86f, .14f, 6, 9, FxParticles.Sprite.SPARK, -1);

    static void clear() {
        SWAPS.clear();
    }

    static boolean idle() {
        return SWAPS.isEmpty();
    }

    static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        start(t.getInt("owner"), t.getString("armour"), mc.level.getGameTime(), true);
    }

    static void benchStart(int owner, String armourId, long atTick) {
        start(owner, armourId, atTick, false);
    }

    private static void start(int owner, String armourId, long tick, boolean playSound) {
        int[] cols = RequipModels.COLOURS.getOrDefault(armourId, new int[]{0xCFD8E4, 0xEEF6FF});
        int primary = cols[0];
        int accent = cols[1];
        SWAPS.put(owner, new Swap(owner, primary, accent, tick));
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var entity = mc.level.getEntity(owner);
        if (entity == null) return;
        Vec3 c = entity.position().add(0, 1.0, 0);
        int burstCount = LedgerEffects.low() ? 4 : 12;
        double dist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(c);
        boolean mine = mc.player != null && mc.player.getId() == owner;
        MagicFx.PARTICLES.burst(SPARK, burstCount, c.x, c.y, c.z, 0, .06, 0, dist, owner, tick, mine, false, accent);
        if (playSound) {
            mc.level.playLocalSound(c.x, c.y, c.z, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.7f, 1.35f, false);
        }
    }

    static void draw(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || SWAPS.isEmpty()) return;
        long now = mc.level.getGameTime();
        SWAPS.entrySet().removeIf(e -> now - e.getValue().start >= DURATION || mc.level.getEntity(e.getKey()) == null);
        int drawn = 0;
        for (var e : SWAPS.entrySet()) {
            var entity = mc.level.getEntity(e.getKey());
            if (entity == null || entity.isInvisible() || !FxBudget.inRange(entity.position().distanceTo(camera))) continue;
            if (++drawn > FxBudget.SHAPES) break;
            Swap s = e.getValue();
            double u = Math.clamp((now - s.start + partial) / (double) DURATION, 0.0, 1.0);
            Vec3 base = entity.getPosition(partial).subtract(camera);

            // 1. Expanding light flash ring around torso (brightest at start, snapping tight by end)
            double ringRadius = 0.45 + 0.55 * Math.sin(u * Math.PI);
            float alpha = (float) Math.max(0.08, (1.0 - u) * 0.85);
            POSE.origin(base.x, base.y + 0.95, base.z).aim(0, 1, 0).scale(ringRadius);
            MeshFx.glow(RING, POSE, Materials.argb(alpha, s.accent), canvas.glow());

            // 2. Four chamfered plates snapping from 0.55 blocks outward onto torso/shoulders
            double pull = (1.0 - u) * (1.0 - u) * 0.55;
            double plateScale = 0.22 * (1.0 - u * 0.35);
            int argb = Materials.argb((float) Math.max(0.25, 1.0 - u * 0.75), s.primary);
            Vec3[] offsets = {
                    new Vec3(0, 1.15, -0.32 - pull),
                    new Vec3(0, 1.15, 0.32 + pull),
                    new Vec3(-0.38 - pull, 1.32, 0),
                    new Vec3(0.38 + pull, 1.32, 0)
            };
            for (Vec3 off : offsets) {
                POSE.origin(base.x + off.x, base.y + off.y, base.z + off.z)
                        .scale(plateScale, plateScale * 1.4, plateScale * 0.45);
                MeshFx.glow(PLATE, POSE, argb, canvas.glow());
            }
        }
    }
}
