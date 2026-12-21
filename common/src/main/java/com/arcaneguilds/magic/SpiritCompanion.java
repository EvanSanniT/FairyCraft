package com.arcaneguilds.magic;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Step 4.8b: a Celestial spirit walking and fighting beside its mage (from Prestige I). It is never saved:
 * {@link SpiritCompanions} calls it out again whenever its mage has it out and is online. The client draws it with
 * the key's own spirit emblem over its gate seal (CelestialKeyShapes.companion); its attacks are the key's own two
 * moves, drawn with their usual looks.
 */
public class SpiritCompanion extends PathfinderMob {
    private static final EntityDataAccessor<String> KEY = SynchedEntityData.defineId(SpiritCompanion.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SpiritCompanion.class,
            EntityDataSerializers.INT);

    /** Spirits the client can see, so the effects pass knows it has something to draw. */
    public static final java.util.Set<SpiritCompanion> CLIENT =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Server side: the mage's UUID, the next tick it may use a move, and which of its moves goes next. */
    java.util.UUID ownerId;
    long nextMove;
    int moveTurn;

    public SpiritCompanion(EntityType<? extends SpiritCompanion> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, SpiritCompanions.BASE_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, .32).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, .5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KEY, "");
        b.define(OWNER, -1);
    }

    /** The key's arsenal id, e.g. {@code arcaneguilds:key_leo}. */
    public String key() {
        return entityData.get(KEY);
    }

    public void setKey(String key) {
        entityData.set(KEY, key == null ? "" : key);
    }

    /** The mage's entity id (synced, for the client's look). */
    public int ownerEntity() {
        return entityData.get(OWNER);
    }

    void setOwner(net.minecraft.server.level.ServerPlayer owner) {
        ownerId = owner.getUUID();
        entityData.set(OWNER, owner.getId());
    }

    /** The key's spirit name used by the looks: {@code key_canis_minor} is Plue. */
    public static String spirit(String key) {
        String slug = key.substring(key.indexOf(':') + 1);
        if (slug.startsWith("key_")) slug = slug.substring(4);
        return slug.equals("canis_minor") ? "plue" : slug;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) CLIENT.add(this);
        else SpiritCompanions.serverTick(this);
    }

    /** True while the client has a spirit in view (removed ones are dropped as we go). */
    public static boolean anyOnClient() {
        CLIENT.removeIf(s -> s.isRemoved());
        return !CLIENT.isEmpty();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        updateSwingTime();  // the strike swing the client draws (SpiritFx)
    }

    @Override
    protected void registerGoals() {}  // SpiritCompanions walks and fights for it

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (SpiritCompanions.friendly(this, source.getEntity())) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) SpiritCompanions.knockedOut(this);
        super.die(source);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
