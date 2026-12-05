package com.arcaneguilds.client;

import com.arcaneguilds.magic.Element;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Draw the path between server-resolved endpoints using one event per beam. */
final class SpellTrail extends TextureSheetParticle {
    private static final ParticleOptions SHALE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());

    private final Element element;
    private final Vec3 path, start, axis, side, up;
    private final int steps;
    private final double length, phase;
    private final ParticleOptions ink;

    static SpellTrail create(ClientLevel level, Vec3 center, Vec3 path, Element element, SpriteSet sprites) {
        double length = path.length();
        return length >= 0.15 && length <= 40 ? new SpellTrail(level, center, path, element, sprites) : null;
    }

    private SpellTrail(ClientLevel level, Vec3 center, Vec3 path, Element element, SpriteSet sprites) {
        super(level, center.x, center.y, center.z);
        pickSprite(sprites);
        setSize((float) path.length() + 2, (float) path.length() + 2);
        this.element = element;
        this.path = path;
        length = path.length();
        start = center.subtract(path.scale(0.5));
        axis = path.normalize();
        Vec3 reference = Math.abs(axis.y) > 0.95 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        side = reference.cross(axis).normalize();
        up = axis.cross(side);
        steps = Math.clamp((int) Math.ceil(length * 4), 6, 72);
        phase = level.random.nextDouble() * Math.PI * 2;
        ink = new DustParticleOptions(Vec3.fromRGB24(element == Element.FIRE ? 0xCA66FF : element.rgb).toVector3f(), 0.72f);
        lifetime = element == Element.LIGHTNING ? 2 : Math.clamp((int) Math.ceil(length / 3), 2, 8);
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        double t = Math.min(1, (age + partialTick) / lifetime);
        Vec3 tip = start.add(path.scale(t)).subtract(camera.getPosition());
        double tailLength = Math.min(3.2, length * t);
        if (tailLength < 0.1) return;
        // Build the luminous head in the spell's frame, so it keeps its silhouette from the side.
        Vec3 tail = tip.subtract(axis.scale(tailLength));
        Vec3 shoulder = tip.subtract(axis.scale(tailLength * 0.30));
        int faces = switch (element) {
            case ICE, EARTH -> 4;
            case LIGHTNING -> 3;
            default -> 10;
        };
        double width = switch (element) {
            case WATER -> 0.95;
            case FIRE, WIND -> 0.56;
            case LIGHTNING -> 0.18;
            default -> 0.42;
        };
        for (int i = 0; i < faces; i++) {
            double angle = 2 * Math.PI * i / faces;
            double rotation = element == Element.FIRE || element == Element.WIND ? t * 6 : 0;
            Vec3 a = rim(shoulder, angle + rotation, width);
            Vec3 b = rim(shoulder, angle + rotation + 2 * Math.PI / faces, width);
            int color = element == Element.FIRE ? (i % 2 == 0 ? 0xFFA825 : 0xFE572D) : element.rgb;
            facet(buffer, tip, a, tail, b, color, element == Element.WIND ? 0.38f : 0.78f);
        }
    }

    private Vec3 rim(Vec3 center, double angle, double width) {
        double height = element == Element.WATER ? 0.17 : width;
        return center.add(side.scale(Math.cos(angle) * width)).add(up.scale(Math.sin(angle) * height));
    }

    private void facet(VertexConsumer buffer, Vec3 tip, Vec3 a, Vec3 tail, Vec3 b, int color, float alpha) {
        vertex(buffer, tip, getU0(), getV0(), 0xFFFFDD, alpha);
        vertex(buffer, a, getU1(), getV0(), color, alpha);
        vertex(buffer, tail, getU1(), getV1(), color, alpha * 0.18f);
        vertex(buffer, b, getU0(), getV1(), color, alpha);
    }

    private static void vertex(VertexConsumer buffer, Vec3 pos, float u, float v, int rgb, float alpha) {
        buffer.addVertex((float) pos.x, (float) pos.y, (float) pos.z).setUv(u, v)
            .setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha)
            .setLight(0xF000F0);
    }

    @Override
    public void tick() {
        int first = age * steps / lifetime + 1;
        int last = ++age * steps / lifetime;
        for (int i = first; i <= last; i++) {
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
            level.addParticle(ink, edge.x, edge.y, edge.z, 0, 0, 0);
            if (element == Element.FIRE) {
                // Keep the core hot and bright with violet at the rim. Embers drift up after the flash.
                Vec3 opposite = core.scale(2).subtract(edge);
                level.addParticle(ParticleTypes.FLAME, core.x, core.y, core.z,
                    axis.x * 0.045, axis.y * 0.045 + 0.01, axis.z * 0.045);
                level.addParticle(ParticleTypes.SMALL_FLAME, opposite.x, opposite.y, opposite.z,
                    0, 0.025, 0);
                if (i % 4 == 0) {
                    Vec3 drift = edge.subtract(core).scale(0.22);
                    level.addParticle(ParticleTypes.LAVA, edge.x, edge.y, edge.z, drift.x, 0.04, drift.z);
                }
            } else if (i % 2 == 0) {
                Vec3 inner = core.lerp(edge, -0.6);
                level.addParticle(ink, inner.x, inner.y, inner.z, 0, 0.01, 0);
            }
            if (i == last) front(core, angle, t);
            if (i % 2 == 0) {
                ParticleOptions fleck = switch (element) {
                    case FIRE -> ParticleTypes.SMALL_FLAME;
                    case WATER -> ParticleTypes.SPLASH;
                    case WIND -> ParticleTypes.CLOUD;
                    case EARTH -> SHALE;
                    case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
                    case ICE -> ParticleTypes.SNOWFLAKE;
                    case NONE -> ink;
                };
                level.addParticle(fleck, core.x, core.y, core.z, 0, 0.025, 0);
            }
        }
        if (age >= lifetime) remove();
    }

    // A moving cross-section reads as a flame vortex, a water blade or a shard even side-on.
    private void front(Vec3 core, double spin, double progress) {
        double width = (element == Element.FIRE ? 0.68 : 0.48) * (0.5 + 0.5 * Math.sin(Math.PI * progress));
        for (int n = 0; n < 12; n++) {
            double angle = Math.PI * n / 6;
            double x = Math.cos(angle + spin), y = Math.sin(angle + spin);
            Vec3 offset = switch (element) {
                case WATER -> side.scale(Math.cos(angle) * width * 1.6).add(up.scale(Math.sin(angle) * width * 0.24));
                case ICE -> side.scale(Math.cos(angle) * width).add(up.scale(Math.sin(angle) * width))
                    .add(axis.scale(-0.65 * (n % 3)));
                case EARTH -> side.scale(Math.cos(angle) * width).add(up.scale(Math.abs(y) * width * 1.8));
                case LIGHTNING -> side.scale(x * width).add(up.scale(y * width)).add(axis.scale(n % 2 == 0 ? 0 : -0.6));
                default -> side.scale(x * width).add(up.scale(y * width));
            };
            Vec3 p = core.add(offset);
            level.addParticle(element == Element.FIRE && n % 2 == 0 ? ParticleTypes.FLAME : ink,
                p.x, p.y, p.z, offset.x * 0.035, offset.y * 0.035, offset.z * 0.035);
        }
    }
}
