package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.world.edolas.Edolas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Low mist drifting over the Edolas ground: big, faint, slow puffs a block or so above the surface around the
 * player. Client-only (nothing is sent over the network); it follows the particle setting and never spawns over
 * water or under the island band's overhangs higher than the player can see.
 */
public final class EdolasMist {
    private EdolasMist() {}

    static final int MAX = 140, RADIUS = 28;
    private static int live;

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Edolas.LEVEL) return;
        var setting = mc.options.particles().get();
        if (setting == ParticleStatus.MINIMAL) return;
        int tries = setting == ParticleStatus.DECREASED ? 1 : 3;
        var rnd = level.random;
        var me = mc.player.position();
        for (int i = 0; i < tries && live < MAX; i++) {
            double x = me.x + (rnd.nextDouble() * 2 - 1) * RADIUS, z = me.z + (rnd.nextDouble() * 2 - 1) * RADIUS;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));  // the client has this one
            if (Math.abs(top - me.y) > 24) continue;
            var below = level.getBlockState(new net.minecraft.core.BlockPos(Mth.floor(x), top - 1, Mth.floor(z)));
            if (!below.getFluidState().isEmpty() || below.is(net.minecraft.tags.BlockTags.LEAVES)) continue;  // ground only
            mc.particleEngine.add(new Puff(level, x, top + 0.3 + rnd.nextDouble() * 1.1, z));
        }
    }

    static final class Puff extends TextureSheetParticle {
        private final float peak;

        Puff(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            var atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
            setSprite(atlas.getSprite(ResourceLocation.withDefaultNamespace("big_smoke_" + random.nextInt(4))));
            lifetime = 120 + random.nextInt(100);
            quadSize = 1.4F + random.nextFloat() * 1.4F;
            peak = 0.16F + random.nextFloat() * 0.1F;
            gravity = 0;
            hasPhysics = false;
            xd = (random.nextDouble() - 0.5) * 0.02;
            zd = (random.nextDouble() - 0.5) * 0.02;
            yd = 0.001;
            float shade = 0.9F + random.nextFloat() * 0.08F;
            setColor(0.86F * shade, 0.96F * shade, 0.84F * shade);
            alpha = 0;
            roll = oRoll = random.nextFloat() * Mth.TWO_PI;
            live++;
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            alpha = peak * Mth.clamp(Math.min(t * 4, (1 - t) * 3), 0, 1);  // fade in, linger, fade out
        }

        @Override
        public void remove() {
            if (!removed) live--;
            super.remove();
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
