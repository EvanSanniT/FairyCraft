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
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The engine or one of the two carriages of a train. {@link Trains} moves it; it only carries people, who may walk about in it ({@link Aisle}), looks and sounds. */
public class RailCar extends Entity {
    /** Half of what it is long and wide, its height, and where the seats are: blocks above the bed's top. */
    public static final double HALF = 5.5, SIDE = 2.25, HIGH = 5, SEAT = 2.0, FLOOR = 1.5;
    /** The people a carriage has room for. The engine has a driver nobody sees. */
    public static final int SEATS = 10;

    private static final EntityDataAccessor<Integer> TRAIN = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.INT),
            CAR = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.FLOAT),
            PITCH = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.FLOAT);
    /** Where everybody in it is: four numbers for each, their id, seat, and hundredths along and aside. */
    private static final EntityDataAccessor<CompoundTag> PEOPLE = SynchedEntityData.defineId(RailCar.class, EntityDataSerializers.COMPOUND_TAG);

    /** Whoever is walking over into the next carriage right now: they don't get off in between. */
    static Entity changing;

    private final Map<Integer, Aisle> places = new HashMap<>();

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
        b.define(TRAIN, 0).define(CAR, 0).define(HIDDEN, false).define(YAW, 0f).define(PITCH, 0f).define(PEOPLE, new CompoundTag());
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
            walk();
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
        follow(Mth.wrapDegrees(getYRot() - yRotO));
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
        var in = place(rider);
        var ahead = Vec3.directionFromRotation(0, getYRot());
        double up = in.seat >= 0 ? SEAT - rider.getVehicleAttachmentPoint(this).y : FLOOR;
        move.accept(rider, getX() + ahead.x * in.along + ahead.z * in.side, getY() + up - Math.sin(Math.toRadians(getXRot())) * in.along, getZ() + ahead.z * in.along - ahead.x * in.side);
        if (level().isClientSide && rider instanceof LivingEntity e) pose(e, in);
    }

    /** Where somebody in it is. Whoever has just got on takes the first free seat, the middle ones first. */
    private Aisle place(Entity rider) {
        return places.computeIfAbsent(rider.getId(), id -> {
            var in = new Aisle();
            if (level().isClientSide && told(id, in)) return in;
            int seat = 0, taken = taken(id);
            while (seat < SEATS - 1 && (taken >> seat & 1) != 0) seat++;
            in.sit(seat);
            return in;
        });
    }

    /** The seats people other than {@code id} are on, a bit for each. */
    private int taken(int id) {
        int bits = 0;
        for (var e : places.entrySet()) if (e.getKey() != id && e.getValue().seat >= 0) bits |= 1 << e.getValue().seat;
        return bits;
    }

    /** Whether somebody in it stands or walks, instead of sitting. */
    public boolean standing(Entity rider) {
        return place(rider).seat < 0;
    }

    /** NeoForge asks this before it draws a rider; who really sits is up to {@link #standing}. */
    public boolean shouldRiderSit() {
        return false;
    }

    /** What a rider's keys ask for, along the carriage and to its left. */
    private int step(LivingEntity e, Aisle in, boolean before, boolean behind) {
        double a = Math.toRadians(e.getYRot()), sin = Math.sin(a), cos = Math.cos(a);
        double x = e.xxa * cos - e.zza * sin, z = e.zza * cos + e.xxa * sin;
        var ahead = Vec3.directionFromRotation(0, getYRot());
        return in.step(x * ahead.x + z * ahead.z, x * ahead.z - z * ahead.x, taken(e.getId()), before, behind);
    }

    /** On the server: everybody aboard walks as their keys say, and the clients hear where they are. */
    private void walk() {
        places.keySet().removeIf(id -> getPassengers().stream().noneMatch(e -> e.getId() == id));
        for (var e : List.copyOf(getPassengers())) {
            if (!(e instanceof ServerPlayer p)) continue;
            var in = place(p);
            int to = step(p, in, car() > 1, car() == 1);
            if (to != 0 && !Trains.change(this, p, car() - to, in)) in.along = to * Aisle.END;
        }
        var all = new int[getPassengers().size() * 4];
        int i = 0;
        for (var e : getPassengers()) {
            var in = place(e);
            all[i++] = e.getId();
            all[i++] = in.seat;
            all[i++] = (int) Math.round(in.along * 100);
            all[i++] = (int) Math.round(in.side * 100);
        }
        if (Arrays.equals(all, entityData.get(PEOPLE).getIntArray("at"))) return;
        var tag = new CompoundTag();
        tag.putIntArray("at", all);
        entityData.set(PEOPLE, tag);
    }

    /** Puts somebody who walked over from the next carriage where they came in. */
    void enter(ServerPlayer p, double along, double side) {
        var in = new Aisle();
        in.along = along;
        in.side = side;
        places.put(p.getId(), in);
    }

    /** Reads what the server said about {@code id}. */
    private boolean told(int id, Aisle to) {
        int[] all = entityData.get(PEOPLE).getIntArray("at");
        for (int i = 0; i + 3 < all.length; i += 4) if (all[i] == id) {
            to.seat = all[i + 1];
            to.along = all[i + 2] / 100.;
            to.side = all[i + 3] / 100.;
            return true;
        }
        return false;
    }

    /** On the client: the others go where the server says; one's own steps come first and give way to the server's word. */
    private void follow(float turn) {
        places.keySet().removeIf(id -> getPassengers().stream().noneMatch(e -> e.getId() == id));
        for (var e : getPassengers()) {
            var in = place(e);
            var there = new Aisle();
            if (!told(e.getId(), there)) continue;
            boolean me = e instanceof Player p && p.isLocalPlayer(), step = false;
            if (me) {
                e.setYRot(e.getYRot() + turn);
                e.setYHeadRot(e.getYHeadRot() + turn);
                step((Player) e, in, car() > 1, car() == 1);
                step = in.walking;
            }
            double off = Math.hypot(there.along - in.along, there.side - in.side);
            if (!me || !step && ++in.apart > 5 || off > 1.5) {
                in.apart = 0;
                double part = me || off > 1.5 ? 1 : .45;
                if (!me) in.walking = there.seat < 0 && off > .03;
                in.seat = there.seat;
                in.along += (there.along - in.along) * part;
                in.side += (there.side - in.side) * part;
            } else if (step) in.apart = 0;
        }
    }

    /** Seated people look out ahead, standing ones turn with their head and move their legs. */
    private void pose(LivingEntity e, Aisle in) {
        e.yBodyRot = in.seat >= 0 ? getYRot() : e.yBodyRot + Mth.wrapDegrees(e.getYHeadRot() - e.yBodyRot) * .4f;
        if (in.walking) e.walkAnimation.update(.75f, .4f);
        else e.walkAnimation.setSpeed(0);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        if (rider == changing) return rider.position();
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

    /** Nobody's fist, piston or explosion does anything to a train (Evan, Dec 26 2026: "no griefing the train"). */
    @Override
    public boolean skipAttackInteraction(Entity by) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean ignoreExplosion(Explosion blast) {
        return true;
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
