package com.arcaneguilds.world.spirit;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Step S1.4: the host of a Zodiac Isle. It stands in its pavilion, turns to watch visitors, and on a right-click greets
 * them and sets its trial. It can't be hurt or pushed, and it is never saved: {@link ZodiacIsles} puts one back
 * whenever a player is near its isle. The client draws it as a robed figure of starlight in its sign's colour
 * (TeacherFx), with its title over its head.
 */
public class ZodiacHost extends PathfinderMob {
    private static final EntityDataAccessor<Integer> SIGN = SynchedEntityData.defineId(ZodiacHost.class,
            EntityDataSerializers.INT);

    /** Hosts the client can see, so the effects pass knows it has something to draw. */
    public static final java.util.Set<ZodiacHost> CLIENT =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) CLIENT.add(this);
    }

    /** True while the client has a host in view (removed ones are dropped as we go). */
    public static boolean anyOnClient() {
        CLIENT.removeIf(h -> h.isRemoved());
        return !CLIENT.isEmpty();
    }

    public ZodiacHost(EntityType<? extends ZodiacHost> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SIGN, 0);
    }

    /** The name hangs just over each host's own head: high over a Keeper's halo, low over the small animals. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float top = sign() >= 12 ? 2.3f : sign() == 11 ? 2.8f : 3.3f;
        return super.getDefaultDimensions(pose).withAttachments(
                EntityAttachments.builder().attach(EntityAttachment.NAME_TAG, 0, top, 0));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIGN.equals(key)) refreshDimensions();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10f, 1f));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    /** Roles 0-11 keep the Zodiac Isles; 12 is the Silver Garden's Head Gardener, 13 the Banquet Steward. */
    public static final int ROLES = 14, GARDENER = 12, STEWARD = 13;

    public static String title(int role) {
        return role < 12 ? ZodiacRules.TITLES.get(role) : role == GARDENER ? GardenRules.GARDENER : GardenRules.STEWARD;
    }

    public static int colour(int role) {
        return role < 12 ? ZodiacRules.COLOURS[role] : role == GARDENER ? 0xC9D3E0 : 0x6F8FE8;
    }

    /** The role: a sign (0-11), {@link #GARDENER} or {@link #STEWARD}. */
    public int sign() {
        return Math.floorMod(entityData.get(SIGN), ROLES);
    }

    public void setSign(int role) {
        entityData.set(SIGN, role);
        setCustomName(Component.literal(title(role)).withStyle(s -> s.withColor(colour(role))));
        setCustomNameVisible(true);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            if (sign() < 12) ZodiacIsles.talk(sp, this);
            else SilverGarden.talk(sp, sign());
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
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
}
