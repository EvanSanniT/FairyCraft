package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.world.edolas.Edolas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/**
 * E2.1 Phase D: lacrima light drifting off the Royal City's lacrima (the conduits down the avenues, the lamps, the
 * palace lights, the Works' tanks). Each tick a few random blocks round the player are sampled, the way vanilla's
 * block animation does; a lacrima block (sea lantern) found with air beside it lets off a small, slow, full-bright
 * mote in lacrima teal that rises and fades. Client-only, nothing over the network; it follows the particle setting
 * and is capped, so a street of conduits glows without turning into particle soup.
 */
public final class LacrimaGlow {
    private LacrimaGlow() {}

    static final int MAX = 90, RADIUS = 14;
    /** Lacrima teal, the colour the Capital Parkour's trail and the Works use. */
    static final float R = 0.34F, G = 0.9F, B = 0.82F;
    private static int live;

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Edolas.LEVEL) return;
        var setting = mc.options.particles().get();
        if (setting == ParticleStatus.MINIMAL) return;
        int samples = setting == ParticleStatus.DECREASED ? 40 : 120;
        var rnd = level.random;
        var me = mc.player.blockPosition();
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < samples && live < MAX; i++) {
            pos.set(me.getX() + rnd.nextInt(RADIUS * 2 + 1) - RADIUS, me.getY() + rnd.nextInt(RADIUS + 1) - RADIUS / 2,
                    me.getZ() + rnd.nextInt(RADIUS * 2 + 1) - RADIUS);
            if (!level.getBlockState(pos).is(Blocks.SEA_LANTERN)) continue;
            var dir = net.minecraft.core.Direction.getRandom(rnd);
            var out = pos.relative(dir);
            if (!level.getBlockState(out).isAir()) continue;
            if (rnd.nextInt(4) != 0) continue;  // thin it out: lacrima glows, it doesn't fizz
            double x = pos.getX() + 0.5 + dir.getStepX() * 0.6 + (rnd.nextDouble() - 0.5) * 0.6;
            double y = pos.getY() + 0.5 + dir.getStepY() * 0.6 + (rnd.nextDouble() - 0.5) * 0.6;
            double z = pos.getZ() + 0.5 + dir.getStepZ() * 0.6 + (rnd.nextDouble() - 0.5) * 0.6;
            mc.particleEngine.add(new Mote(level, x, y, z));
        }
    }

    static final class Mote extends TextureSheetParticle {
        Mote(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            var atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
            setSprite(atlas.getSprite(ResourceLocation.withDefaultNamespace("glow")));
            lifetime = 40 + random.nextInt(40);
            quadSize = 0.06F + random.nextFloat() * 0.05F;
            gravity = 0;
            hasPhysics = false;
            xd = (random.nextDouble() - 0.5) * 0.006;
            zd = (random.nextDouble() - 0.5) * 0.006;
            yd = 0.012 + random.nextDouble() * 0.01;
            setColor(R, G, B);
            alpha = 0;
            live++;
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            alpha = 0.85F * Mth.clamp(Math.min(t * 5, (1 - t) * 2), 0, 1);
        }

        @Override
        protected int getLightColor(float partialTick) {
            return 0xF000F0;  // full-bright: lacrima is a light source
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
