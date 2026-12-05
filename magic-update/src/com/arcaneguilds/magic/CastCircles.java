package com.arcaneguilds.magic;

import com.arcaneguilds.registry.ModRegistry;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CastCircles {
    private static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, "arcaneguilds");
    private static final Map<Element, Supplier<SimpleParticleType>> CIRCLES = new EnumMap<>(Element.class);
    private static final Map<Element, Supplier<SimpleParticleType>> TRAILS = new EnumMap<>(Element.class);
    // A zero-count vanilla particle packet passes the scaled normal to the particle provider.
    public static final int CHARGE = 1, AIMED = 2, FIELD = 3, SEAL = 4;

    static {
        for (Element element : Element.choosable()) {
            String id = element.name().toLowerCase(Locale.ROOT) + "_circle";
            TRAILS.put(element, TYPES.register(element.name().toLowerCase(Locale.ROOT) + "_trail", () -> new SimpleParticleType(false) {}));
            CIRCLES.put(element, TYPES.register(id, () -> new SimpleParticleType(false) {}));
        }
    }

    private CastCircles() {}

    public static void register(IEventBus bus) { TYPES.register(bus); }

    public static SimpleParticleType of(Element element) { return CIRCLES.get(element).get(); }

    public static SimpleParticleType trailOf(Element element) { return TRAILS.get(element).get(); }

    public static void trail(ServerPlayer player, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        Vec3 center = from.lerp(to, 0.5);
        Element element = player.getData(ModRegistry.MAGIC).element();
        player.serverLevel().sendParticles(trailOf(element), center.x, center.y, center.z, 0, delta.x, delta.y, delta.z, 1);
    }

    public static void show(ServerPlayer mage, MagicData data, int slot, boolean charging) {
        boolean field = slot == 1 && !charging;
        Vec3 normal = field ? new Vec3(0, 1, 0) : mage.getLookAngle();
        Vec3 center = field ? mage.position().add(0, 0.12, 0) : mage.getEyePosition().add(normal.scale(2.0));
        if (charging) {
            // Offset the focus away from the crosshair and toward the hand gripping the staff.
            double yaw = Math.toRadians(mage.getYRot());
            double hand = mage.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? -0.48 : 0.48;
            center = center.add(hand * Math.cos(yaw), -0.28, hand * Math.sin(yaw));
        }
        mage.serverLevel().sendParticles(of(data.element()), center.x, center.y, center.z, 0,
            normal.x, normal.y, normal.z, charging ? CHARGE : field ? FIELD : AIMED);
    }
}
