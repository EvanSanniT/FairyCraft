package com.arcaneguilds.world.edolas.terrain;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.hooks.item.tool.HoeItemHooks;
import dev.architectury.hooks.item.tool.ShovelItemHooks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.function.Supplier;

/**
 * Edolas ground: its own grass (a deep jade green that sets off the lime sky) and a cooler, dusky dirt. The Edolas
 * surface rule places them; chunks generated before this change keep vanilla grass. Both count as dirt for plants,
 * trees and animal spawns (tags), and hoes and shovels work on them as on vanilla dirt.
 */
public final class EdolasTerrain {
    private EdolasTerrain() {}

    public static final Supplier<Block> DIRT = ModRegistry.BLOCKS.register("edolas_dirt",
            () -> new Block(Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.5F).sound(SoundType.GRAVEL)));
    public static final Supplier<Block> GRASS_BLOCK = ModRegistry.BLOCKS.register("edolas_grass_block",
            () -> new EdolasGrassBlock(Properties.of().mapColor(MapColor.COLOR_CYAN).randomTicks().strength(0.6F)
                    .sound(SoundType.GRASS)));

    public static final Supplier<Item> DIRT_ITEM = ModRegistry.ITEMS.register("edolas_dirt",
            () -> new BlockItem(DIRT.get(), new Item.Properties()));
    public static final Supplier<Item> GRASS_BLOCK_ITEM = ModRegistry.ITEMS.register("edolas_grass_block",
            () -> new BlockItem(GRASS_BLOCK.get(), new Item.Properties()));

    /** Loads this class so its entries join the registers before they're submitted. */
    public static void init() {
        LifecycleEvent.SETUP.register(() -> {
            for (var block : List.of(DIRT, GRASS_BLOCK)) {
                HoeItemHooks.addTillable(block.get(), HoeItem::onlyIfAirAbove,
                        HoeItem.changeIntoState(Blocks.FARMLAND.defaultBlockState()), ctx -> Blocks.FARMLAND.defaultBlockState());
            }
            ShovelItemHooks.addFlattenable(GRASS_BLOCK.get(), Blocks.DIRT_PATH.defaultBlockState());
        });
    }

    public static List<Supplier<Item>> tabItems() {
        return List.of(GRASS_BLOCK_ITEM, DIRT_ITEM);
    }

    static boolean isDirt(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(DIRT.get());
    }
}
