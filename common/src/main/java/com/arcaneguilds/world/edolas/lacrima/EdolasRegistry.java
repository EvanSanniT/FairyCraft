package com.arcaneguilds.world.edolas.lacrima;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

import java.util.function.Supplier;

/** E2.3: the lacrima economy's blocks and items. Registered through {@link ModRegistry}'s registers. */
public final class EdolasRegistry {
    private EdolasRegistry() {}

    public static final Supplier<Block> LACRIMA_ORE = ModRegistry.BLOCKS.register("lacrima_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5), Properties.of().mapColor(MapColor.STONE)
                    .strength(3.0F, 3.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 3)));
    public static final Supplier<Block> CRUSHER = machine("lacrima_crusher", LacrimaMachineBlock.Kind.CRUSHER);
    public static final Supplier<Block> REFINERY = machine("lacrima_refinery", LacrimaMachineBlock.Kind.REFINERY);
    public static final Supplier<Block> CHARGING_STATION = machine("charging_station", LacrimaMachineBlock.Kind.CHARGING);

    public static final Supplier<Item> LACRIMA_ORE_ITEM = blockItem("lacrima_ore", LACRIMA_ORE);
    public static final Supplier<Item> CRUSHER_ITEM = blockItem("lacrima_crusher", CRUSHER);
    public static final Supplier<Item> REFINERY_ITEM = blockItem("lacrima_refinery", REFINERY);
    public static final Supplier<Item> CHARGING_STATION_ITEM = blockItem("charging_station", CHARGING_STATION);

    public static final Supplier<Item> RAW_LACRIMA = ModRegistry.ITEMS.register("raw_lacrima", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> LACRIMA_SHARD = ModRegistry.ITEMS.register("lacrima_shard", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> REFINED_CORE = ModRegistry.ITEMS.register("refined_lacrima_core",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    private static Supplier<Block> machine(String id, LacrimaMachineBlock.Kind kind) {
        return ModRegistry.BLOCKS.register(id, () -> new LacrimaMachineBlock(kind, Properties.of().mapColor(MapColor.METAL)
                .strength(3.5F).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    }

    private static Supplier<Item> blockItem(String id, Supplier<Block> block) {
        return ModRegistry.ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    /** Loads this class so its entries join the registers before they're submitted. */
    public static void init() {}

    public static java.util.List<Supplier<Item>> tabItems() {
        return java.util.List.of(LACRIMA_ORE_ITEM, RAW_LACRIMA, LACRIMA_SHARD, REFINED_CORE, CRUSHER_ITEM, REFINERY_ITEM,
                CHARGING_STATION_ITEM);
    }
}
