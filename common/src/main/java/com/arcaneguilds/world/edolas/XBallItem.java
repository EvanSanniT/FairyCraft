package com.arcaneguilds.world.edolas;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** E1.3: swallow an X-Ball to use Earth Land magic in Edolas for 10 minutes. One at a time, then a 30-minute wait. */
public final class XBallItem extends Item {
    public XBallItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (com.arcaneguilds.world.edolas.lacrima.Charges.dead(stack)) {  // E4.4
            if (!level.isClientSide) {
                com.arcaneguilds.world.edolas.lacrima.Charges.drain(stack);
                player.displayClientMessage(Component.literal("It's only a glass bead now. The magic in it is gone."), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (EdolasMagic.hasXBall(player)) {
            if (!level.isClientSide) player.displayClientMessage(Component.literal(EdolasMagic.ALREADY_ACTIVE), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            player.addEffect(new MobEffectInstance(EdolasMagic.xBallEffect(), EdolasMagic.X_BALL_TICKS));
            if (level.getServer() != null)
                com.arcaneguilds.world.edolas.lacrima.MagicReserves.get(level.getServer()).xBallUsed(level.getServer());
            if (player instanceof net.minecraft.server.level.ServerPlayer sp)
                com.arcaneguilds.world.edolas.faction.Factions.xBallUsed(sp);  // E3.1
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, .6f, 1.4f);
        }
        player.getCooldowns().addCooldown(this, EdolasMagic.X_BALL_COOLDOWN_TICKS);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatableWithFallback("item.arcaneguilds.x_ball.desc",
                "Lets Earth Land magic work in Edolas for 10 minutes.").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
