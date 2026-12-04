package com.arcaneguilds.client;

import com.arcaneguilds.magic.Element;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Draw the path between server-resolved endpoints using one event per beam. */
final class SpellTrail {
    private static final ParticleOptions SHALE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());

    private SpellTrail() {}

    static void draw(ClientLevel world, Vec3 center, Vec3 path, Element element) {
        double length = path.length();
        if (length < 0.15 || length > 40) return;
        Vec3 start = center.subtract(path.scale(0.5));
        Vec3 axis = path.normalize();
        Vec3 reference = Math.abs(axis.y) > 0.95 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 side = reference.cross(axis).normalize();
        Vec3 up = axis.cross(side);
        int steps = Math.clamp((int) Math.ceil(length * 3), 4, 64);
        double phase = world.random.nextDouble() * Math.PI * 2;
        ParticleOptions ink = new DustParticleOptions(Vec3.fromRGB24(element == Element.FIRE ? 0xCA66FF : element.rgb).toVector3f(), 0.72f);
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 core = start.add(path.scale(t));
            double envelope = Math.sin(Math.PI * t);
            double angle = t * length * 1.8 + phase;
            Vec3 edge = switch (element) {
                case FIRE -> core.add(side.scale(Math.cos(angle) * 0.23 * envelope))
                    .add(up.scale(Math.sin(angle) * 0.23 * envelope));
                case WATER -> core.add(side.scale(Math.sin(angle) * 0.34 * envelope));
                case WIND -> core.add(side.scale(Math.cos(angle) * 0.46 * envelope))
                    .add(up.scale(Math.sin(angle) * 0.46 * envelope));
                case EARTH -> core.add(up.scale((i % 5) * 0.10 * envelope));
                case LIGHTNING -> core.add(side.scale((i % 4 < 2 ? 0.26 : -0.26) * envelope))
                    .add(up.scale(Math.sin(i * 1.6) * 0.18 * envelope));
                case ICE -> core.add(side.scale((i % 4 - 1.5) * 0.13 * envelope));
                case NONE -> core;
            };
            world.addParticle(ink, edge.x, edge.y, edge.z, 0, 0, 0);
            if (i % 3 == 0) {
                ParticleOptions fleck = switch (element) {
                    case FIRE -> ParticleTypes.SMALL_FLAME;
                    case WATER -> ParticleTypes.SPLASH;
                    case WIND -> ParticleTypes.CLOUD;
                    case EARTH -> SHALE;
                    case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
                    case ICE -> ParticleTypes.SNOWFLAKE;
                    case NONE -> ink;
                };
                world.addParticle(fleck, core.x, core.y, core.z, 0, 0.025, 0);
            }
        }
    }
}
