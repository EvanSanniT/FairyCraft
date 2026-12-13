package com.arcaneguilds.world.edolas.wanted;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * E3.4: a Royal Rifleman. Keeps its distance and fires lacrima-driven shots (arrows, so vanilla armour and shields
 * work against them). A rifleman's kill counts as the army's for arrests, as the shooter is the soldier.
 */
public class RoyalRifleman extends RoyalSoldier implements RangedAttackMob {
    public static final float RANGE = 18;

    public RoyalRifleman(EntityType<? extends RoyalRifleman> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.getAvailableGoals().removeIf(g -> g.getGoal() instanceof MeleeAttackGoal);
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 30, RANGE));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        var shot = new Arrow(level(), this, new ItemStack(Items.ARROW), null);
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        double dy = target.getY(0.33) - shot.getY();
        double flat = Math.sqrt(dx * dx + dz * dz);
        shot.shoot(dx, dy + flat * 0.12, dz, 2.2f, 4f);
        shot.setBaseDamage(3);
        shot.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        level().addFreshEntity(shot);
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1f, 1.6f);
    }

}
