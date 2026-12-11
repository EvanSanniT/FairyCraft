package com.arcaneguilds.world.edolas.wanted;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * E3.2: a Royal Army soldier. It ignores players who aren't Wanted and goes after those who are. Patrol soldiers
 * are sent after one player and stand down (and leave) once that player is no longer Wanted or gets away.
 * The Fairy Hunter is the squad's elite, sent at 4 stars and up. E3.4 gives the army its lancers and riflemen.
 */
public class RoyalSoldier extends PathfinderMob {
    public enum Rank {
        SOLDIER("Royal Soldier"),
        HUNTER("Fairy Hunter");

        public final String title;

        Rank(String title) {
            this.title = title;
        }
    }

    /** Seconds a patrol soldier waits with nobody to chase before it leaves. */
    public static final int STAND_DOWN_SECONDS = 30;

    private @Nullable UUID hunting;
    private int idleSeconds;

    public RoyalSoldier(EntityType<? extends RoyalSoldier> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(rank() == Rank.HUNTER ? Items.IRON_AXE : Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    public static AttributeSupplier.Builder hunterAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.ARMOR_TOUGHNESS, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    public Rank rank() {
        return getType() == WantedRegistry.FAIRY_HUNTER.get() ? Rank.HUNTER : Rank.SOLDIER;
    }

    public @Nullable UUID hunting() {
        return hunting;
    }

    public void hunt(@Nullable ServerPlayer p) {
        hunting = p == null ? null : p.getUUID();
        idleSeconds = 0;
        if (p != null) setTarget(p);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                e -> e instanceof ServerPlayer p && Wanted.stars(p) > 0));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 != 0) return;
        // Nobody Wanted to chase: drop the target.
        if (getTarget() instanceof ServerPlayer t && Wanted.stars(t) == 0 && getLastHurtByMob() != t) setTarget(null);
        if (hunting == null) return;
        var server = getServer();
        ServerPlayer quarry = server == null ? null : server.getPlayerList().getPlayer(hunting);
        boolean onTrail = quarry != null && quarry.level() == level() && Wanted.stars(quarry) > 0
                && quarry.distanceToSqr(this) < 96 * 96 && !quarry.isSpectator();
        if (onTrail) {
            idleSeconds = 0;
            if (getTarget() == null) setTarget(quarry);
        } else if (++idleSeconds >= STAND_DOWN_SECONDS) {
            discard();  // the patrol goes back to barracks
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hunting != null) tag.putUUID("hunting", hunting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hunting = tag.hasUUID("hunting") ? tag.getUUID("hunting") : null;
    }
}
