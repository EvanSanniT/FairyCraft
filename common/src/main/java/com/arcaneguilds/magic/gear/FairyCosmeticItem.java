package com.arcaneguilds.magic.gear;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Armour;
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
 * The cosmetic copy of a FairyCraft armour piece (Evan, Dec 20): no stats, worn in the cosmetic column, drawn on the
 * body in the set's own 3D look. A player gets one by crouching and using a real piece they own.
 */
public class FairyCosmeticItem extends Item {
    public final Slot slot;

    public FairyCosmeticItem(Slot slot, Properties properties) {
        super(properties);
        this.slot = slot;
    }

    public static ItemStack stack(Slot slot, String setId) {
        var stack = new ItemStack(ModRegistry.FAIRY_COSMETIC.get(slot).get());
        var tag = new CompoundTag();
        tag.putString(FairyArmourItem.SET, setId);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static String setOf(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FairyCosmeticItem)) return "";
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(FairyArmourItem.SET);
    }

    public static Slot slotOf(ItemStack stack) {
        return stack.getItem() instanceof FairyCosmeticItem item ? item.slot : null;
    }

    /** The set whose look this stack shows: a real piece or a cosmetic copy, else "". */
    public static String lookOf(ItemStack stack) {
        String set = FairyArmourItem.setOf(stack);
        return set.isEmpty() ? setOf(stack) : set;
    }

    @Override
    public Component getName(ItemStack stack) {
        String set = setOf(stack);
        if (set.isEmpty()) return super.getName(stack);
        return Component.translatable("item.arcaneguilds.fairy_cosmetic.named", Armour.title(set),
                Component.translatable("armour.arcaneguilds.slot." + slot.id()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.arcaneguilds.fairy_cosmetic.hint").withStyle(ChatFormatting.GRAY));
    }
}
