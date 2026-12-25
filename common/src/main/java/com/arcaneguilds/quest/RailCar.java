package com.arcaneguilds.quest;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The engine or one of the two carriages of a train. {@link Trains} moves it; it only carries people, looks and sounds. */
public class RailCar extends Entity {
    /** Half of what it is long and wide, its height, and where the seats are: blocks above the bed's top. */
    public static final double HALF = 5.5, SIDE = 2.25, HIGH = 5, SEAT = 2.0;
    /** The people a carriage has room for. The engine has a driver nobody sees. */
    public static final int SEATS = 10;

    private static final EntityDataAccessor<Integer> TRAIN = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.INT),
            CAR = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.FLOAT),
            PITCH = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.FLOAT);

    private double toX, toY, toZ;
    private int steps;
    /** On the client: how far the wheels have rolled, now and a tick ago. */
    public double rolled, rolledBefore;
    private double puffed;

    public RailCar(EntityType<? extends RailCar> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TRAIN, 0).define(CAR, 0).define(HIDDEN, false).define(YAW, 0f).define(PITCH, 0f);
    }

    void number(int train, int car) {
        entityData.set(TRAIN, train);
        entityData.set(CAR, car);
    }

    public int train() {
        return entityData.get(TRAIN);
    }

    /** 0 is the engine. */
    public int car() {
        return entityData.get(CAR);
    }

    public boolean hidden() {
        return entityData.get(HIDDEN);
    }

    void hide(boolean hidden) {
        entityData.set(HIDDEN, hidden);
    }

    /** Puts it on the track, facing along it. */
    void place(double x, double y, double z, float yaw, float pitch) {
        entityData.set(YAW, yaw);
        entityData.set(PITCH, pitch);
        yRotO = getYRot();
        xRotO = getXRot();
        setYRot(yaw);
        setXRot(pitch);
        setPos(x, y, z);
    }

    // ---- moving on the client ----

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        toX = x;
        toY = y;
        toZ = z;
        this.steps = distanceToSqr(x, y, z) > 400 ? 1 : 3;
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            Trains.hold(this);
            return;
        }
        xo = xOld = getX();
        yo = yOld = getY();
        zo = zOld = getZ();
        yRotO = getYRot();
        xRotO = getXRot();
        if (steps > 0) {
            setPos(getX() + (toX - getX()) / steps, getY() + (toY - getY()) / steps, getZ() + (toZ - getZ()) / steps);
            steps--;
        }
        float yaw = entityData.get(YAW), pitch = entityData.get(PITCH);
        setYRot(firstTick ? yaw : getYRot() + Mth.wrapDegrees(yaw - getYRot()) / 3);
        yRotO = getYRot() - Mth.wrapDegrees(getYRot() - yRotO);
        setXRot(firstTick ? pitch : getXRot() + (pitch - getXRot()) / 3);
        firstTick = false;
        double moved = Math.sqrt(distanceToSqr(xo, yo, zo));
        rolledBefore = rolled;
        if (moved < 6) rolled += moved;
        if (!hidden() && car() == 0) steam(moved);
    }

    /** Smoke and the beat of the engine: quicker as it goes faster. */
    private void steam(double moved) {
        var ahead = Vec3.directionFromRotation(0, getYRot());
        double x = getX() + ahead.x * 3.5, y = getY() + 6.4, z = getZ() + ahead.z * 3.5;
        if (moved < .02) {
            if (random.nextInt(12) == 0) level().addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, y, z, 0, .05, 0);
            if (random.nextInt(50) == 0) {
                level().playLocalSound(getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, .25f, .5f, false);
                for (int i = 0; i < 8; i++) level().addParticle(ParticleTypes.CLOUD, x - ahead.x + (random.nextBoolean() ? 2.3 : -2.3) * ahead.z, getY() + 1, z - ahead.z - (random.nextBoolean() ? 2.3 : -2.3) * ahead.x, random.nextGaussian() * .05, .02, random.nextGaussian() * .05);
            }
            return;
        }
        if (rolled - puffed < 3.2) return;
        puffed = rolled;
        level().addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, y, z, ahead.x * moved * .25, .09, ahead.z * moved * .25);
        level().addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, true, x, y, z, ahead.x * moved * .3, .12, ahead.z * moved * .3);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, .16f, .42f + random.nextFloat() * .06f, false);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.MINECART_RIDING, SoundSource.NEUTRAL, .1f, .6f, false);
    }

    // ---- people ----

    @Override
    protected boolean canAddPassenger(Entity e) {
        return car() > 0 && e instanceof LivingEntity && getPassengers().size() < SEATS;
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        int i = Math.max(0, getPassengers().indexOf(rider));
        var at = seat(i);
        move.accept(rider, at.x, at.y - rider.getVehicleAttachmentPoint(this).y, at.z);
    }

    private static final int[] ROWS = {0, 2, -2, 4, -4};

    /** Two rows of seats along the windows, the middle ones first. */
    private Vec3 seat(int i) {
        double side = i % 2 == 0 ? 1.2 : -1.2, along = ROWS[i / 2 % ROWS.length], pitch = Math.toRadians(getXRot());
        var ahead = Vec3.directionFromRotation(0, getYRot());
        return new Vec3(getX() + ahead.x * along + ahead.z * side, getY() + SEAT - Math.sin(pitch) * along, getZ() + ahead.z * along - ahead.x * side);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        var at = level().isClientSide ? null : Trains.platform(this);
        return at != null ? at : position().add(0, 1, 0);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isPassenger()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) Trains.board(this, p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---- a thing to look at and click, nothing more ----

    @Override
    protected AABB makeBoundingBox() {
        double a = Math.toRadians(getYRot()), s = Math.abs(Math.sin(a)), c = Math.abs(Math.cos(a)), x = s * HALF + c * SIDE, z = c * HALF + s * SIDE;
        return new AABB(getX() - x, getY(), getZ() - z, getX() + x, getY() + HIGH, getZ() + z);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 220 * 220;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && !hidden();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
