package com.arcaneguilds.world.edolas.wanted;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;

/** E3.2: the Royal Army's soldiers and their spawn eggs. Registered through {@link ModRegistry}. */
public final class WantedRegistry {
    private WantedRegistry() {}

    public static final RegistrySupplier<EntityType<RoyalSoldier>> ROYAL_SOLDIER = type("royal_soldier");
    public static final RegistrySupplier<EntityType<RoyalSoldier>> FAIRY_HUNTER = type("fairy_hunter");

    public static final Supplier<Item> ROYAL_SOLDIER_EGG = ModRegistry.ITEMS.register("royal_soldier_spawn_egg",
            () -> new ArchitecturySpawnEggItem(ROYAL_SOLDIER, 0x2F4F8F, 0xE0B040, new Item.Properties()));
    public static final Supplier<Item> FAIRY_HUNTER_EGG = ModRegistry.ITEMS.register("fairy_hunter_spawn_egg",
            () -> new ArchitecturySpawnEggItem(FAIRY_HUNTER, 0x1C1C22, 0xB02828, new Item.Properties()));

    private static RegistrySupplier<EntityType<RoyalSoldier>> type(String id) {
        return ModRegistry.ENTITIES.register(id, () -> EntityType.Builder.<RoyalSoldier>of(RoyalSoldier::new, MobCategory.MISC)
                .sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10).build(id));
    }

    public static void init() {}

    /** After the entity types are registered (Fabric reads them straight away). */
    public static void attributes() {
        EntityAttributeRegistry.register(ROYAL_SOLDIER, RoyalSoldier::attributes);
        EntityAttributeRegistry.register(FAIRY_HUNTER, RoyalSoldier::hunterAttributes);
    }

    public static List<Supplier<Item>> tabItems() {
        return List.of(ROYAL_SOLDIER_EGG, FAIRY_HUNTER_EGG);
    }
}
