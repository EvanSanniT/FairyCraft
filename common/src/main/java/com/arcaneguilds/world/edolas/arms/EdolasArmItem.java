package com.arcaneguilds.world.edolas.arms;

import com.arcaneguilds.world.edolas.arms.ArmRules.Form;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * E3.3: one class for every Edolas arm. What each does lives in {@link Arms}; this class wires the item hooks
 * (held charge and release, clicks, melee hits) and the soulbinding checks to it.
 */
public final class EdolasArmItem extends Item {
    public final Kind kind;

    public EdolasArmItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && !Legendaries.mayUse(sp, stack))
            return InteractionResultHolder.fail(stack);
        if (kind == Kind.TEN_FORM_SPEAR && player.isShiftKeyDown()) {
            if (!level.isClientSide) Arms.cycleForm(player, stack);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (kind.charged()) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        if (kind == Kind.CONDUCTORS_BATON) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) Arms.conduct(sp, stack, !player.isShiftKeyDown());
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return kind.charged() ? 72000 : 0;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind == Kind.AIR_SHATTER_CANNON ? UseAnim.BOW : kind.charged() ? UseAnim.SPEAR : UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!level.isClientSide && getUseDuration(stack, entity) - remaining == ArmRules.CHARGE_TICKS)
            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p)) return;
        if (!ArmRules.charged(getUseDuration(stack, entity) - remaining)) return;
        Arms.release(p, stack, kind);
        p.getCooldowns().addCooldown(this, 10);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer p && Legendaries.mayUse(p, stack)) Arms.meleeHit(p, stack, kind, target);
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) return;
        if (!Charges.charged(stack)) Charges.set(stack, kind.maxCharges, kind.maxCharges);
        if (kind.legendary && entity instanceof ServerPlayer p) Legendaries.inventoryTick(p, stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kind.legendary;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatableWithFallback("item.arcaneguilds." + kind.id + ".desc", "").withStyle(ChatFormatting.GRAY));
        if (kind == Kind.TEN_FORM_SPEAR)
            lines.add(Component.literal(Arms.form(stack).title() + " (sneak-use to change)").withStyle(ChatFormatting.GOLD));
        String cost = kind.legendary ? kind.multiplier + "× charge cost: " : "Charge cost: ";
        lines.add(Component.literal(cost + ArmRules.cost(kind, Arms.form(stack)) + " per use").withStyle(ChatFormatting.DARK_AQUA));
        if (kind.illegal())
            lines.add(Component.literal("Illegal in the kingdom: Wanted if a soldier sees it").withStyle(ChatFormatting.RED));
        String owner = Legendaries.ownerName(stack);
        if (kind.legendary)
            lines.add(Component.literal(owner == null ? "Soulbound: binds to whoever carries it first" : "Soulbound to " + owner)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
