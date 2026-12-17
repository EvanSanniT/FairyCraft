package com.arcaneguilds.world.edolas.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * E4.3: the green sky before the Anima Rift. The server sends a strength (0..1) every two seconds to players near
 * the guild building; the fog colour turns green and draws in a little with it, and fades out if no word comes.
 * Applied from {@link EdolasFog#apply} (the loaders' FogRenderer mixin), outside Edolas only.
 */
public final class RiftSky {
    private static float target, shown;
    private static long until;

    private RiftSky() {}

    public static void receive(CompoundTag t) {
        target = Mth.clamp(t.getFloat("strength"), 0, 1);
        until = System.currentTimeMillis() + t.getInt("ticks") * 50L;
    }

    public static float strength() {
        return shown;
    }

    public static void clear() {
        target = shown = 0;
    }

    static void apply(float far) {
        float want = System.currentTimeMillis() < until ? target : 0;
        shown += (want - shown) * 0.02f;
        if (shown < 0.005f) {
            shown = Math.max(0, shown);
            return;
        }
        float[] c = RenderSystem.getShaderFogColor();
        RenderSystem.setShaderFogColor(Mth.lerp(shown, c[0], 0.45f), Mth.lerp(shown, c[1], 0.85f), Mth.lerp(shown, c[2], 0.35f), c[3]);
        RenderSystem.setShaderFogEnd(Mth.lerp(shown * 0.5f, RenderSystem.getShaderFogEnd(), far * 0.5f));
    }
}
