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
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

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

    public static final ResourceKey<LootTable> RUIN = table("ruin"), DUNGEON = table("dungeon"), TREASURE = table("treasure"), KEY = table("key");

    private static ResourceKey<LootTable> table(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("finds/" + name));
    }

    static void init() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register((p, hand, pos, face) -> {
            var key = at(p.level(), pos);
            if (key == null) return EventResult.pass();
            if (p.isSpectator()) return EventResult.interruptFalse();
            if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) open(sp, pos, key);
            return EventResult.interruptTrue();
        });
        BlockEvent.BREAK.register((level, pos, state, p, xp) -> !p.isCreative() && at(level, pos) != null ? EventResult.interruptFalse() : EventResult.pass());
    }

    /** The loot table of the find's chest at a spot, or null. Only the server knows. */
    private static ResourceKey<LootTable> at(BlockGetter level, BlockPos pos) {
        var key = level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity c ? c.getLootTable() : null;
        return key != null && key.location().getNamespace().equals("arcaneguilds") && key.location().getPath().startsWith("finds/") ? key : null;
    }

    /** Each player rolls once. Empty chests still open without generating fresh loot. */
    public static boolean open(ServerPlayer p, BlockPos pos, ResourceKey<LootTable> key) {
        var level = p.serverLevel();
        var data = Data.get(level);
        var id = p.getUUID();
        long location = pos.asLong();
        boolean first = data.opened.computeIfAbsent(id, k -> new HashSet<>()).add(location);
        var ref = new Ref(id, location);
        if (first) {
            var loot = new Loot(jewel(key, p));
            for (var stack : roll(p, pos, key)) {
                var rest = loot.items.addItem(stack);
                if (!rest.isEmpty()) com.arcaneguilds.crate.CrateData.get(p.server).keep(id, rest);
            }
            data.pending.put(ref, loot);
            data.setDirty();
            Quests.found(p, key.equals(RUIN) ? "ruin" : key.equals(TREASURE) ? "treasure" : "dungeon");
        }
        var loot = data.pending.get(ref);
        if (loot == null) loot = new Loot(0);
        var view = loot;
        var place = pos.immutable();
        p.openMenu(new SimpleMenuProvider((n, inv, owner) -> new FindMenu(n, inv, level, place, data, ref, view),
                Component.translatable("quest.arcaneguilds.find.title")));
        if (p.containerMenu instanceof FindMenu && level.getBlockEntity(place) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)
            level.blockEvent(place, level.getBlockState(place).getBlock(), 1, 1);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, .8f, 1);
        return first;
    }

    private record Ref(UUID player, long location) {}

    private static final class Loot {
        final SimpleContainer items = new SimpleContainer(53);
        int jewel;

        Loot(int jewel) {
            this.jewel = jewel;
        }
    }

    /** Slots 0..52 are normal take-only slots. Slot 53 is a button, never a transferable coin. */
    private static final class FindMenu extends AbstractContainerMenu {
        private final ServerLevel level;
        private final BlockPos place;
        private final Data data;
        private final Ref ref;
        private final Loot loot;

        FindMenu(int id, Inventory inv, ServerLevel level, BlockPos place, Data data, Ref ref, Loot loot) {
            super(MenuType.GENERIC_9x6, id);
            this.level = level;
            this.place = place;
            this.data = data;
            this.ref = ref;
            this.loot = loot;
            for (int i = 0; i < 53; i++) {
                addSlot(new Slot(loot.items, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                    @Override public void setChanged() {
                        super.setChanged();
                        changed();
                    }
                });
            }
            var wallet = new SimpleContainer(1);
            if (loot.jewel > 0) {
                var icon = new ItemStack(Items.GOLD_NUGGET);
                icon.set(DataComponents.CUSTOM_NAME, Component.translatable("quest.arcaneguilds.find.jewel", Jewels.amount(loot.jewel)));
                wallet.setItem(0, icon);
            }
            addSlot(new Slot(wallet, 0, 152, 108) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
            });
            for (int i = 0; i < 36; i++)
                addSlot(new Slot(inv, (i + 9) % 36, 8 + i % 9 * 18, i < 27 ? 139 + i / 9 * 18 : 197));
        }

        private void changed() {
            if (loot.jewel == 0 && loot.items.isEmpty()) data.pending.remove(ref, loot);
            data.setDirty();
        }

        @Override public boolean stillValid(Player p) {
            return p.level() == level && p.isAlive() && !p.isSpectator() && p.getUUID().equals(ref.player())
                    && p.distanceToSqr(Vec3.atCenterOf(place)) <= 64 && at(level, place) != null;
        }

        @Override public void clicked(int index, int button, ClickType type, Player p) {
            if (p.containerMenu != this || !stillValid(p)) return;
            if (index == 53) {
                if ((type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) && loot.jewel > 0
                        && p instanceof ServerPlayer sp && getCarried().isEmpty()) {
                    int amount = loot.jewel;
                    loot.jewel = 0;
                    getSlot(53).set(ItemStack.EMPTY);
                    changed();
                    Jewels.pay(sp, amount, "FairyCraft: treasure");
                    sp.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .35f, 1.6f);
                }
                return;
            }
            if (type != ClickType.CLONE) super.clicked(index, button, type, p);
        }

        @Override public ItemStack quickMoveStack(Player p, int index) {
            if (index < 0 || index >= 53 || p.containerMenu != this || !stillValid(p)) return ItemStack.EMPTY;
            var slot = getSlot(index);
            var stack = slot.getItem();
            var before = stack.copy();
            if (stack.isEmpty() || !moveItemStackTo(stack, 54, 90, true)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(p, stack);
            return before;
        }

        @Override public void removed(Player p) {
            super.removed(p);
            changed();
            if (level.getBlockEntity(place) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity
                    && level.players().stream().noneMatch(other -> other != p && other.containerMenu instanceof FindMenu menu
                    && menu.place.equals(place)))
                level.blockEvent(place, level.getBlockState(place).getBlock(), 1, 0);
            level.playSound(null, place, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, .8f, 1);
        }
    }

    private static int jewel(ResourceKey<LootTable> key, ServerPlayer p) {
        int most = key.equals(RUIN) ? 3000 : key.equals(TREASURE) ? 7000 : 10_000;
        return most / 2 + 100 * p.getRandom().nextInt(most / 200 + 1);
    }

    private static List<ItemStack> roll(ServerPlayer p, BlockPos pos, ResourceKey<LootTable> key) {
        var level = p.serverLevel();
        return level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(
                new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                        .withLuck(p.getLuck()).create(LootContextParamSets.CHEST));
    }

    /** Treasure maps have no physical chest to revisit. */
    static void give(ServerPlayer p, BlockPos pos, ResourceKey<LootTable> key, int jewel) {
        var all = roll(p, pos, key);
        Quests.found(p, key.equals(RUIN) ? "ruin" : key.equals(TREASURE) ? "treasure" : "dungeon");
        var line = Component.literal("You find ").withStyle(ChatFormatting.GOLD);
        for (var s : all) {
            if (s.isEmpty()) continue;
            line.append(Component.literal(s.getCount() > 1 ? s.getCount() + " " : "").append(s.getHoverName()).withStyle(s.getRarity().color())).append(", ");
            com.arcaneguilds.crate.Crates.deliver(p, s);
        }
        Jewels.pay(p, jewel, "FairyCraft: treasure");
        p.sendSystemMessage(line.append(Component.literal(Jewels.amount(jewel) + ".").withStyle(ChatFormatting.YELLOW)));
    }

    /** Who has opened which. */
    private static final class Data extends SavedData {
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);
        final Map<UUID, Set<Long>> opened = new HashMap<>();

        final Map<Ref, Loot> pending = new HashMap<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_find_chests");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            for (String k : tag.getAllKeys()) {
                if (k.equals("pending")) continue;
                var set = new HashSet<Long>();
                for (long l : tag.getLongArray(k)) set.add(l);
                d.opened.put(UUID.fromString(k), set);
            }
            for (var t : tag.getList("pending", CompoundTag.TAG_COMPOUND)) {
                var entry = (CompoundTag) t;
                var loot = new Loot(entry.getInt("jewel"));
                ContainerHelper.loadAllItems(entry, loot.items.getItems(), registries);
                d.pending.put(new Ref(entry.getUUID("player"), entry.getLong("pos")), loot);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            opened.forEach((id, set) -> tag.putLongArray(id.toString(), set.stream().mapToLong(Long::longValue).toArray()));
            var list = new net.minecraft.nbt.ListTag();
            pending.forEach((ref, loot) -> {
                var entry = new CompoundTag();
                entry.putUUID("player", ref.player());
                entry.putLong("pos", ref.location());
                entry.putInt("jewel", loot.jewel);
                ContainerHelper.saveAllItems(entry, loot.items.getItems(), true, registries);
                list.add(entry);
            });
            tag.put("pending", list);
            return tag;
        }
    }
}
