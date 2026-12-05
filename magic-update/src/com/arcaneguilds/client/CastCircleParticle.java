package com.arcaneguilds.client;

import com.arcaneguilds.magic.CastCircles;
import com.arcaneguilds.magic.Element;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = "arcaneguilds", value = Dist.CLIENT)
public final class CastCircleParticle extends TextureSheetParticle {
    private final Element element;
    private final Vec3 normal;
    private final Vec3 across;
    private final Vec3 up;
    private final int phase;

    @SubscribeEvent
    public static void providers(RegisterParticleProvidersEvent event) {
        for (Element element : Element.choosable()) {
            event.registerSpriteSet(CastCircles.trailOf(element), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                SpellTrail.create(level, new Vec3(x, y, z), new Vec3(dx, dy, dz), element, sprites));
            event.registerSpriteSet(CastCircles.of(element), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new CastCircleParticle(level, x, y, z, new Vec3(dx, dy, dz), sprites, element));
        }
    }

    private CastCircleParticle(ClientLevel level, double x, double y, double z, Vec3 axis, SpriteSet sprites, Element element) {
        super(level, x, y, z);
        this.element = element;
        phase = (int) Math.round(axis.length());
        lifetime = phase == CastCircles.CHARGE ? 8 : 15;
        normal = axis.normalize();
        Vec3 reference = Math.abs(normal.y) > 0.98 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        across = reference.cross(normal).normalize();
        up = normal.cross(across);
        setSize(3.6f, 3.6f);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        if (++age >= lifetime) remove();
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        double progress = Math.min(1, (age + partialTick) / lifetime);
        double ease = 1 - Math.pow(1 - progress, 3);
        double radius = switch (phase) {
            case CastCircles.SEAL -> 0.70 + 0.08 * Math.sin(progress * Math.PI);
            case CastCircles.CHARGE -> 0.48 - 0.22 * ease;
            case CastCircles.FIELD -> 0.55 + 1.25 * ease;
            default -> 0.30 + 0.42 * ease;
        };
        double angle = (phase == CastCircles.CHARGE ? -1 : 1) * ease * 0.85;
        Vec3 side = across.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
        Vec3 rise = up.scale(Math.cos(angle) * radius).subtract(across.scale(Math.sin(angle) * radius));
        Vec3 center = new Vec3(x, y, z).subtract(camera.getPosition());
        float opacity = (float) Math.min(1, (1 - progress) * 3);
        if (phase == CastCircles.AIMED && element == Element.ICE) {
            shards(buffer, center, side, rise, progress, opacity);
        } else {
            ring(buffer, center, side, rise, opacity);
            if (phase == CastCircles.AIMED && element == Element.WATER && progress > 0.18) {
                double wave = (progress - 0.18) / 0.82;
                double spread = 0.85 + 0.85 * wave;
                ring(buffer, center.add(normal.scale(1.45 * wave)), side.scale(spread), rise.scale(spread),
                    opacity * (float) (0.7 * (1 - wave)));
            }
        }
    }

    // Four quadrants share the original artwork. As the lance releases, they
    // peel apart and travel down the line of the cast at slightly different speeds.
    private void shards(VertexConsumer buffer, Vec3 center, Vec3 side, Vec3 rise, double progress, float opacity) {
        double flight = Math.max(0, (progress - 0.25) / 0.75);
        float midU = (getU0() + getU1()) / 2;
        float midV = (getV0() + getV1()) / 2;
        for (int col = 0; col < 2; col++) {
            for (int row = 0; row < 2; row++) {
                int sx = 2 * col - 1, sy = 2 * row - 1;
                Vec3 shard = center.add(side.scale(sx * (0.5 + flight * 0.44)))
                    .add(rise.scale(sy * (0.5 + flight * 0.44)))
                    .add(normal.scale(flight * (2.5 + 0.45 * (2 * col + row))));
                quad(buffer, shard, side.scale(0.5 - 0.22 * flight), rise.scale(0.5),
                    col == 0 ? getU0() : midU, col == 0 ? midU : getU1(),
                    row == 0 ? midV : getV0(), row == 0 ? getV1() : midV, opacity);
            }
        }
    }

    private void ring(VertexConsumer buffer, Vec3 center, Vec3 side, Vec3 rise, float opacity) {
        quad(buffer, center, side, rise, getU0(), getU1(), getV0(), getV1(), opacity);
    }

    private static void quad(VertexConsumer buffer, Vec3 center, Vec3 side, Vec3 rise,
                             float u0, float u1, float v0, float v1, float opacity) {
        vertex(buffer, center.subtract(side).subtract(rise), u0, v1, opacity);
        vertex(buffer, center.subtract(side).add(rise), u0, v0, opacity);
        vertex(buffer, center.add(side).add(rise), u1, v0, opacity);
        vertex(buffer, center.add(side).subtract(rise), u1, v1, opacity);
        // A world-facing seal can also be viewed from behind by a nearby teammate.
        vertex(buffer, center.add(side).subtract(rise), u1, v1, opacity);
        vertex(buffer, center.add(side).add(rise), u1, v0, opacity);
        vertex(buffer, center.subtract(side).add(rise), u0, v0, opacity);
        vertex(buffer, center.subtract(side).subtract(rise), u0, v1, opacity);
    }

    private static void vertex(VertexConsumer buffer, Vec3 point, float u, float v, float opacity) {
        buffer.addVertex((float) point.x, (float) point.y, (float) point.z)
            .setUv(u, v).setColor(1f, 1f, 1f, opacity).setLight(0xF000F0);
    }
}
