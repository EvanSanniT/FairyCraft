package com.arcaneguilds.quest;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.core.Holder;

/** Everyone in the wild comes in their own size: young ones are small, weak and quick, giants are slow to fall, hit hard, and grant more XP. */
public final class WildSize {
    private WildSize() {}

    /** From this size on it is a giant: rare, and never two near each other. */
    public static final double GIANT = 1.75;

    /** A size for a beast: 20% young, 62% about as usual, 15% big, 3% giants. */
    static double beast(RandomSource r) {
        int n = r.nextInt(100);
        return n < 20 ? between(r, .6, .82) : n < 82 ? between(r, .9, 1.15) : n < 97 ? between(r, 1.25, 1.55) : between(r, GIANT, 2.3);
    }

    /** People differ less. */
    static double person(RandomSource r) {
        return between(r, .92, 1.1);
    }

    private static double between(RandomSource r, double a, double b) {
        return a + r.nextDouble() * (b - a);
    }

    /** The size it should have where it stands: a beast only as big as there is room for, and no second giant nearby. */
    static double fit(Mob m, ServerLevelAccessor level, double size) {
        if (size >= GIANT && !level.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(160), e -> e != m && WildMobs.wild(e) && e.getScale() >= GIANT).isEmpty()) size = 1.4;
        while (size > 1.05 && !level.noCollision(m.getType().getDimensions().scale((float) size).makeBoundingBox(m.position()).deflate(1e-3))) size = Math.max(1, size - .3);
        return size;
    }

    /** Makes it that size, with the strength to go with it. */
    public static void set(Mob m, double size) {
        base(m, Attributes.SCALE, size);
        times(m, Attributes.MAX_HEALTH, Math.pow(size, 1.6));
        times(m, Attributes.ATTACK_DAMAGE, Math.pow(size, .7));
        times(m, Attributes.MOVEMENT_SPEED, Math.pow(size, -.2));
        base(m, Attributes.STEP_HEIGHT, Math.max(m.getAttributeBaseValue(Attributes.STEP_HEIGHT), Math.min(2, size)));
        m.refreshDimensions();
        m.setHealth(m.getMaxHealth());
    }

    /** Experience multiplier only. Roll the entity loot table once at every size. */
    static int worth(Mob m) {
        return m.getScale() >= GIANT ? 4 : m.getScale() >= 1.25 ? 2 : 1;
    }

    private static void base(Mob m, Holder<Attribute> what, double value) {
        var a = m.getAttribute(what);
        if (a != null) a.setBaseValue(value);
    }

    private static void times(Mob m, Holder<Attribute> what, double by) {
        var a = m.getAttribute(what);
        if (a != null) a.setBaseValue(a.getBaseValue() * by);
    }
}
