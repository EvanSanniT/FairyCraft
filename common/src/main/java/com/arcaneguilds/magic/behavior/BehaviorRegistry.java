package com.arcaneguilds.magic.behavior;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central registry mapping server behavior IDs ({@code arcaneguilds:<kind>}) to reusable
 * {@link SpellBehavior} instances.
 */
public final class BehaviorRegistry {
    private BehaviorRegistry() {}

    private static final Map<String, SpellBehavior> REGISTRY;

    static {
        var map = new LinkedHashMap<String, SpellBehavior>();
        for (SpellBehavior behavior : List.of(
                new ProjectileBehavior(),
                new HitscanBehavior(),
                new StrikeBehavior(),
                new ConeBehavior(),
                new LaneBehavior(),
                new BurstBehavior(),
                new RainBehavior(),
                new DelayedBurstBehavior(),
                new WallBehavior(),
                new ShieldBehavior(),
                new AuraBehavior(),
                new FormBehavior(),
                new BindBehavior(),
                new DashBehavior(),
                new BlinkBehavior(),
                new SummonBehavior(),
                new FinisherBehavior())) {
            map.put(behavior.id(), behavior);
        }
        REGISTRY = Collections.unmodifiableMap(map);
    }

    public static SpellBehavior get(String id) {
        return id == null ? null : REGISTRY.get(id);
    }

    public static Map<String, SpellBehavior> all() {
        return REGISTRY;
    }
}
