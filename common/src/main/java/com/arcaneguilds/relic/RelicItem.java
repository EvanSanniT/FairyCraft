package com.arcaneguilds.relic;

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

import java.time.LocalDate;
import java.util.List;

/** One relic. Its number and its finder are written on it; using it shows it to everyone near. */
public final class RelicItem extends Item {
    private static final String TAG = "relic";
    public final Relic relic;

    public RelicItem(Relic relic, Properties properties) {
        super(properties);
        this.relic = relic;
    }

    static ItemStack write(ItemStack stack, int number, String finder, long day) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, all -> {
            var t = new CompoundTag();
            t.putInt("number", number);
            t.putString("finder", finder);
            t.putLong("day", day);
            all.put(TAG, t);
        });
        return stack;
    }

    static CompoundTag read(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(TAG);
    }

    public static int number(ItemStack stack) {
        return read(stack).getInt("number");
    }

    @Override
    public Component getName(ItemStack stack) {
        int n = number(stack);
        return n == 0 ? super.getName(stack) : Component.translatable("relic.arcaneguilds.numbered", super.getName(stack), n);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            Relics.show(p, this, stack);
            player.getCooldowns().addCooldown(this, Relics.SHOW + 60);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var t = read(stack);
        if (t.getInt("number") == 0) lines.add(Component.translatable("relic.arcaneguilds.replica").withStyle(ChatFormatting.DARK_GRAY));
        else {
            lines.add(Component.translatable("relic.arcaneguilds.one_of", t.getInt("number"), Relic.COPIES).withColor(relic.colour));
            lines.add(Component.translatable("relic.arcaneguilds.found_by", t.getString("finder"), LocalDate.ofEpochDay(t.getLong("day")).toString()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("relic.arcaneguilds." + relic.id() + ".about").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        lines.add(Component.translatable("relic.arcaneguilds.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
