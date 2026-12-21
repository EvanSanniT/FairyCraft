package com.arcaneguilds.world.edolas.lacrima;

import com.arcaneguilds.core.platform.PlayerStore;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Step 4.11 (Evan, Dec 18 2026): in Edolas a mage's Mana does not come back by itself; only lacrima food brings it
 * back. Eating one restores part of the Mana bar at once and lets Mana regenerate in Edolas for a while.
 * Outside Edolas it is ordinary food with a small Mana top-up.
 */
public class LacrimaFoodItem extends Item {
    static final String FED_UNTIL = "arcaneguilds.lacrima_fed_until";

    final float manaShare;
    final int seconds;

    public LacrimaFoodItem(Properties props, float manaShare, int seconds) {
        super(props);
        this.manaShare = manaShare;
        this.seconds = seconds;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (eater instanceof ServerPlayer p) {
            var d = PlayerStore.INSTANCE.magic(p);
            d.regen(d.maxMana() * manaShare);
            PlayerStore.INSTANCE.setMagic(p, d);
            var tag = PlayerStore.INSTANCE.extra(p);
            long until = level.getGameTime() + seconds * 20L;
            tag.putLong(FED_UNTIL, Math.max(until, tag.getLong(FED_UNTIL)));
            if (com.arcaneguilds.world.edolas.EdolasMagic.inEdolas(p))
                p.displayClientMessage(Component.literal("The lacrima warms your Mana: it flows for " + seconds + " s")
                        .withStyle(ChatFormatting.AQUA), true);
        }
        return super.finishUsingItem(stack, level, eater);
    }

    /** True while the last lacrima food still lets Mana regenerate in Edolas. */
    public static boolean fed(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getLong(FED_UNTIL) > p.level().getGameTime();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Restores " + Math.round(manaShare * 100) + "% Mana").withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("In Edolas: Mana regenerates for " + seconds + " s").withStyle(ChatFormatting.GRAY));
    }
}
