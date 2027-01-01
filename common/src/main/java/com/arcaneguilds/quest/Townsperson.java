package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/**
 * Somebody who lives in one of Fiore's towns: strolls through the streets, stops to talk with a neighbour, answers a
 * right-click, dances at a festival and runs when a dark guild comes. {@link TownLife} brings them out while players
 * are near and takes them in again, so they are never saved. Nothing hurts or pushes them.
 */
public class Townsperson extends PathfinderMob {
    public enum Mood { CALM, TALK, DANCE, FLEE }

    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(Townsperson.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SAYS = SynchedEntityData.defineId(Townsperson.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(Townsperson.class, EntityDataSerializers.BYTE);

    /** The town they live in, and what they do there: "" for a stroller, else the stall they keep. */
    String town = "", job = "";
    private int quietAt;
    int nextWarning;
    LivingTowns.Quote quote;
    private Townsperson friend;

    public Townsperson(EntityType<? extends Townsperson> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, .25)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOOK, "townsfolk");
        b.define(SAYS, "");
        b.define(MOOD, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new Stroll());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7f, .6f));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    public String look() {
        return entityData.get(LOOK);
    }

    void setLook(String look) {
        entityData.set(LOOK, look);
    }

    /** What stands over their head right now, or "". */
    public String says() {
        return entityData.get(SAYS);
    }

    public void say(String text, int ticks) {
        entityData.set(SAYS, text);
        quietAt = tickCount + ticks;
    }

    public Mood mood() {
        return Mood.values()[Math.clamp(entityData.get(MOOD), 0, Mood.values().length - 1)];
    }

    void setMood(Mood mood) {
        if (mood() == mood) return;
        entityData.set(MOOD, (byte) mood.ordinal());
        getNavigation().stop();
        if (mood != Mood.TALK) friend = null;
    }

    /** Where a stroll goes next, or null to stay. */
    @org.jetbrains.annotations.Nullable BlockPos nextStop(boolean flee) {
        return TownLife.somewhere(this, flee);
    }

    /** What happens when a player talks to them. */
    void answer(ServerPlayer p) {
        TownLife.answer(this, p);
    }

    /** Turns to a neighbour and stands still until {@link #setMood} says otherwise. */
    void talkTo(Townsperson other) {
        setMood(Mood.TALK);
        friend = other;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (!says().isEmpty() && tickCount >= quietAt) entityData.set(SAYS, "");
        if (friend != null && friend.isAlive()) getLookControl().setLookAt(friend, 30, 30);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            getLookControl().setLookAt(p, 60, 60);
            if (!Festival.serve(this, p)) answer(p);
            playSound(SoundEvents.VILLAGER_YES, .4f, isBaby() || getScale() < .8f ? 1.6f : 1.05f);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // A blow by hand is meant; stray spells aren't, and nobody is to blame while a town is under attack.
        if (source.getDirectEntity() instanceof net.minecraft.server.level.ServerPlayer p && !town.equals(TownAttack.town())) com.arcaneguilds.law.Law.townsfolk(p);
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Along the streets {@link TownLife} knows, with a rest at each end; away from the square when raiders come. */
    private final class Stroll extends Goal {
        private int rest;

        Stroll() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            var m = mood();
            return job.isEmpty() && (m == Mood.FLEE || m == Mood.CALM && --rest <= 0);
        }

        @Override
        public void start() {
            boolean flee = mood() == Mood.FLEE;
            BlockPos to = nextStop(flee);
            if (to != null) getNavigation().moveTo(to.getX() + .5, to.getY(), to.getZ() + .5, flee ? 1.7 : .85 + random.nextFloat() * .25);
            rest = 10 + random.nextInt(70);
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
