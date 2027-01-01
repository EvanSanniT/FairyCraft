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
 * The Fairy Hunter is the squad's elite, sent at 4 stars and up. E3.4 adds lancers (longer, harder-hitting
 * thrusts that knock you back) and riflemen (who shoot from range), and garrison patrols that walk Royal land
 * whether or not anyone is Wanted, and leave once no player is near.
 */
public class RoyalSoldier extends PathfinderMob {
    public enum Rank {
        SOLDIER("Royal Soldier", "royal_soldier"),
        LANCER("Royal Lancer", "royal_lancer"),
        RIFLEMAN("Royal Rifleman", "royal_rifleman"),
        HUNTER("Crimson Huntress", "fairy_hunter"),
        // E3.7: the captains (bosses), on the same frame in their own colours.
        ROSE_CAPTAIN("Thorn Captain", "rose_captain"),
        CONDUCTOR("The Conductor", "conductor"),
        CHIEF_OF_STAFF("Lord Steward", "chief_of_staff"),
        PANTHER_CAPTAIN("Ironclaw Captain", "panther_captain"),
        // E4.1: the Fairy Hunter boss, in the hunter's armour, a head taller.
        LEGION_HUNTER("The Crimson Huntress", "fairy_hunter");

        public final String title, texture;

        Rank(String title, String texture) {
            this.title = title;
            this.texture = texture;
        }

        public boolean captain() {
            return ordinal() >= ROSE_CAPTAIN.ordinal();
        }
    }

    /** Seconds a patrol soldier waits with nobody to chase before it leaves. */
    public static final int STAND_DOWN_SECONDS = 30;

    private @Nullable UUID hunting;
    private int idleSeconds;
    /** E3.7: called in by a boss; fights whoever is near and leaves once the boss is gone. */
    private @Nullable UUID escort;
    /** E3.4: an ambient patrol on Royal land rather than one sent after someone. */
    private boolean garrison;

    public RoyalSoldier(EntityType<? extends RoyalSoldier> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(switch (rank()) {
            case HUNTER -> Items.IRON_AXE;
            case LANCER -> WantedRegistry.ROYAL_LANCE.get();
            case RIFLEMAN -> WantedRegistry.ROYAL_RIFLE.get();
            default -> Items.IRON_SWORD;
        }));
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

    public static AttributeSupplier.Builder lancerAttributes() {
        return attributes()
                .add(Attributes.MAX_HEALTH, 28)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 4);
    }

    public Rank rank() {
        var t = getType();
        if (t == WantedRegistry.FAIRY_HUNTER.get()) return Rank.HUNTER;
        if (t == WantedRegistry.ROYAL_LANCER.get()) return Rank.LANCER;
        if (t == WantedRegistry.ROYAL_RIFLEMAN.get()) return Rank.RIFLEMAN;
        return Rank.SOLDIER;
    }

    /** False for the captains, who run their own fight instead of the Wanted patrol logic. */
    protected boolean onDuty() {
        return true;
    }

    public void escort(net.minecraft.world.entity.Entity boss) {
        escort = boss.getUUID();
    }

    public boolean garrison() {
        return garrison;
    }

    /** Marks this soldier as part of an ambient patrol on Royal land. */
    public void garrison(boolean on) {
        garrison = on;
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
        // E2.1 Phase C: a Royal City guard (restricted to its beat) walks back to it after a chase.
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                Wanted::fairGame));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        setAggressive(getTarget() != null);  // synced: the model raises its weapon
        if (tickCount % 20 != 0 || !onDuty()) return;
        if (escort != null) {
            var boss = ((net.minecraft.server.level.ServerLevel) level()).getEntity(escort);
            if (boss == null || !boss.isAlive()) {
                discard();
                return;
            }
            if (getTarget() == null || !getTarget().isAlive())
                setTarget(level().getNearestPlayer(getX(), getY(), getZ(), 24,
                        e -> e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()
                                && !com.arcaneguilds.world.edolas.parkour.Parkour.running(p)
                                // A captain's reinforcements spare bystanders; the raid's soldiers fight everyone in it.
                                && (Wanted.provoked(p) || !(boss instanceof com.arcaneguilds.world.edolas.boss.EdolasBoss))));
            return;
        }
        // Nobody Wanted (or from a dark guild) to chase: drop the target.
        if (getTarget() instanceof ServerPlayer t && !Wanted.provoked(t) && getLastHurtByMob() != t) setTarget(null);
        if (garrison && hunting == null) {
            // Walks its beat while anyone is near; back to barracks once nobody has been within 96 blocks for a while.
            boolean watched = level().getNearestPlayer(this, 96) != null;
            if (watched) idleSeconds = 0;
            else if (++idleSeconds >= STAND_DOWN_SECONDS) discard();
            return;
        }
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
        if (garrison) tag.putBoolean("garrison", true);
        if (escort != null) tag.putUUID("escort", escort);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hunting = tag.hasUUID("hunting") ? tag.getUUID("hunting") : null;
        garrison = tag.getBoolean("garrison");
        escort = tag.hasUUID("escort") ? tag.getUUID("escort") : null;
    }
}
