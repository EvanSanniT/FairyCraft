package com.arcaneguilds.magic.gear;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

/**
 * One piece of a FairyCraft armour set (Evan, Dec 20): a real item worn in the FairyCraft armour column of the
 * inventory, never drawn on the body. There is one item per slot; the set it belongs to is stored on the stack.
 */
public class FairyArmourItem extends Item {
    static final String SET = "set";
    public final Slot slot;

    public FairyArmourItem(Slot slot, Properties properties) {
        super(properties);
        this.slot = slot;
    }

    /** A stack of {@code setId}'s {@code slot} piece. */
    public static ItemStack stack(Slot slot, String setId) {
        var stack = new ItemStack(ModRegistry.FAIRY_ARMOUR.get(slot).get());
        var tag = new CompoundTag();
        tag.putString(SET, setId);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** The set id on a FairyCraft armour stack, or "" for anything else. */
    public static String setOf(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FairyArmourItem)) return "";
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(SET);
    }

    public static Slot slotOf(ItemStack stack) {
        return stack.getItem() instanceof FairyArmourItem item ? item.slot : null;
    }

    /** True when {@code stack} is the {@code slot} piece of {@code setId}. */
    public static boolean is(ItemStack stack, Slot slot, String setId) {
        return slotOf(stack) == slot && setOf(stack).equals(setId);
    }

    @Override
    public Component getName(ItemStack stack) {
        String set = setOf(stack);
        if (set.isEmpty()) return super.getName(stack);
        return Component.translatable("item.arcaneguilds.fairy_armour.named", Armour.title(set),
                Component.translatable("armour.arcaneguilds.slot." + slot.id()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String id = setOf(stack);
        var set = id.isEmpty() ? null : MagicKits.armour().town().get(id);
        if (set == null) return;
        var piece = set.piece(slot);
        lines.add(Component.translatable("item.arcaneguilds.fairy_armour.stats", piece.defense(),
                String.format(java.util.Locale.ROOT, "%.1f", piece.toughness())).withStyle(ChatFormatting.BLUE));
        lines.add(Component.translatable("item.arcaneguilds.fairy_armour.rating", set.rating()).withStyle(ChatFormatting.GRAY));
        if (set.rarity() != null)
            lines.add(Component.literal(set.rarity().label).withColor(set.rarity().color));
        lines.add(Component.translatable("item.arcaneguilds.fairy_armour.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Crouch + use: make a cosmetic copy of this piece (no stats) to wear in the cosmetic column (Evan, Dec 20). */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        var held = player.getItemInHand(hand);
        String set = setOf(held);
        if (!player.isShiftKeyDown() || set.isEmpty()) return net.minecraft.world.InteractionResultHolder.pass(held);
        if (!level.isClientSide) {
            var copy = FairyCosmeticItem.stack(slot, set);
            if (!player.getInventory().add(copy)) player.drop(copy, false);
            player.displayClientMessage(Component.translatable("item.arcaneguilds.fairy_cosmetic.made",
                    Armour.title(set)), true);
            level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.3f);
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

}
