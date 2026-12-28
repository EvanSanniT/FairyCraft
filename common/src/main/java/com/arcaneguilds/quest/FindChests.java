package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.land.Jewels;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Chests that wait for everyone: each player who opens one gets their own finds, once. It is an ordinary chest whose loot
 * table is {@code arcaneguilds:finds/...} and is never emptied, so on a public server the second visitor of a ruin
 * finds as much as the first. Nobody can break one.
 */
public final class FindChests {
    private FindChests() {}

    public static final ResourceKey<LootTable> RUIN = table("ruin"), DUNGEON = table("dungeon"), TREASURE = table("treasure"), KEY = table("key"),
            LANDMARK = table("landmark");
    /** A landmark's place with this name start is where its chest stands (sites_more.FINDS). */
    public static final String LANDMARK_SPOT = "find_";

    private static ResourceKey<LootTable> table(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("finds/" + name));
    }

    static void init() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register((p, hand, pos, face) -> {
            var key = at(p.level(), pos);
            if (key == null || p.isSpectator()) return EventResult.pass();
            if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) open(sp, pos, key);
            return EventResult.interruptTrue();
        });
        BlockEvent.BREAK.register((level, pos, state, p, xp) -> !p.isCreative() && at(level, pos) != null ? EventResult.interruptFalse() : EventResult.pass());
    }

    /**
     * Puts a landmark's chest on its spot, unless something already stands there (content review, Dec 28 2026: every
     * story landmark, in the shared world and in the wild, has a chest that waits for each player).
     */
    public static void placeLandmark(net.minecraft.world.level.LevelAccessor level, BlockPos at, net.minecraft.util.RandomSource random) {
        var here = level.getBlockState(at);
        if (!here.isAir() && !here.canBeReplaced()) {
            if (level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity c && c.getLootTable() == null && here.is(net.minecraft.world.level.block.Blocks.CHEST))
                c.setLootTable(LANDMARK, random.nextLong());
            return;
        }
        level.setBlock(at, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 2);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, random, at, LANDMARK);
    }

    /** The loot table of the find's chest at a spot, or null. Only the server knows. */
    private static ResourceKey<LootTable> at(BlockGetter level, BlockPos pos) {
        var key = level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity c ? c.getLootTable() : null;
        return key != null && key.location().getNamespace().equals("arcaneguilds") && key.location().getPath().startsWith("finds/") ? key : null;
    }

    /** Gives a player their finds from a chest, unless they had them before. */
    public static boolean open(ServerPlayer p, BlockPos pos, ResourceKey<LootTable> key) {
        var level = p.serverLevel();
        if (!Data.get(level).opened.computeIfAbsent(p.getUUID(), k -> new HashSet<>()).add(pos.asLong())) {
            p.displayClientMessage(Component.literal("You have already searched this chest.").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        Data.get(level).setDirty();
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, .8f, 1);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .35f, 1.6f);
        give(p, pos, key, jewel(key, p));
        return true;
    }

    private static int jewel(ResourceKey<LootTable> key, ServerPlayer p) {
        int most = key.equals(RUIN) ? 3000 : key.equals(LANDMARK) ? 5000 : key.equals(TREASURE) ? 7000 : 10_000;
        return most / 2 + 100 * p.getRandom().nextInt(most / 200 + 1);
    }

    /** Rolls a table for a player and hands everything over, with a line in chat that says what it was. */
    static void give(ServerPlayer p, BlockPos pos, ResourceKey<LootTable> key, int jewel) {
        var level = p.serverLevel();
        List<ItemStack> all = new ArrayList<>(level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(
                new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).withLuck(p.getLuck()).create(LootContextParamSets.CHEST)));
        Quests.found(p, key.equals(RUIN) ? "ruin" : key.equals(TREASURE) ? "treasure" : key.equals(LANDMARK) ? "landmark" : "dungeon");
        var line = Component.literal("You find ").withStyle(ChatFormatting.GOLD);
        for (var s : all) {
            if (s.isEmpty()) continue;
            line.append(Component.literal(s.getCount() > 1 ? s.getCount() + " " : "").append(s.getHoverName()).withStyle(s.getRarity().color())).append(", ");
            var stack = s.copy();
            if (!p.getInventory().add(stack)) p.drop(stack, false);
        }
        Jewels.pay(p, jewel, "FairyCraft: treasure");
        p.sendSystemMessage(line.append(Component.literal(Jewels.amount(jewel) + ".").withStyle(ChatFormatting.YELLOW)));
    }

    /** Who has opened which. */
    private static final class Data extends SavedData {
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);
        final Map<UUID, Set<Long>> opened = new HashMap<>();

        static Data get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_find_chests");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            for (String k : tag.getAllKeys()) {
                var set = new HashSet<Long>();
                for (long l : tag.getLongArray(k)) set.add(l);
                d.opened.put(UUID.fromString(k), set);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            opened.forEach((id, set) -> tag.putLongArray(id.toString(), set.stream().mapToLong(Long::longValue).toArray()));
            return tag;
        }
    }
}
