package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.world.edolas.Edolas;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;

/**
 * Edolas ground haze: near the ground the terrain fog closes in (it ends at about 40% of the render distance, so the
 * woods fade into pale green), and it thins out as you climb, back to vanilla about 40 blocks above the ground (so
 * the skyline from the islands and from a sky skiff stays clear). Indoors there is none. Called by each loader's FogRenderer mixin after
 * vanilla (and the loader's fog event) has set the fog.
 */
public final class EdolasFog {
    private EdolasFog() {}

    /** Full haze within this many blocks of the ground, none above FADE_TOP. */
    static final float FULL_BELOW = 4, FADE_TOP = 40;
    /** At full haze the fog ends at this share of the render distance (never nearer than MIN_END blocks). */
    static final float END_SHARE = 0.4F, MIN_END = 40, START_SHARE = 0.02F;

    private static float haze = -1;
    private static long last;

    /** How thick the haze is at a height above the ground (0..1). */
    public static float target(double aboveGround) {
        return Mth.clamp(1 - (float) (aboveGround - FULL_BELOW) / (FADE_TOP - FULL_BELOW), 0, 1);
    }

    /** The haze last applied (0..1), for the bench. */
    public static float haze() {
        return Math.max(0, haze);
    }

    public static void apply(Camera camera, FogRenderer.FogMode mode, float far) {
        var mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.dimension() != Edolas.LEVEL && mode == FogRenderer.FogMode.FOG_TERRAIN) RiftSky.apply(far);  // E4.3
        if (mc.level == null || mc.level.dimension() != Edolas.LEVEL || mode != FogRenderer.FogMode.FOG_TERRAIN) return;
        if (camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS)))
            return;
        // The fog takes the painted sky's horizon colour where the camera looks, so far land melts into the sky.
        var look = camera.getLookVector();
        float[] sky = EdolasSky.fogColour(mc.level.getTimeOfDay(1F), mc.level.getRainLevel(1F), look.x(), look.z());
        RenderSystem.setShaderFogColor(sky[0], sky[1], sky[2], RenderSystem.getShaderFogColor()[3]);
        var pos = camera.getPosition();
        // The client only has the MOTION_BLOCKING and WORLD_SURFACE heightmaps. Under a canopy this reads the
        // treetops, so the haze is full there too.
        int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(pos.x), Mth.floor(pos.z));
        // Indoors (no sky overhead: buildings, caves) the haze stays out, so halls and tunnels keep their depth.
        boolean outdoors = mc.level.canSeeSky(net.minecraft.core.BlockPos.containing(pos));
        float want = outdoors ? target(pos.y - ground) : 0;
        long now = System.nanoTime();
        float dt = haze < 0 ? 1 : Math.min(1, (now - last) / 1e9F);
        last = now;
        haze = haze < 0 ? want : haze + (want - haze) * (1 - (float) Math.exp(-dt * 1.5));  // ease over ~1 s
        if (haze < 0.01F) return;
        float end = Math.min(far, Math.max(MIN_END, far * END_SHARE));
        float start = end * START_SHARE;
        RenderSystem.setShaderFogStart(Mth.lerp(haze, RenderSystem.getShaderFogStart(), start));
        RenderSystem.setShaderFogEnd(Mth.lerp(haze, RenderSystem.getShaderFogEnd(), end));
    }
}
