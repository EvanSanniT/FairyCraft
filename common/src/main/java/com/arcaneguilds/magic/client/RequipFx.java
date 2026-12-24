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
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 4.13 (Requip revamp): ~0.35s ("Requip moment") flash of light + snapping armour plates +
 * crisp pixel sparks in the drawn armour's palette, plus per-armour ambient show effects:
 * Heaven's Wheel circling swords and Black Wing dark-feather dash trails. Purely client-side; changes no terrain.
 */
final class RequipFx {
    private RequipFx() {}

    static final int DURATION = 7;
    private static final String HEAVENS_WHEEL = "arcaneguilds:armor_heavens_wheel";
    private static final String BLACK_WING = "arcaneguilds:armor_black_wing";
    private static final int FEATHER_LIFE = 10;

    private record Swap(int owner, int primary, int accent, long start) {}
    private record Feather(Vec3 pos, Vec3 dir, long start, int owner) {}

    private static final Map<Integer, Swap> SWAPS = new HashMap<>();
    private static final List<Feather> FEATHERS = new ArrayList<>();
    private static final Map<Integer, Long> LAST_FEATHER = new HashMap<>();
    private static final FxPose POSE = new FxPose();
    private static final FxMesh PLATE = Primitives.slab(1, 1, 1);
    private static final FxMesh RING = Primitives.ring(1, .06, 20, 3);
    private static final FxMesh SWORD_BLADE = Primitives.blade(.92, .11, .035);
    private static final FxMesh SWORD_GUARD = Primitives.slab(.28, .055, .06);
    private static final FxMesh SWORD_HILT = Primitives.slab(.05, .24, .05);
    private static final FxMesh FEATHER_MESH = Primitives.petal(.42, .13, .025);
    private static final FxParticles.Style SPARK = new FxParticles.Style(
            SchoolFx.SWORD_MAGIC, .13, .45, .05, .003f, .86f, .14f, 6, 9, FxParticles.Sprite.SPARK, -1);
    private static final FxParticles.Style BLACK_PLUME = new FxParticles.Style(
            SchoolFx.SWORD_MAGIC, .11, .42, .06, -.01f, .9f, .16f, 8, 12, FxParticles.Sprite.SHARD, 0x3D1E5A);

    static void clear() {
        SWAPS.clear();
        FEATHERS.clear();
        LAST_FEATHER.clear();
    }

    static boolean idle() {
        return SWAPS.isEmpty() && FEATHERS.isEmpty();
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
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        SWAPS.entrySet().removeIf(e -> now - e.getValue().start >= DURATION || mc.level.getEntity(e.getKey()) == null);
        FEATHERS.removeIf(f -> now - f.start >= FEATHER_LIFE);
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
        // Per-armour ambient show effects driven by what each player is wearing right now.
        double age = now + partial;
        for (var re : GearLook.requips().entrySet()) {
            int id = re.getKey();
            String armourId = RequipWorn.worn(id);
            if (!HEAVENS_WHEEL.equals(armourId) && !BLACK_WING.equals(armourId)) continue;
            Entity entity = mc.level.getEntity(id);
            if (entity == null || entity.isInvisible() || entity.isSpectator()) continue;
            double dist = entity.position().distanceTo(camera);
            if (!FxBudget.inRange(dist)) continue;
            if (HEAVENS_WHEEL.equals(armourId)) {
                if (LedgerEffects.ownFirstPerson(entity)) continue;
                if (++drawn > FxBudget.SHAPES) break;
                drawHeavensWheelSwords(canvas, entity, camera, partial, age,
                        FxCanvas.magicLight(LevelRenderer.getLightColor(mc.level, BlockPos.containing(entity.position().add(0, 1, 0)))));
            } else if (BLACK_WING.equals(armourId)) {
                double dx = entity.getX() - entity.xo, dz = entity.getZ() - entity.zo;
                double speed = Math.hypot(dx, dz);
                if (speed > 0.14 && now - LAST_FEATHER.getOrDefault(id, -100L) >= (LedgerEffects.low() ? 4 : 2)) {
                    LAST_FEATHER.put(id, now);
                    Vec3 back = new Vec3(-dx, 0, -dz).normalize();
                    Vec3 right = new Vec3(-back.z, 0, back.x);
                    int n = LedgerEffects.low() ? 1 : 2;
                    for (int i = 0; i < n; i++) {
                        double side = (i == 0 ? -1 : 1) * (0.28 + 0.18 * ((now + i) % 3) * 0.5);
                        Vec3 at = entity.position().add(0, 1.05 + 0.25 * Math.sin(age * .4 + i * 2.1), 0)
                                .add(back.scale(0.35)).add(right.scale(side));
                        if (FEATHERS.size() >= 64) FEATHERS.removeFirst();
                        FEATHERS.add(new Feather(at, back.add(right.scale(side * 0.35)).add(0, 0.22, 0).normalize(), now, id));
                    }
                    boolean mine = mc.player != null && mc.player.getId() == id;
                    MagicFx.PARTICLES.burst(BLACK_PLUME, LedgerEffects.low() ? 1 : 3,
                            entity.getX() + back.x * 0.35, entity.getY() + 1.1, entity.getZ() + back.z * 0.35,
                            back.x * 0.08, 0.04, back.z * 0.08, dist, id, now, mine, false, 0x3D1E5A);
                }
            }
        }
        // Render drifting Black Wing feathers.
        for (Feather f : FEATHERS) {
            if (f.pos.distanceTo(camera) > 48 || ++drawn > FxBudget.SHAPES) break;
            double u = Math.clamp((now - f.start + partial) / (double) FEATHER_LIFE, 0.0, 1.0);
            Vec3 p = f.pos.add(f.dir.scale(u * 0.65)).add(0, -u * u * 0.22, 0).subtract(camera);
            POSE.origin(p.x, p.y, p.z).aim(f.dir.x, f.dir.y, f.dir.z).roll(u * 2.4 + f.owner)
                    .scale(1.0 - u * 0.45);
            int light = FxCanvas.magicLight(LevelRenderer.getLightColor(mc.level, BlockPos.containing(f.pos)));
            float alpha = (float) Math.max(0.15, 1.0 - u * 0.85);
            int lit = Materials.argb(alpha, 0x2B193D);
            int shade = Materials.argb(alpha, 0x120A1B);
            MeshFx.body(FEATHER_MESH, POSE, Materials.Tile.STEEL, lit, shade, light, canvas.translucent());
            MeshFx.outline(FEATHER_MESH, POSE, MeshFx.outlineWidth(0.015f, POSE), Materials.INK, canvas.ink());
            MeshFx.glow(FEATHER_MESH, POSE, Materials.argb(alpha * 0.35f, 0x8F4FD6), canvas.glow());
        }
    }

    /** Eight cel-shaded steel blades orbiting in a tilted halo behind Heaven's Wheel (four on reduced motion). */
    private static void drawHeavensWheelSwords(FxCanvas canvas, Entity owner, Vec3 camera, float partial,
                                               double age, int light) {
        float yawDeg = owner instanceof LivingEntity living
                ? Mth.lerp(partial, living.yBodyRotO, living.yBodyRot) : owner.getYRot();
        double yaw = Math.toRadians(yawDeg);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 center = owner.getPosition(partial).subtract(camera)
                .add(0, 1.38 + 0.04 * Math.sin(age * 0.12), 0)
                .subtract(forward.scale(0.72));
        int count = LedgerEffects.low() ? 4 : 8;
        double radius = 1.38;
        double spin = age * 0.065;
        for (int i = 0; i < count; i++) {
            double theta = spin + (Math.PI * 2.0 * i) / count;
            double ox = Math.cos(theta) * radius;
            double oy = Math.sin(theta) * radius * 0.88 + 0.1;
            Vec3 radial = right.scale(Math.cos(theta)).add(up.scale(Math.sin(theta))).normalize();
            Vec3 dir = radial.subtract(forward.scale(0.18)).normalize();
            Vec3 hiltPos = center.add(radial.scale(radius * 0.72)).add(0, 0.1, 0);
            Vec3 bladePos = hiltPos.add(dir.scale(0.2));
            Vec3 guardPos = hiltPos.add(dir.scale(0.14));
            POSE.origin(bladePos.x, bladePos.y, bladePos.z).aim(dir.x, dir.y, dir.z).roll(0).scale(0.72);
            MeshFx.body(SWORD_BLADE, POSE, Materials.Tile.STEEL, 0xFFE6EEF8, 0xFF7B8CA3, light, canvas.solid());
            MeshFx.outline(SWORD_BLADE, POSE, MeshFx.outlineWidth(0.018f, POSE), Materials.INK, canvas.ink());
            MeshFx.glow(SWORD_BLADE, POSE, Materials.argb(0.28f, 0xC8E4FF), canvas.glow());
            POSE.origin(guardPos.x, guardPos.y, guardPos.z).aim(dir.x, dir.y, dir.z).roll(0).scale(0.72);
            MeshFx.body(SWORD_GUARD, POSE, Materials.Tile.STEEL, 0xFFE6C86E, 0xFF9E7B23, light, canvas.solid());
            MeshFx.outline(SWORD_GUARD, POSE, MeshFx.outlineWidth(0.016f, POSE), Materials.INK, canvas.ink());
            POSE.origin(hiltPos.x, hiltPos.y, hiltPos.z).aim(dir.x, dir.y, dir.z).roll(0).scale(0.72);
            MeshFx.body(SWORD_HILT, POSE, Materials.Tile.FUR, 0xFF42526B, 0xFF202A3A, light, canvas.solid());
        }
    }
}
