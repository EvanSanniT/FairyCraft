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
    private final Vec3 across;
    private final Vec3 up;
    private final int phase;

    @SubscribeEvent
    public static void providers(RegisterParticleProvidersEvent event) {
        for (Element element : Element.choosable()) {
            event.registerSpriteSet(CastCircles.of(element), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new CastCircleParticle(level, x, y, z, new Vec3(dx, dy, dz), sprites));
        }
    }

    private CastCircleParticle(ClientLevel level, double x, double y, double z, Vec3 axis, SpriteSet sprites) {
        super(level, x, y, z);
        phase = (int) Math.round(axis.length());
        lifetime = phase == CastCircles.CHARGE ? 8 : 15;
        Vec3 normal = axis.normalize();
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
            case CastCircles.CHARGE -> 0.48 - 0.22 * ease;
            case CastCircles.FIELD -> 0.55 + 1.25 * ease;
            default -> 0.30 + 0.42 * ease;
        };
        double angle = (phase == CastCircles.CHARGE ? -1 : 1) * ease * 0.85;
        Vec3 side = across.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
        Vec3 rise = up.scale(Math.cos(angle) * radius).subtract(across.scale(Math.sin(angle) * radius));
        Vec3 center = new Vec3(x, y, z).subtract(camera.getPosition());
        float opacity = (float) Math.min(1, (1 - progress) * 3);
        vertex(buffer, center.subtract(side).subtract(rise), getU0(), getV1(), opacity);
        vertex(buffer, center.subtract(side).add(rise), getU0(), getV0(), opacity);
        vertex(buffer, center.add(side).add(rise), getU1(), getV0(), opacity);
        vertex(buffer, center.add(side).subtract(rise), getU1(), getV1(), opacity);
        // A world-facing seal can also be viewed from behind by a nearby teammate.
        vertex(buffer, center.add(side).subtract(rise), getU1(), getV1(), opacity);
        vertex(buffer, center.add(side).add(rise), getU1(), getV0(), opacity);
        vertex(buffer, center.subtract(side).add(rise), getU0(), getV0(), opacity);
        vertex(buffer, center.subtract(side).subtract(rise), getU0(), getV1(), opacity);
    }

    private static void vertex(VertexConsumer buffer, Vec3 point, float u, float v, float opacity) {
        buffer.addVertex((float) point.x, (float) point.y, (float) point.z)
            .setUv(u, v).setColor(1f, 1f, 1f, opacity).setLight(0xF000F0);
    }
}
