package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.MoveDef;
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
import net.minecraft.world.phys.Vec3;

/**
 * Step 4.8b & Phase 4 Part 2: a Celestial spirit walking and fighting beside its mage (from Prestige I).
 * It is never saved: {@link SpiritCompanions} calls it out again whenever its mage has its key active.
 * Each spirit uses canon AI, talk lines, and signature abilities defined in {@link SpiritCompanions}.
 */
public class SpiritCompanion extends PathfinderMob {
    public static final byte STATE_NORMAL = 0;
    public static final byte STATE_SHELTER = 1;
    public static final byte STATE_DOZING = 2;
    public static final byte STATE_COPIED = 3;

    private static final EntityDataAccessor<String> KEY = SynchedEntityData.defineId(SpiritCompanion.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SpiritCompanion.class,
            EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> AI_STATE = SynchedEntityData.defineId(SpiritCompanion.class,
            EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> COPIED_TINT = SynchedEntityData.defineId(SpiritCompanion.class,
            EntityDataSerializers.INT);

    /** Spirits the client can see, so the effects pass knows it has something to draw. */
    public static final java.util.Set<SpiritCompanion> CLIENT =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    // Server-side transient AI state
    java.util.UUID ownerId;
    long nextMove;
    int moveTurn;

    // Horologium shelter
    long shelterUntil;
    int shelterHits;
    long shelterReadyAt;
    Vec3 shelterAnchor;

    // Aries wool cushion
    long woolUntil;

    // Crux search
    long dozeUntil;
    long revealUntil;
    MoveDef searchMove;

    // Virgo burrow ambush
    long burrowUntil;
    int burrowTargetId = -1;
    MoveDef burrowMove;

    // Gemini copy
    String copiedMoveId = "";

    // Libra gravity polarity alternation
    boolean libraLiftNext;

    // Multi-hit combos (Cancer rapid scissor cuts, Capricorn martial kick chains, Pisces twin bite)
    int comboRemaining;
    long comboNextTick;
    int comboTargetId = -1;
    MoveDef comboMove;
    float comboDmg;
    double comboPush;

    // Lyra Song over-time Mana lift
    int songManaTicks;
    MoveDef songMove;

    // Ophiuchus squeeze coil
    int coilTargetId = -1;
    int coilTicks;
    MoveDef coilMove;
    float coilDmg;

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
        b.define(AI_STATE, STATE_NORMAL);
        b.define(COPIED_TINT, -1);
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

    public byte aiState() {
        return entityData.get(AI_STATE);
    }

    void setAiState(byte state) {
        entityData.set(AI_STATE, state);
    }

    public int copiedTint() {
        return entityData.get(COPIED_TINT);
    }

    void setCopiedTint(int rgb) {
        entityData.set(COPIED_TINT, rgb);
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
