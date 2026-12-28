package com.arcaneguilds.quest;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * The further from the city, the more dangerous the wild (content review, Dec 28 2026). Before this a goblin at the
 * edge of the world was the same as one outside the gate, so the far marches gave a strong mage nothing to fear.
 *
 * <p>Inside {@link #CALM} blocks nothing changes. From there to {@link #FAR} health climbs to {@link #MOST_HEALTH} times
 * and damage to {@link #MOST_DAMAGE} times. Past {@link #ELDER_FROM} some are Elders: a named, tougher one that gives more XP.
 * Only the wild's own spawns are touched; quest foes keep the strength their quest gives them.
 */
public final class WildDanger {
    private WildDanger() {}

    public static final double CALM = 1_200, FAR = 6_000, MOST_HEALTH = 2.4, MOST_DAMAGE = 1.7;
    public static final double ELDER_FROM = 2_000, ELDER_MOST = .10, ELDER_HEALTH = 1.6, ELDER_DAMAGE = 1.25;
    /** Marks an Elder, so it keeps its name and its XP after a reload. */
    static final String ELDER = "arcaneguilds_elder";

    /** How far along from calm to far, 0 to 1. */
    static double depth(double distance) {
        return Math.clamp((distance - CALM) / (FAR - CALM), 0, 1);
    }

    public static double health(double distance) {
        return 1 + (MOST_HEALTH - 1) * depth(distance);
    }

    public static double damage(double distance) {
        return 1 + (MOST_DAMAGE - 1) * depth(distance);
    }

    /** The chance that one is an Elder at this distance. */
    public static double elderChance(double distance) {
        return distance < ELDER_FROM ? 0 : ELDER_MOST * Math.clamp((distance - ELDER_FROM) / (FAR - ELDER_FROM), 0, 1);
    }

    /** Called as a wild mob arrives ({@link WildMobs#arrived}). */
    static void apply(Mob m, MobSpawnType why) {
        if (why == MobSpawnType.EVENT || why == MobSpawnType.SPAWN_EGG || why == MobSpawnType.COMMAND) return;
        if (m.level().dimension() != Level.OVERWORLD || m.getServer() == null) return;
        var spawn = m.getServer().overworld().getSharedSpawnPos();
        double d = Math.sqrt(m.blockPosition().distSqr(new net.minecraft.core.BlockPos(spawn.getX(), m.getBlockY(), spawn.getZ())));
        double hp = health(d), hit = damage(d);
        if (m.getRandom().nextDouble() < elderChance(d)) {
            hp *= ELDER_HEALTH;
            hit *= ELDER_DAMAGE;
            m.addTag(ELDER);
            m.setCustomName(Component.literal("Elder ").append(m.getType().getDescription()));
        }
        if (hp == 1 && hit == 1) return;
        times(m, Attributes.MAX_HEALTH, hp);
        times(m, Attributes.ATTACK_DAMAGE, hit);
        m.setHealth(m.getMaxHealth());
    }

    /** XP is worth more where it is harder won. */
    public static int xp(Mob m, int base) {
        return m.getTags().contains(ELDER) ? base * 3 : base;
    }

    private static void times(Mob m, Holder<Attribute> what, double by) {
        var a = m.getAttribute(what);
        if (a != null) a.setBaseValue(a.getBaseValue() * by);
    }
}
