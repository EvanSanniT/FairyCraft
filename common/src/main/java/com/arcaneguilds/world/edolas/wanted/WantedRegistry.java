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
    /** E3.4: the rest of the rank and file. */
    public static final RegistrySupplier<EntityType<RoyalSoldier>> ROYAL_LANCER = type("royal_lancer");
    public static final RegistrySupplier<EntityType<RoyalRifleman>> ROYAL_RIFLEMAN = ModRegistry.ENTITIES.register("royal_rifleman",
            () -> EntityType.Builder.<RoyalRifleman>of(RoyalRifleman::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10).build("royal_rifleman"));
    /** Their gear: carried, never dropped. */
    public static final Supplier<Item> ROYAL_LANCE = ModRegistry.ITEMS.register("royal_lance", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> ROYAL_RIFLE = ModRegistry.ITEMS.register("royal_rifle", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final Supplier<Item> ROYAL_SOLDIER_EGG = ModRegistry.ITEMS.register("royal_soldier_spawn_egg",
            () -> new ArchitecturySpawnEggItem(ROYAL_SOLDIER, 0x2F4F8F, 0xE0B040, new Item.Properties()));
    public static final Supplier<Item> FAIRY_HUNTER_EGG = ModRegistry.ITEMS.register("fairy_hunter_spawn_egg",
            () -> new ArchitecturySpawnEggItem(FAIRY_HUNTER, 0x1C1C22, 0xB02828, new Item.Properties()));
    public static final Supplier<Item> ROYAL_LANCER_EGG = ModRegistry.ITEMS.register("royal_lancer_spawn_egg",
            () -> new ArchitecturySpawnEggItem(ROYAL_LANCER, 0x2F4F8F, 0xC0C8D8, new Item.Properties()));
    public static final Supplier<Item> ROYAL_RIFLEMAN_EGG = ModRegistry.ITEMS.register("royal_rifleman_spawn_egg",
            () -> new ArchitecturySpawnEggItem(ROYAL_RIFLEMAN, 0x2F4F8F, 0x6A4A2A, new Item.Properties()));

    /** The k-th rank-and-file soldier of a patrol: a soldier, then a lancer, then a rifleman, and round again. */
    public static EntityType<? extends RoyalSoldier> patrolType(int k) {
        return switch (Math.floorMod(k, 3)) {
            case 1 -> ROYAL_LANCER.get();
            case 2 -> ROYAL_RIFLEMAN.get();
            default -> ROYAL_SOLDIER.get();
        };
    }

    private static RegistrySupplier<EntityType<RoyalSoldier>> type(String id) {
        return ModRegistry.ENTITIES.register(id, () -> EntityType.Builder.<RoyalSoldier>of(RoyalSoldier::new, MobCategory.MISC)
                .sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10).build(id));
    }

    public static void init() {}

    /** After the entity types are registered (Fabric reads them straight away). */
    public static void attributes() {
        EntityAttributeRegistry.register(ROYAL_SOLDIER, RoyalSoldier::attributes);
        EntityAttributeRegistry.register(FAIRY_HUNTER, RoyalSoldier::hunterAttributes);
        EntityAttributeRegistry.register(ROYAL_LANCER, RoyalSoldier::lancerAttributes);
        EntityAttributeRegistry.register(ROYAL_RIFLEMAN, RoyalSoldier::attributes);
    }

    public static List<Supplier<Item>> tabItems() {
        return List.of(ROYAL_SOLDIER_EGG, ROYAL_LANCER_EGG, ROYAL_RIFLEMAN_EGG, FAIRY_HUNTER_EGG);
    }
}
