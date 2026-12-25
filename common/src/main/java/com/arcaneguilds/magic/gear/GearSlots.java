package com.arcaneguilds.magic.gear;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.mojang.datafixers.util.Pair;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * The two extra armour columns in the player's inventory (Evan, Dec 20), next to the vanilla armour slots:
 * <ul>
 *   <li>slots 0-3: FairyCraft armour (head, chest, legs, feet). It protects you and is never drawn.</li>
 *   <li>slots 4-7: cosmetics. Whatever sits here is what other players see on your body.</li>
 * </ul>
 * Vanilla armour keeps its normal stats in the vanilla slots but is not drawn on players. The columns are not
 * part of the vanilla inventory, so they stay on death. Saved in the player's extra data.
 */
public final class GearSlots {
    private GearSlots() {}

    public static final int SIZE = 8, COSMETIC = 4;
    static final String KEY = "arcaneguilds.gear";
    /** Menu position of the FairyCraft armour column; the cosmetic column sits one slot to its right. */
    public static final int COLUMN_X = 182, COLUMN_Y = 8;

    private static final Map<Player, Gear> GEAR = new WeakHashMap<>();

    /** Set by the client: true while the creative inventory is open, where these slots would land on the hotbar. */
    public static volatile BooleanSupplier hideSlots = () -> false;

    /** Called after a server change, e.g. to broadcast the cosmetics. */
    public static volatile Consumer<ServerPlayer> onChange = p -> {};

    public static synchronized Gear of(Player player) {
        // Entity.equals compares network ids, and a respawned player keeps the old id, so check the owner itself:
        // otherwise the new player would share (and save into) the dead player's columns.
        var gear = GEAR.get(player);
        if (gear == null || gear.owner != player) {
            GEAR.remove(player);
            gear = new Gear(player);
            GEAR.put(player, gear);
        }
        return gear;
    }

    /** The player's columns, read from their saved data on first use on the server. */
    public static Gear ready(Player player) {
        var gear = of(player);
        if (!gear.loaded && player instanceof ServerPlayer sp) gear.load(sp);
        return gear;
    }

    public static ItemStack armour(Player player, Slot slot) {
        return ready(player).getItem(slot.ordinal());
    }

    public static ItemStack cosmetic(Player player, Slot slot) {
        return ready(player).getItem(COSMETIC + slot.ordinal());
    }

    /** Evan (Dec 20): FairyCraft armour can be shown on the body or not, per slot (saved in the player's data). */
    public static final String SHOWN_KEY = "arcaneguilds.gear_shown";

    public static boolean shown(Player player, Slot slot) {
        return player instanceof ServerPlayer sp
                && (com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(sp).getInt(SHOWN_KEY) & (1 << slot.ordinal())) != 0;
    }

    public static void toggleShown(ServerPlayer player, Slot slot) {
        if (Wardrobe.hides(player, Wardrobe.Part.ARMOUR)) {
            // All armour was hidden on the My Look page: this piece is wanted back.
            Wardrobe.showArmour(player);
            if (shown(player, slot)) return;
        }
        var extra = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(player);
        extra.putInt(SHOWN_KEY, extra.getInt(SHOWN_KEY) ^ (1 << slot.ordinal()));
        onChange.accept(player);
    }

    /** Shows every FairyCraft piece that is worn. */
    public static void showAll(ServerPlayer player) {
        com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(player).putInt(SHOWN_KEY, (1 << COSMETIC) - 1);
    }

    /** Whether others see any armour on the player. Someone who wears none and hides none counts as showing it. */
    public static boolean showing(ServerPlayer player) {
        if (Wardrobe.hides(player, Wardrobe.Part.ARMOUR)) return false;
        boolean any = false;
        for (Slot slot : Slot.values()) {
            if (!look(player, slot).isEmpty()) return true;
            any |= !armour(player, slot).isEmpty();
        }
        return !any;
    }

    /** What viewers see for {@code slot}: nothing if armour is hidden, the cosmetic, else the FairyCraft piece if it is shown, else nothing. */
    public static ItemStack look(Player player, Slot slot) {
        if (player instanceof ServerPlayer sp && Wardrobe.hides(sp, Wardrobe.Part.ARMOUR)) return ItemStack.EMPTY;
        var cosmetic = cosmetic(player, slot);
        if (!cosmetic.isEmpty()) return cosmetic;
        var armour = armour(player, slot);
        return !armour.isEmpty() && shown(player, slot) ? armour : ItemStack.EMPTY;
    }

    /** The FairyCraft slot for a vanilla equipment slot, or null (hands, body). */
    public static Slot slotFor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Slot.HEAD;
            case CHEST -> Slot.CHEST;
            case LEGS -> Slot.LEGS;
            case FEET -> Slot.FEET;
            default -> null;
        };
    }

    /** Whether {@code stack} may go in gear slot {@code index}. */
    public static boolean fits(int index, ItemStack stack) {
        if (stack.isEmpty()) return true;
        Slot slot = Slot.values()[index % COSMETIC];
        if (index < COSMETIC) return FairyArmourItem.slotOf(stack) == slot && !FairyArmourItem.setOf(stack).isEmpty();
        // Cosmetics: any wearable piece for that body slot, shown as a look only (no stats from this column).
        // A spare FairyCraft piece here shows its own 3D look.
        if (FairyArmourItem.slotOf(stack) == slot) return !FairyArmourItem.setOf(stack).isEmpty();
        return stack.getItem() instanceof ArmorItem armor && slotFor(armor.getEquipmentSlot()) == slot;
    }

    /** Loads the saved columns once the player's data is read (login, respawn). */
    public static void load(ServerPlayer player) {
        of(player).load(player);
    }

    /** The 8 slots for a player's inventory menu (added by the InventoryMenu mixin). */
    public static java.util.List<net.minecraft.world.inventory.Slot> slots(Player owner) {
        var gear = of(owner);
        var list = new java.util.ArrayList<net.minecraft.world.inventory.Slot>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            int x = COLUMN_X + (i / COSMETIC) * 18, y = COLUMN_Y + (i % COSMETIC) * 18;
            list.add(new GearSlot(gear, i, x, y));
        }
        return list;
    }

    // The vanilla empty armour slot icons, named directly so this class never loads InventoryMenu during mod setup.
    private static final ResourceLocation BLOCK_ATLAS = ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");
    private static final ResourceLocation[] EMPTY = {
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots")};

    public static final class GearSlot extends net.minecraft.world.inventory.Slot {
        GearSlot(Gear gear, int index, int x, int y) {
            super(gear, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return fits(getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean isActive() {
            return !hideSlots.getAsBoolean();
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(BLOCK_ATLAS, EMPTY[getContainerSlot() % COSMETIC]);
        }

        public boolean cosmetic() {
            return getContainerSlot() >= COSMETIC;
        }
    }

    public static final class Gear extends SimpleContainer {
        private final Player owner;
        private boolean loaded, loading;

        Gear(Player owner) {
            super(SIZE);
            this.owner = owner;
        }

        void load(ServerPlayer player) {
            var tag = PlayerStore.INSTANCE.extra(player).getCompound(KEY);
            var items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, items, player.registryAccess());
            loading = true;
            for (int i = 0; i < SIZE; i++) setItem(i, items.get(i));
            loading = false;
            loaded = true;
        }

        public boolean loaded() {
            return loaded;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading || !loaded || !(owner instanceof ServerPlayer player)) return;
            var items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            for (int i = 0; i < SIZE; i++) items.set(i, getItem(i));
            var tag = new CompoundTag();
            ContainerHelper.saveAllItems(tag, items, true, player.registryAccess());
            PlayerStore.INSTANCE.extra(player).put(KEY, tag);
            onChange.accept(player);
        }

        @Override
        public boolean stillValid(Player player) {
            return player == owner;
        }
    }
}
