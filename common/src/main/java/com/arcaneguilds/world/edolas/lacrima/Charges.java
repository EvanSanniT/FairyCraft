package com.arcaneguilds.world.edolas.lacrima;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * E2.3: Edolas items hold lacrima charges ({@code charges} and {@code max_charges} in the stack's custom data).
 * Spending charges drains the Magic Reserves; a Charging Station refills them from Lacrima Shards.
 */
public final class Charges {
    public static final String CHARGES = "charges", MAX = "max_charges";
    /** E4.4: set on a relic once the finale has drained Edolas's lacrima. It keeps its name and does nothing. */
    public static final String DRAINED = "drained";
    /** E4.4: true once the finale has run on this server (set when the server starts and when staff run it). */
    private static volatile boolean over;
    /** Charges restored by one Lacrima Shard at a Charging Station. */
    public static final int PER_SHARD = 4;

    private Charges() {}

    public static boolean over() {
        return over;
    }

    public static void setOver(boolean value) {
        over = value;
    }

    public static boolean drained(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(DRAINED);
    }

    /** Marks a relic drained: no charge left, and a line under its name saying why. */
    public static void drain(ItemStack stack) {
        if (drained(stack)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putBoolean(DRAINED, true);
            if (tag.contains(MAX)) tag.putInt(CHARGES, 0);
        });
        var lore = new java.util.ArrayList<>(stack.getOrDefault(DataComponents.LORE, net.minecraft.world.item.component.ItemLore.EMPTY).lines());
        lore.add(net.minecraft.network.chat.Component.literal("Drained relic: its lacrima went with Edolas's magic")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY, net.minecraft.ChatFormatting.ITALIC));
        stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
    }

    /** True if this stack can't hold lacrima any more: drained, or the finale has run. */
    public static boolean dead(ItemStack stack) {
        return over || drained(stack);
    }

    public static boolean charged(ItemStack stack) {
        return max(stack) > 0;
    }

    public static int get(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(CHARGES);
    }

    public static int max(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(MAX);
    }

    public static void set(ItemStack stack, int charges, int max) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt(MAX, max);
            tag.putInt(CHARGES, Math.max(0, Math.min(max, charges)));
        });
    }

    /** Spends charges if there are enough; returns false (and spends nothing) otherwise. */
    public static boolean spend(ItemStack stack, int n, MinecraftServer server) {
        if (dead(stack)) {
            if (charged(stack)) drain(stack);
            return false;
        }
        int have = get(stack);
        if (!charged(stack) || have < n) return false;
        set(stack, have - n, max(stack));
        if (server != null) MagicReserves.get(server).chargesSpent(server, n);
        return true;
    }

    /** Shards needed to fill this stack from its current charge. */
    public static int shardsToFill(ItemStack stack) {
        if (dead(stack)) return 0;
        int missing = max(stack) - get(stack);
        return missing <= 0 ? 0 : (missing + PER_SHARD - 1) / PER_SHARD;
    }

    public static String label(ItemStack stack) {
        return "Charge " + get(stack) + "/" + max(stack);
    }
}
