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
    private static final Map<Integer, String> REQUIPS = new HashMap<>();
    private static final Map<Integer, ItemStack> BELT = new HashMap<>();

    static ItemStack belt(int owner) { return BELT.getOrDefault(owner, ItemStack.EMPTY); }

    static void receive(CompoundTag t) {
        int owner = t.getInt("owner");
        BELT.remove(owner);
        var icon = net.minecraft.resources.ResourceLocation.tryParse(t.getString("belt_item"));
        if (icon != null) net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(icon)
                .ifPresent(item -> BELT.put(owner, new ItemStack(item)));
        String req = t.getString("requip");
        if (req.isEmpty()) REQUIPS.remove(owner);
        else REQUIPS.put(owner, req);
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

    /** The stack the armour layer should draw for {@code slot}: hidden if Requip active or no cosmetic, else cosmetic. Mobs keep worn. */
    public static ItemStack drawn(LivingEntity entity, EquipmentSlot slot, ItemStack worn) {
        if (!(entity instanceof Player)) return worn;
        if (!requip(entity.getId()).isEmpty()) return ItemStack.EMPTY;
        Slot gear = GearSlots.slotFor(slot);
        if (gear == null) return worn;
        var looks = LOOKS.get(entity.getId());
        return looks == null ? ItemStack.EMPTY : looks[gear.ordinal()];
    }

    public static String requip(int playerId) {
        return REQUIPS.getOrDefault(playerId, "");
    }

    static void benchRequip(int id, String armourId) {
        if (armourId == null || armourId.isEmpty()) REQUIPS.remove(id);
        else REQUIPS.put(id, armourId);
    }

    /** The look a player shows for {@code slot} (empty if none). */
    static ItemStack look(int playerId, Slot slot) {
        var looks = LOOKS.get(playerId);
        return looks == null ? ItemStack.EMPTY : looks[slot.ordinal()];
    }

    /** Bench: dress entity {@code id} in armour set number {@code set} (all four pieces). */
    static void benchLook(int id, int set) {
        if (set < 0 || set >= ArmourModels.SETS.length) {
            LOOKS.remove(id);
            return;
        }
        var looks = new ItemStack[4];
        for (Slot slot : Slot.values())
            looks[slot.ordinal()] = com.arcaneguilds.magic.gear.FairyArmourItem.stack(slot, ArmourModels.SETS[set]);
        LOOKS.put(id, looks);
    }

    static Map<Integer, String> requips() {
        return REQUIPS;
    }

    static void clear() {
        LOOKS.clear();
        REQUIPS.clear();
        BELT.clear();
    }

    /** Client hooks: hide the gear slots in the creative inventory, forget looks on logout. */
    public static void init() {
        GearSlots.hideSlots = () -> Minecraft.getInstance().screen
                instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
        dev.architectury.event.events.client.ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> clear());
    }
}
