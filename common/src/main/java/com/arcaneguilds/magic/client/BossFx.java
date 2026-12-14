package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.world.edolas.boss.BossMark;
import com.arcaneguilds.world.edolas.boss.BossRules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * E3.7: the captains' area attacks ({@link BossMark}), drawn with the shared toolkit like any spell shape:
 * <ul>
 *   <li>Wave: a rose ring on the ground at the wave's current radius, with a paler inner ring, fading as it
 *   spreads.</li>
 *   <li>Slice: during the warning, a thin brass line on the ground; then a wall of three stacked blade beams (core
 *   and glow) that flickers and fades over its last half second.</li>
 * </ul>
 * Visual only; the server decides who is hit.
 */
final class BossFx {
    private BossFx() {}

    static final int ROSE = 0xE8507A, ROSE_LIGHT = 0xFFB3C7, BRASS = 0xD9B76A, BRASS_LIGHT = 0xFFF1C4;

    /** True when no wave or slice is around to draw (so the world pass can skip its setup). */
    static boolean idle() {
        var level = Minecraft.getInstance().level;
        if (level == null) return true;
        for (var e : level.entitiesForRendering()) if (e instanceof BossMark) return false;
        return true;
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        for (var e : level.entitiesForRendering()) {
            if (!(e instanceof BossMark m)) continue;
            Vec3 feet = m.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            Vec3 at = feet.subtract(camera);
            double age = m.tickCount + partial;
            canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                    net.minecraft.core.BlockPos.containing(feet.add(0, 1, 0)))));
            switch (m.kind()) {
                case WAVE -> {
                    double r = BossRules.WAVE_SPEED * age;
                    if (r > BossRules.WAVE_MAX) continue;
                    float fade = (float) (1 - 0.6 * r / BossRules.WAVE_MAX);
                    Impacts.ring(at.x, at.y + 0.08, at.z, r, BossRules.WAVE_BAND, ROSE, .85f * fade, canvas.glow());
                    Impacts.ring(at.x, at.y + 0.1, at.z, Math.max(0, r - 1.6), .5, ROSE_LIGHT, .45f * fade, canvas.glow());
                }
                case SLICE -> {
                    Vec3 dir = m.direction();
                    Vec3 end = at.add(dir.scale(BossRules.SLICE_LENGTH));
                    if (age < BossRules.SLICE_WARN) {
                        float a = (float) (.25 + .35 * age / BossRules.SLICE_WARN);
                        Trails.beam(at.x, at.y + 0.06, at.z, end.x, end.y + 0.06, end.z, .06, Materials.argb(a, BRASS), canvas.glow());
                        continue;
                    }
                    double left = BossRules.SLICE_LIFE - age;
                    float fade = (float) Math.clamp(left / 10, 0, 1);
                    if (fade <= 0) continue;
                    long step = (long) (age / 2);
                    for (double h : new double[]{0.35, 1.2, 2.05}) {
                        Trails.layeredBeam(at.x, at.y + h, at.z, end.x, end.y + h, end.z, .28 * fade,
                                BRASS_LIGHT, BRASS, false, step, 8, canvas.glow());  // takes RGB; fades by width
                    }
                }
            }
        }
    }
}
