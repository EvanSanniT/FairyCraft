package com.arcaneguilds.world.tartaros;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The game spares a mob for half a second after any hit, so in a party one mage's blow would swallow another's. Here
 * that pause counts for each attacker by themselves.
 */
final class RaidBlows {
    private static final int PAUSE = 10;
    private final Map<UUID, Integer> last = new HashMap<>();

    void open(LivingEntity victim, DamageSource source) {
        if (source.getEntity() == null) return;
        UUID id = source.getEntity().getUUID();
        Integer at = last.get(id);
        if (at != null && victim.tickCount - at < PAUSE) return;
        last.put(id, victim.tickCount);
        victim.invulnerableTime = 0;
    }
}
