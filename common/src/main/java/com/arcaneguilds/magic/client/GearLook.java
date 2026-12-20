package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What armour players show (Evan, Dec 20): only their cosmetic column. Worn vanilla armour and FairyCraft armour are
 * never drawn. The server sends each player's cosmetics with the rank sync. Requip gets its own layer later (4.13).
 */
public final class GearLook {
    private GearLook() {}

    private static final Map<Integer, ItemStack[]> LOOKS = new HashMap<>();

    static void receive(CompoundTag t) {
        if (!t.contains("cosmetics", Tag.TAG_LIST)) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = t.getList("cosmetics", Tag.TAG_COMPOUND);
        var looks = new ItemStack[4];
        boolean any = false;
        for (int i = 0; i < 4; i++) {
            var tag = i < list.size() ? list.getCompound(i) : new CompoundTag();
            looks[i] = tag.isEmpty() ? ItemStack.EMPTY : ItemStack.parseOptional(mc.level.registryAccess(), tag);
            any |= !looks[i].isEmpty();
        }
        if (any) LOOKS.put(t.getInt("owner"), looks);
        else LOOKS.remove(t.getInt("owner"));
    }

    /** The stack the armour layer should draw for {@code slot}: the cosmetic for players, the real item for mobs. */
    public static ItemStack drawn(LivingEntity entity, EquipmentSlot slot, ItemStack worn) {
        if (!(entity instanceof Player)) return worn;
        Slot gear = GearSlots.slotFor(slot);
        if (gear == null) return worn;
        var looks = LOOKS.get(entity.getId());
        return looks == null ? ItemStack.EMPTY : looks[gear.ordinal()];
    }

    /** The look a player shows for {@code slot} (empty if none). */
    static ItemStack look(int playerId, Slot slot) {
        var looks = LOOKS.get(playerId);
        return looks == null ? ItemStack.EMPTY : looks[slot.ordinal()];
    }

    /** Bench: dress entity {@code id} in armour set number {@code set} (all four cosmetic pieces). */
    static void benchLook(int id, int set) {
        if (set < 0 || set >= ArmourModels.SETS.length) {
            LOOKS.remove(id);
            return;
        }
        var looks = new ItemStack[4];
        for (Slot slot : Slot.values())
            looks[slot.ordinal()] = com.arcaneguilds.magic.gear.FairyCosmeticItem.stack(slot, ArmourModels.SETS[set]);
        LOOKS.put(id, looks);
    }

    static void clear() {
        LOOKS.clear();
    }

    /** Client hooks: hide the gear slots in the creative inventory, forget looks on logout. */
    public static void init() {
        GearSlots.hideSlots = () -> Minecraft.getInstance().screen
                instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
        dev.architectury.event.events.client.ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> clear());
    }
}
