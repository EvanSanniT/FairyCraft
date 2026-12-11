package com.arcaneguilds.magic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** White Dragon's Claw marks a living target for the caster alone. Marks are transient. */
public final class Stigma {
    public static final float BONUS = .15f;
    private static final Map<LivingEntity, Map<UUID, Long>> marks = new WeakHashMap<>();

    private Stigma() {}

    static void mark(ServerPlayer caster, LivingEntity target, int ticks) {
        long now = target.level().getGameTime();
        var owners = marks.computeIfAbsent(target, ignored -> new HashMap<>());
        owners.values().removeIf(until -> until <= now);
        owners.put(caster.getUUID(), now + ticks);
    }

    static float multiplier(ServerPlayer caster, LivingEntity target) {
        var owners = marks.get(target);
        if (owners == null) return 1;
        long now = target.level().getGameTime();
        owners.values().removeIf(until -> until <= now);
        if (owners.isEmpty()) marks.remove(target);
        return owners.containsKey(caster.getUUID()) ? 1 + BONUS : 1;
    }
}
