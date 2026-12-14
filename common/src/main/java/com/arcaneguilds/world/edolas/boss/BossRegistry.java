package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.EnumMap;
import java.util.Map;

/** E3.7: one entity type per boss (all {@link EdolasBoss}; the Fairy Hunter a {@link FairyHunterBoss}), and the wave/slice mark. */
public final class BossRegistry {
    private BossRegistry() {}

    private static final Map<Boss, RegistrySupplier<EntityType<EdolasBoss>>> TYPES = new EnumMap<>(Boss.class);

    static {
        for (Boss b : Boss.values())
            TYPES.put(b, ModRegistry.ENTITIES.register(b.id, () -> EntityType.Builder.<EdolasBoss>of(
                    b == Boss.FAIRY_HUNTER ? FairyHunterBoss::new : EdolasBoss::new, MobCategory.MISC)
                    .sized(0.72f, 2.3f).eyeHeight(1.95f).ridingOffset(-0.7f).clientTrackingRange(10).fireImmune().build(b.id)));
    }

    public static final RegistrySupplier<EntityType<BossMark>> MARK = ModRegistry.ENTITIES.register("boss_mark",
            () -> EntityType.Builder.<BossMark>of(BossMark::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(8).updateInterval(20).noSummon().build("boss_mark"));

    public static RegistrySupplier<EntityType<EdolasBoss>> type(Boss b) {
        return TYPES.get(b);
    }

    /** Which captain an entity type is, or null. */
    public static Boss bossOf(EntityType<?> type) {
        for (var e : TYPES.entrySet()) if (e.getValue().isPresent() && e.getValue().get() == type) return e.getKey();
        return null;
    }

    public static void init() {}

    public static void attributes() {
        for (Boss b : Boss.values()) EntityAttributeRegistry.register(TYPES.get(b), () -> EdolasBoss.attributes(b));
    }
}
