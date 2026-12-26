package com.arcaneguilds.auction;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.world.edolas.arms.EdolasArmItem;
import com.arcaneguilds.world.edolas.arms.Legendaries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.Locale;

/** What the auction house needs to know about an item: its type, its name, and whether it may be sold at all. */
public final class AuctionItems {
    private AuctionItems() {}

    public static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    public static AuctionRules.Category category(ItemStack s) {
        var item = s.getItem();
        if (s.has(DataComponents.FOOD) || s.has(DataComponents.POTION_CONTENTS)) return AuctionRules.Category.FOOD;
        if (item instanceof BlockItem) return AuctionRules.Category.BLOCKS;
        if (item instanceof ArmorItem || item instanceof FairyArmourItem || item instanceof ElytraItem)
            return AuctionRules.Category.ARMOUR;
        if (item instanceof SwordItem || item instanceof ProjectileWeaponItem
                || item instanceof TridentItem || item instanceof MaceItem || item instanceof ShieldItem
                || item instanceof EdolasArmItem) return AuctionRules.Category.WEAPONS;
        if (item instanceof EnchantedBookItem || id(s).startsWith(ArcaneGuilds.MODID + ":")) return AuctionRules.Category.MAGIC;
        if (s.has(DataComponents.TOOL) || s.isDamageableItem()) return AuctionRules.Category.TOOLS;
        return AuctionRules.Category.OTHER;
    }

    /** True if every word of {@code search} is in the item's name, its id or the seller's name. */
    static boolean matches(AuctionData.Listing l, String search) {
        if (search.isBlank()) return true;
        String in = (l.stack().getHoverName().getString() + " " + l.itemId().replace('_', ' ') + " " + l.sellerName())
                .toLowerCase(Locale.ROOT);
        for (String word : search.toLowerCase(Locale.ROOT).trim().split("\\s+")) if (!in.contains(word)) return false;
        return true;
    }

    /** Why an item can't be sold, or null. Looks inside shulker boxes and bundles too. */
    public static String refusal(ItemStack s, HolderLookup.Provider registries) {
        if (s.isEmpty()) return "Hold the item you want to sell in your main hand.";
        if (bound(s)) return "That is bound to a player, or holds something that is. It can't be sold.";
        try {
            if (s.save(registries).sizeInBytes() > AuctionRules.MAX_ITEM_BYTES)
                return "That holds too much for the auction house. Empty it a little and try again.";
        } catch (RuntimeException e) {
            return "That item can't be stored in the auction house.";
        }
        return null;
    }

    /** A focus, a practice copy or a soulbound legendary: useless to anyone else, so never sold. */
    static boolean bound(ItemStack s) {
        if (s.isEmpty()) return false;
        if (PracticeArena.isPracticeItem(s) || Legendaries.owner(s) != null) return true;
        if (s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().hasUUID("owner")) return true;
        for (ItemStack in : s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems())
            if (bound(in)) return true;
        for (ItemStack in : s.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).items())
            if (bound(in)) return true;
        return false;
    }

    /** True if the whole stack fits in the 36 main slots, so nothing is ever dropped or lost on the way. */
    public static boolean fits(Inventory inv, ItemStack s) {
        int room = 0;
        for (ItemStack in : inv.items) {
            if (in.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(in, s)) room += Math.max(0, in.getMaxStackSize() - in.getCount());
        }
        return room >= s.getCount();
    }
}
