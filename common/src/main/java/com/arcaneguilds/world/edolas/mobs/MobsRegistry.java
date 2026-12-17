package com.arcaneguilds.world.edolas.mobs;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;

/** E3.4: the creatures of Edolas and their spawn eggs. Registered through {@link ModRegistry}. */
public final class MobsRegistry {
    private MobsRegistry() {}

    public static final RegistrySupplier<EntityType<Legion>> LEGION = type("legion", Legion::new, MobCategory.CREATURE, 2.2f, 1.6f, 1.3f, 10);
    public static final RegistrySupplier<EntityType<ExceedCitizen>> EXCEED_CITIZEN =
            type("exceed_citizen", ExceedCitizen::new, MobCategory.CREATURE, 0.5f, 0.95f, 0.75f, 8);
    public static final RegistrySupplier<EntityType<LacrimaMite>> LACRIMA_MITE =
            type("lacrima_mite", LacrimaMite::new, MobCategory.MONSTER, 0.6f, 0.4f, 0.25f, 8);
    public static final RegistrySupplier<EntityType<SkyfinRay>> SKYFIN_RAY = type("skyfin_ray", SkyfinRay::new, MobCategory.CREATURE, 2.2f, 0.5f, 0.3f, 10);
    public static final RegistrySupplier<EntityType<DrainedHusk>> DRAINED_HUSK =
            type("drained_husk", DrainedHusk::new, MobCategory.MONSTER, 0.6f, 1.95f, 1.74f, 8);

    public static final Supplier<Item> LEGION_EGG = egg("legion", LEGION, 0x4E6A8E, 0xE8DDC0);
    public static final Supplier<Item> EXCEED_EGG = egg("exceed_citizen", EXCEED_CITIZEN, 0xF2EEE6, 0x6FB7D9);
    public static final Supplier<Item> MITE_EGG = egg("lacrima_mite", LACRIMA_MITE, 0x3A3340, 0x7FE8F0);
    public static final Supplier<Item> RAY_EGG = egg("skyfin_ray", SKYFIN_RAY, 0x6C8FB8, 0xF0E6D2);
    public static final Supplier<Item> HUSK_EGG = egg("drained_husk", DRAINED_HUSK, 0x7A746E, 0x4A6A70);

    private static <T extends Mob> RegistrySupplier<EntityType<T>> type(String id, EntityType.EntityFactory<T> factory, MobCategory category,
                                                                         float width, float height, float eye, int range) {
        return ModRegistry.ENTITIES.register(id, () -> EntityType.Builder.of(factory, category)
                .sized(width, height).eyeHeight(eye).clientTrackingRange(range).build(id));
    }

    private static <T extends Mob> Supplier<Item> egg(String id, RegistrySupplier<EntityType<T>> type, int back, int spots) {
        return ModRegistry.ITEMS.register(id + "_spawn_egg", () -> new ArchitecturySpawnEggItem(type, back, spots, new Item.Properties()));
    }

    public static void init() {}

    /** After the entity types are registered (Fabric reads them straight away). */
    public static void attributes() {
        EntityAttributeRegistry.register(LEGION, Legion::attributes);
        EntityAttributeRegistry.register(EXCEED_CITIZEN, ExceedCitizen::attributes);
        EntityAttributeRegistry.register(LACRIMA_MITE, LacrimaMite::attributes);
        EntityAttributeRegistry.register(SKYFIN_RAY, SkyfinRay::attributes);
        EntityAttributeRegistry.register(DRAINED_HUSK, DrainedHusk::attributes);
    }

    public static List<Supplier<Item>> tabItems() {
        return List.of(LEGION_EGG, EXCEED_EGG, MITE_EGG, RAY_EGG, HUSK_EGG);
    }

    static boolean is(Entity e, RegistrySupplier<? extends EntityType<?>> type) {
        return e.getType() == type.get();
    }
}
