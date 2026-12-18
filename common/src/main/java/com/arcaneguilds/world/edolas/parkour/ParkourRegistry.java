package com.arcaneguilds.world.edolas.parkour;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.List;
import java.util.function.Supplier;

/** E2.5: the parkour pads. */
public final class ParkourRegistry {
    private ParkourRegistry() {}

    public static final Supplier<Block> START = pad("parkour_start", ParkourPadBlock.Kind.START, MapColor.COLOR_LIGHT_GREEN);
    public static final Supplier<Block> CHECKPOINT = pad("parkour_checkpoint", ParkourPadBlock.Kind.CHECKPOINT, MapColor.COLOR_CYAN);
    public static final Supplier<Block> FINISH = pad("parkour_finish", ParkourPadBlock.Kind.FINISH, MapColor.GOLD);

    public static final Supplier<Item> START_ITEM = item("parkour_start", START);
    public static final Supplier<Item> CHECKPOINT_ITEM = item("parkour_checkpoint", CHECKPOINT);
    public static final Supplier<Item> FINISH_ITEM = item("parkour_finish", FINISH);

    private static Supplier<Block> pad(String id, ParkourPadBlock.Kind kind, MapColor color) {
        return ModRegistry.BLOCKS.register(id, () -> new ParkourPadBlock(kind, Properties.of().mapColor(color)
                .noCollission().strength(0.5F).sound(SoundType.AMETHYST).lightLevel(s -> 6).pushReaction(PushReaction.DESTROY)));
    }

    private static Supplier<Item> item(String id, Supplier<Block> block) {
        return ModRegistry.ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void init() {}

    public static List<Supplier<Item>> tabItems() {
        return List.of(START_ITEM, CHECKPOINT_ITEM, FINISH_ITEM);
    }
}
