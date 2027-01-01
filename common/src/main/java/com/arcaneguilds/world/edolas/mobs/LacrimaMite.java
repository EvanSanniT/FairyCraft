package com.arcaneguilds.world.edolas.mobs;

import com.arcaneguilds.world.edolas.lacrima.Charges;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * E3.4: a Lacrima Mite, a crystal-backed pest of Edolas caves and mines. Each bite drains 1 charge from a charged
 * item the player carries (the held item first). The charge isn't spent as magic, so the reserves don't move.
 */
public class LacrimaMite extends Monster {
    public LacrimaMite(EntityType<? extends LacrimaMite> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8)
                .add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                com.arcaneguilds.world.edolas.wanted.Wanted::fairGame));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof ServerPlayer p) drain(p);
        return hit;
    }

    /** Takes 1 charge from the player's held charged item, else the first charged one they carry. */
    public static ItemStack drain(ServerPlayer p) {
        ItemStack victim = ItemStack.EMPTY;
        for (ItemStack s : new ItemStack[] {p.getMainHandItem(), p.getOffhandItem()})
            if (Charges.charged(s) && Charges.get(s) > 0) {
                victim = s;
                break;
            }
        if (victim.isEmpty())
            for (ItemStack s : p.getInventory().items)
                if (Charges.charged(s) && Charges.get(s) > 0) {
                    victim = s;
                    break;
                }
        if (victim.isEmpty()) return victim;
        Charges.set(victim, Charges.get(victim) - 1, Charges.max(victim));
        p.displayClientMessage(Component.literal("A mite drains your " + victim.getHoverName().getString() + " (" + Charges.label(victim) + ")")
                .withStyle(ChatFormatting.AQUA), true);
        ((ServerLevel) p.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                p.getX(), p.getY() + 1, p.getZ(), 6, .3, .4, .3, .05);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, net.minecraft.sounds.SoundSource.HOSTILE, .8f, 1.6f);
        return victim;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }
}
