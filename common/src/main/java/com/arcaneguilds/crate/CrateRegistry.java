package com.arcaneguilds.crate;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/** The crates, their keys and their fragments. */
public final class CrateRegistry {
    private CrateRegistry() {}

    public static final Map<CrateKind, Supplier<Block>> BLOCKS = new EnumMap<>(CrateKind.class), PODIUMS = new EnumMap<>(CrateKind.class);
    public static final Map<CrateKind, Supplier<Item>> ITEMS = new EnumMap<>(CrateKind.class), KEYS = new EnumMap<>(CrateKind.class), PODIUM_ITEMS = new EnumMap<>(CrateKind.class),
            FRAGMENTS = new EnumMap<>(CrateKind.class);

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ArcaneGuilds.MODID, Registries.BLOCK_ENTITY_TYPE);
    public static final Supplier<BlockEntityType<CrateBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register("crate", () ->
            BlockEntityType.Builder.of(CrateBlockEntity::new, BLOCKS.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));
    public static final Supplier<BlockEntityType<CratePodiumBlock.Podium>> PODIUM_ENTITY = BLOCK_ENTITIES.register("crate_podium", () ->
            BlockEntityType.Builder.of(CratePodiumBlock.Podium::new, PODIUMS.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));

    static {
        for (var kind : CrateKind.values()) {
            var rarity = switch (kind) {
                case RARE -> Rarity.RARE;
                case EPIC, LEGENDARY, COSMETIC -> Rarity.EPIC;
                default -> Rarity.UNCOMMON;
            };
            // nothing but an operator in creative takes a crate away: not a pick, a blast, a piston, water or fire
            Supplier<Block> block = ModRegistry.BLOCKS.register("crate_" + kind.id(), () -> new CrateBlock(kind, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(-1, 3_600_000).noLootTable().noOcclusion().lightLevel(s -> 7)
                    .sound(kind == CrateKind.RARE || kind == CrateKind.LEGENDARY ? SoundType.STONE : SoundType.WOOD)
                    .isValidSpawn((s, l, p, e) -> false).pushReaction(PushReaction.BLOCK)));
            BLOCKS.put(kind, block);
            ITEMS.put(kind, ModRegistry.ITEMS.register("crate_" + kind.id(), () -> new CrateItem(block.get(), new Item.Properties().fireResistant().rarity(rarity))));
            // the podium it can stand on: as hard to take away as the crate
            Supplier<Block> podium = ModRegistry.BLOCKS.register("crate_podium_" + kind.id(), () -> new CratePodiumBlock(kind, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(-1, 3_600_000).noLootTable().noOcclusion()
                    .sound(kind == CrateKind.RARE || kind == CrateKind.LEGENDARY ? SoundType.STONE : SoundType.WOOD)
                    .isValidSpawn((s, l, p, e) -> false).pushReaction(PushReaction.BLOCK)));
            PODIUMS.put(kind, podium);
            PODIUM_ITEMS.put(kind, ModRegistry.ITEMS.register("crate_podium_" + kind.id(), () -> new CrateItem(podium.get(), new Item.Properties().fireResistant().rarity(rarity))));
            KEYS.put(kind, ModRegistry.ITEMS.register("crate_key_" + kind.id(), () -> new CrateKeyItem(kind, new Item.Properties().fireResistant().rarity(rarity))));
            if (kind.fragments)
                FRAGMENTS.put(kind, ModRegistry.ITEMS.register("key_fragment_" + kind.id(), () -> new KeyFragmentItem(kind, new Item.Properties().rarity(rarity))));
        }
    }

    /** Loads this class, which adds the crates to {@link ModRegistry}'s blocks and items. */
    public static void init() {}

    /** Once the blocks are registered: Fabric makes everything at once, and the block entity needs its blocks. */
    public static void registerLast() {
        BLOCK_ENTITIES.register();
    }
}
