package com.arcaneguilds.pet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** An egg that warms in its carrier's bag and hatches into a pet that suits what they did meanwhile ({@link MysteryEggs}). */
public final class MysteryEgg extends Item {
    private static final String WARMTH = "warmth";

    public MysteryEgg(Properties properties) {
        super(properties);
    }

    static Map<EggRules.Deed, Integer> warmth(ItemStack egg) {
        var t = egg.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(WARMTH);
        var out = new EnumMap<EggRules.Deed, Integer>(EggRules.Deed.class);
        for (var d : EggRules.Deed.values()) if (t.getInt(d.id()) > 0) out.put(d, t.getInt(d.id()));
        return out;
    }

    static void warm(ItemStack egg, EggRules.Deed deed, int by) {
        CustomData.update(DataComponents.CUSTOM_DATA, egg, all -> {
            CompoundTag t = all.getCompound(WARMTH);
            t.putInt(deed.id(), t.getInt(deed.id()) + by);
            all.put(WARMTH, t);
        });
    }

    @Override
    public void appendHoverText(ItemStack egg, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var warmth = warmth(egg);
        lines.add(Component.translatable("item.arcaneguilds.mystery_egg.stage" + EggRules.stage(EggRules.total(warmth))).withColor(0xF0C040));
        var likes = EggRules.likes(warmth, Set.of());
        if (likes != null) lines.add(Component.translatable("item.arcaneguilds.mystery_egg.likes_" + likes.id()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        lines.add(Component.translatable("item.arcaneguilds.mystery_egg.about").withStyle(ChatFormatting.GRAY));
    }
}
