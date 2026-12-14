package com.arcaneguilds.world.edolas.counterpart;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

/** E3.6: the counterpart entity and the Mirror Charm. Registered through {@link ModRegistry}. */
public final class CounterpartRegistry {
    private CounterpartRegistry() {}

    public static final RegistrySupplier<EntityType<Counterpart>> COUNTERPART = ModRegistry.ENTITIES.register("counterpart",
            () -> EntityType.Builder.of(Counterpart::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f)
                    .clientTrackingRange(8).build("counterpart"));

    /** Its name is set per player ("<Name>'s Mirror Charm"); in the offhand it turns some melee damage back. */
    public static final Supplier<Item> MIRROR_CHARM = ModRegistry.ITEMS.register("mirror_charm",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static void init() {}

    public static void attributes() {
        EntityAttributeRegistry.register(COUNTERPART, Counterpart::attributes);
    }
}
