package com.arcaneguilds.world.edolas.station;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Supplier;

/** The service station block (unbreakable in survival: it's part of the building). */
public final class StationRegistry {
    private StationRegistry() {}

    public static final Supplier<Block> STATION = ModRegistry.BLOCKS.register("edolas_station", () -> new StationBlock(
            Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                    .sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK)));
    public static final Supplier<Item> STATION_ITEM = ModRegistry.ITEMS.register("edolas_station",
            () -> new BlockItem(STATION.get(), new Item.Properties()));

    public static void init() {}
}
