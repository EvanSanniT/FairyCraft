package com.arcaneguilds.magic.kit;

import java.util.Set;

/**
 * Authoritative set of registered server behavior type IDs for {@link KitRules} validation.
 * Every ID listed here has a matching handler in {@code com.arcaneguilds.magic.behavior.BehaviorRegistry}.
 */
public final class KnownBehaviors {
    private KnownBehaviors() {}

    public static final String PROJECTILE = "arcaneguilds:projectile";
    public static final String HITSCAN = "arcaneguilds:hitscan";
    public static final String STRIKE = "arcaneguilds:strike";
    public static final String CONE = "arcaneguilds:cone";
    public static final String LANE = "arcaneguilds:lane";
    public static final String BURST = "arcaneguilds:burst";
    public static final String RAIN = "arcaneguilds:rain";
    public static final String DELAYED_BURST = "arcaneguilds:delayed_burst";
    public static final String WALL = "arcaneguilds:wall";
    public static final String SHIELD = "arcaneguilds:shield";
    public static final String AURA = "arcaneguilds:aura";
    public static final String FORM = "arcaneguilds:form";
    public static final String BIND = "arcaneguilds:bind";
    public static final String DASH = "arcaneguilds:dash";
    public static final String BLINK = "arcaneguilds:blink";
    public static final String SUMMON = "arcaneguilds:summon";
    public static final String FINISHER = "arcaneguilds:finisher";

    public static final Set<String> ALL = Set.of(
            PROJECTILE, HITSCAN, STRIKE, CONE, LANE, BURST, RAIN, DELAYED_BURST,
            WALL, SHIELD, AURA, FORM, BIND, DASH, BLINK, SUMMON, FINISHER);

    public static boolean isKnown(String id) {
        return id != null && ALL.contains(id);
    }
}
