package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.School;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class SlayerSenses {
    private SlayerSenses() {}
    private static final Set<UUID> seen = new HashSet<>();
    private static Object world;
    private static int crouch, cooldown, remaining;
    static void tick(Minecraft mc) {
        var p = mc.player;
        School school = School.find(ClientPayloads.state.getString("school"));
        if (world != mc.level || p == null || school == null || !school.id.endsWith("_dragon_slayer")) {
            world = mc.level;
            seen.clear();
            crouch = cooldown = remaining = 0;
            return;
        }
        if (remaining > 0 && --remaining == 0) seen.clear();
        if (cooldown > 0) cooldown--;
        if (!p.isCrouching()) { crouch = 0; return; }
        if (++crouch != 20 || cooldown > 0) return;
        // Cobra hears everything: a Poison Dragon Slayer's senses reach twice as far.
        double reach = school.id.equals("arcaneguilds:poison_dragon_slayer") ? 32 : 16;
        for (var mob : mc.level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(reach),
                mob -> mob.isAlive() && p.distanceToSqr(mob) <= reach * reach)) seen.add(mob.getUUID());
        remaining = 40;
        cooldown = 400;
    }
    public static boolean outlined(Entity entity) { return !seen.isEmpty() && entity instanceof Mob && seen.contains(entity.getUUID()); }
}
