package com.arcaneguilds.curse;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/** One cursed treasure. Use it to wake it, use it again to put it to sleep; it works from anywhere in the pockets. */
public final class CurseItem extends Item {
    private static final String TAG = "curse";
    public final Curse curse;

    public CurseItem(Curse curse, Properties properties) {
        super(properties);
        this.curse = curse;
    }

    private static CompoundTag read(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(TAG);
    }

    /** Awake, and for this mage. Whoever it is handed to wakes it themselves. */
    static boolean awake(ItemStack stack, UUID who) {
        var t = read(stack);
        return t.hasUUID("who") && t.getUUID("who").equals(who);
    }

    /** The game time from which it lets itself be put to sleep. */
    static long clingsUntil(ItemStack stack) {
        return read(stack).getLong("until");
    }

    static void wake(ItemStack stack, UUID who, long until) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, all -> {
            var t = new CompoundTag();
            t.putUUID("who", who);
            t.putLong("until", until);
            all.put(TAG, t);
        });
    }

    static void sleep(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, all -> all.remove(TAG));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return read(stack).hasUUID("who");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            Curses.use(p, stack, this);
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = "curse.arcaneguilds." + curse.id();
        lines.add(Component.translatable(key + ".good").withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable(key + ".catch").withStyle(ChatFormatting.RED));
        lines.add(Component.translatable(read(stack).hasUUID("who") ? "curse.arcaneguilds.awake" : "curse.arcaneguilds.asleep").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("curse.arcaneguilds.rules").withStyle(ChatFormatting.DARK_GRAY));
    }
}
