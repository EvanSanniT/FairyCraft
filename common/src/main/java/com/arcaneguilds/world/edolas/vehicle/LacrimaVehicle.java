package com.arcaneguilds.world.edolas.vehicle;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.lacrima.MagicReserves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * E2.4: a lacrima-powered vehicle (PLAN.md). No lacrima, no vehicle: it needs an engine of the frame's tier or
 * better, and fuel (from Shards) that burns by distance travelled. Burning fuel drains Edolas's Magic Reserves.
 *
 * <p>Like boats, the driver's own client moves the vehicle and the server follows; fuel is counted on the server
 * from how far the vehicle actually went, and synced back so the client knows when the tank is dry.
 */
public class LacrimaVehicle extends Entity {
    private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(LacrimaVehicle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> ENGINE = SynchedEntityData.defineId(LacrimaVehicle.class, EntityDataSerializers.ITEM_STACK);

    private static final EntityDataAccessor<Integer> EQUIPMENT = SynchedEntityData.defineId(LacrimaVehicle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> MANA_POWER = SynchedEntityData.defineId(LacrimaVehicle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BOOSTING = SynchedEntityData.defineId(LacrimaVehicle.class, EntityDataSerializers.BOOLEAN);
    private static final int BOOST_TICKS = 35, BOOST_COOLDOWN = 100, CANNON_COOLDOWN = 30;
    private static final float BOOST_MANA = 4, CANNON_MANA = 10;
    private static final double MANA_SPEED_CAP = 0.9;

    public final VehicleFrame frame;

    // Driving state (on whichever side simulates).
    private double speed;
    private float deltaYaw;
    // Client smoothing for vehicles someone else drives.
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot;
    // Server fuel accounting.
    private double fuel, shardsBurned;
    private Vec3 lastPos;
    private float damage;
    private long boostUntil, boostReady, cannonReady;
    private Entity lastDriver;
    // Client wheel/propeller angle, for the renderer.
    public float spin, spinO;
    // Client body language: turning (-1..1, right is positive) and nose (-1..1, up is positive), eased.
    public float lean, leanO, nose, noseO;
    private double lastMoved;
    // Server: whether the engine was running last tick, and whether the low-fuel chime has played for this tank.
    private @Nullable Boolean wasRunning;
    private boolean warned;

    /** E3.5: who flies this vehicle when no player holds the helm (server only, not saved). */
    public interface Autopilot {
        void drive(LacrimaVehicle vehicle);
    }

    /** Marks a vehicle that belongs to an event (the Royal transport): it never breaks down into a frame item. */
    public static final String EVENT_TAG = "arcaneguilds_event_vehicle";

    public @Nullable Autopilot autopilot;

    public LacrimaVehicle(EntityType<? extends LacrimaVehicle> type, Level level, VehicleFrame frame) {
        super(type, level);
        this.frame = frame;
        this.blocksBuilding = true;
        if (frame.medium == VehicleFrame.Medium.AIR) setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FUEL, 0f);
        builder.define(ENGINE, ItemStack.EMPTY);
        builder.define(EQUIPMENT, 0);
        builder.define(MANA_POWER, 0f);
        builder.define(BOOSTING, false);
    }

    // ---- state ----

    public double fuel() {
        return level().isClientSide ? entityData.get(FUEL) : fuel;
    }

    public void setFuel(double value) {
        fuel = Mth.clamp(value, 0, frame.tank);
        entityData.set(FUEL, (float) fuel);
    }

    public ItemStack engine() {
        return entityData.get(ENGINE);
    }

    public void setEngine(ItemStack stack) {
        entityData.set(ENGINE, stack.copy());
    }

    public @Nullable EngineTier engineTier() {
        return LacrimaEngineItem.tierOf(engine());
    }

    public boolean overclocked() {
        return LacrimaEngineItem.overclocked(engine());
    }

    public void setEquipment(int equipment) {
        entityData.set(EQUIPMENT, frame.engineering() ? equipment & 15 : 0);
    }

    public boolean fitted(VehiclePart part) {
        return (entityData.get(EQUIPMENT) & part.bit) != 0;
    }

    public boolean manaDrive() {
        return fitted(VehiclePart.SE_PLUG) && level().dimension() != Edolas.LEVEL;
    }

    private float manaPower() {
        if (level().isClientSide) return entityData.get(MANA_POWER);
        if (!(getControllingPassenger() instanceof ServerPlayer driver) || driver.isSpectator()) return 0;
        var magic = Casting.state(driver);
        return magic.school == null || magic.mana() <= 0 ? 0 : 1 + FuelMath.manaStrength(magic.level(), magic.prestige()) * .45f;
    }

    /** True when it has a compatible engine and an available power source. */
    public boolean powered() {
        EngineTier tier = engineTier();
        return tier != null && frame.accepts(tier) && (manaDrive() ? manaPower() > 0 : fuel() > 0);
    }

    public double topSpeed() {
        EngineTier tier = engineTier();
        if (tier == null) return 0;
        double boost = boosting() ? 1.3 : 1;
        double engineSpeed = FuelMath.topSpeed(tier, overclocked()) * boost;
        return manaDrive() ? Math.min(MANA_SPEED_CAP, engineSpeed * manaPower()) : engineSpeed;
    }

    public boolean boosting() {
        return entityData.get(BOOSTING);
    }

    /** Reuses the normal engine interaction and protects against applying duplicate upgrade items. */
    public boolean fitUpgrade(Player player, ItemStack held, VehiclePart part) {
        if (level().isClientSide || !fitted(VehiclePart.SE_PLUG) || part.bit <= VehiclePart.SE_PLUG.bit
                || fitted(part) || !held.is(part.item())) return false;
        setEquipment(entityData.get(EQUIPMENT) | part.bit);
        held.consume(1, player);
        player.displayClientMessage(Component.translatable("engineering.arcaneguilds.fitted", part.item().getDescription()), true);
        return true;
    }

    public boolean boost(ServerPlayer driver) {
        long now = level().getGameTime();
        if (getControllingPassenger() != driver || !fitted(VehiclePart.BOOST) || !powered() || now < boostReady
                || !spendAccessoryEnergy(driver, BOOST_MANA, .5)) return false;
        boostUntil = now + BOOST_TICKS;
        boostReady = now + BOOST_COOLDOWN;
        entityData.set(BOOSTING, true);
        level().playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, .8f, .7f);
        return true;
    }

    /** The mounted cannon traces an enemy hit up to the first block, with no explosion or block effects. */
    public boolean fireCannon(ServerPlayer driver) {
        long now = level().getGameTime();
        if (getControllingPassenger() != driver || !fitted(VehiclePart.CANNON) || !powered() || now < cannonReady
                || !spendAccessoryEnergy(driver, CANNON_MANA, 1)) return false;
        cannonReady = now + CANNON_COOLDOWN;
        Vec3 start = driver.getEyePosition();
        Vec3 end = start.add(driver.getLookAngle().scale(24));
        Vec3 stop = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, driver))
                .getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level(), this, start, stop, new AABB(start, stop).inflate(1),
                e -> e instanceof Mob mob && mob instanceof Enemy && mob.isAlive()
                        && !driver.isAlliedTo(mob) && !isPassengerOfSameVehicle(mob));
        if (hit != null) {
            stop = hit.getLocation();
            hit.getEntity().hurt(damageSources().indirectMagic(this, driver), 8 + 2 * engineTier().level);
        }
        level().playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, .9f, .7f);
        Vec3 muzzle = local(frame == VehicleFrame.FOUR_WHEEL ? -10 : -5, 8, -14);
        com.arcaneguilds.world.edolas.arms.Arms.fxAt(driver.serverLevel(), driver, "mounted_cannon",
                muzzle, stop.subtract(muzzle), hit == null ? 0 : 1);
        return true;
    }

    private boolean spendAccessoryEnergy(ServerPlayer driver, float mana, double shards) {
        if (manaDrive()) {
            if (!Casting.state(driver).spend(mana, level().getGameTime())) return false;
            ModNetwork.sync(driver);
        } else {
            if (fuel() < shards) return false;
            burn(shards);
        }
        return true;
    }

    public double speed() {
        return speed;
    }

    public double shardsBurned() {
        return shardsBurned;
    }

    // ---- ticking ----

    @Override
    public void tick() {
        if (damage > 0) damage = Math.max(0, damage - 1);
        super.tick();
        tickLerp();
        if (isControlledByLocalInstance()) {
            if (getControllingPassenger() instanceof Player driver && level().isClientSide)
                simulate(driver.zza, driver.xxa, driver.getXRot());
            else if (getControllingPassenger() == null) {
                if (autopilot != null && !level().isClientSide) autopilot.drive(this);
                else simulate(0, 0, 0);
            }
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        spinO = spin;
        double moved = Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo));
        spin += (float) (moved * (speed < 0 ? -1 : 1) * 2.4);
        if (level().isClientSide) {
            sway(moved);
            clientEffects(moved);
        }
        checkInsideBlocks();
        if (!level().isClientSide) {
            if (com.arcaneguilds.world.edolas.lacrima.Charges.over() && fuel > 0) setFuel(0);  // E4.4: the finale drained it
            serverTick();
            engineSounds();
            sail(moved);
        }
    }

    /** Engine on: it has power and somebody aboard. */
    public boolean running() {
        return powered() && isVehicle();
    }

    /** How hard it turns and whether its nose rises, for the renderer. The same for your own vehicle and others'. */
    private void sway(double moved) {
        double top = Math.max(0.2, topSpeed());
        float turn = Mth.wrapDegrees(getYRot() - yRotO) / frame.turnRate;
        float pace = (float) Math.min(1, moved / top * 1.5);
        float up = switch (frame.medium) {
            case AIR, DEEP, GLIDE -> onGround() ? 0 : (float) (Mth.atan2(getY() - yo, Math.max(0.1, moved)) / (Math.PI / 4));
            case WATER -> pace * 0.6f + (float) ((moved - lastMoved) * 12);
            case LAND -> (float) ((moved - lastMoved) * 25);
        };
        lastMoved = moved;
        leanO = lean;
        noseO = nose;
        lean += (Mth.clamp(turn, -1, 1) * pace - lean) * 0.2f;
        nose += (Mth.clamp(up, -1, 1) - nose) * 0.2f;
    }

    /** The engine catches, is switched off, runs dry, or warns that it soon will. The running sound is the client's. */
    private void engineSounds() {
        boolean running = running();
        if (wasRunning != null && running != wasRunning) {
            boolean dry = !running && isVehicle() && !manaDrive() && engineTier() != null && fuel <= 0;
            engineSound(running ? "start" : dry ? "dry" : "stop");
        }
        wasRunning = running;
        boolean low = fuel < frame.tank * FuelMath.LOW;
        if (!low) warned = false;
        else if (running && !warned && !manaDrive()) {
            warned = true;
            level().playSound(null, getX(), getY(), getZ(), sound("low_fuel"), SoundSource.NEUTRAL, 0.5f, 1);
        }
    }

    private void engineSound(String what) {
        level().playSound(null, getX(), getY(), getZ(), sound(frame.id + "." + what), SoundSource.NEUTRAL, 0.8f, 1);
    }

    /** A vehicle sound: {@code <frame>.start}, {@code .idle}, {@code .drive}, {@code .stop} or {@code .dry}, or {@code low_fuel}. */
    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(ArcaneGuilds.id("vehicle." + name));
    }

    /** The Harbour Run: this many blocks by skiff or river boat without stopping earn the Hargeon Sailor Coat. */
    public static final int HARBOUR_RUN = 1000;
    private double sailed;
    private int idle;

    private void sail(double moved) {
        if (frame != VehicleFrame.RIVER_SKIFF && frame != VehicleFrame.RIVER_BOAT) return;
        boolean going = moved > 0.1 && moved < 3 && getFluidHeight(FluidTags.WATER) > 0 && getControllingPassenger() instanceof net.minecraft.server.level.ServerPlayer;
        idle = going ? 0 : idle + 1;
        if (idle > 20) sailed = 0;                           // a second to turn round or bump into something
        if (!going) return;
        sailed += moved;
        if (sailed < HARBOUR_RUN) return;
        sailed = 0;
        com.arcaneguilds.magic.cosmetic.Wardrobe.onHarbourRun((net.minecraft.server.level.ServerPlayer) getControllingPassenger());
    }

    /**
     * One tick of driving. {@code forward} and {@code strafe} are the driver's movement keys (-1..1, strafe positive
     * is left), {@code pitch} where they look (degrees, negative is up; used by flying frames to climb or dive).
     * Public so GameTests can drive without a client.
     */
    public void simulate(float forward, float strafe, float pitch) {
        boolean powered = powered();
        double top = powered ? topSpeed() : 0;
        var medium = frame.medium;
        double wet = getFluidHeight(FluidTags.WATER);

        // Speed: accelerate toward the throttle's target, coast down otherwise.
        double target = !powered ? 0 : forward > 0 ? top : forward < 0 ? -top * FuelMath.REVERSE : 0;
        if (medium == VehicleFrame.Medium.WATER && wet <= 0) target = Mth.clamp(target, -0.04, 0.06);
        if (medium == VehicleFrame.Medium.LAND && wet > 0.4) target *= 0.3;
        if (medium == VehicleFrame.Medium.DEEP) target = wet <= 0 ? Mth.clamp(target, -0.04, 0.06) : target * 0.8;
        boolean slick = medium == VehicleFrame.Medium.GLIDE && onSlick();
        if (medium == VehicleFrame.Medium.GLIDE)
            target = wet > 0.4 ? target * 0.3 : slick ? Math.min(GLIDE_CAP, target * GLIDE_FAST) : onGround() ? target * GLIDE_SLOW : Math.max(target * GLIDE_SLOW, speed);
        double accel = medium == VehicleFrame.Medium.AIR ? 0.015 : 0.02;
        if (powered && forward != 0) speed += Mth.clamp(target - speed, -accel * 2, accel);
        else speed *= medium == VehicleFrame.Medium.LAND ? (onGround() ? 0.9 : 0.99) : slick || medium == VehicleFrame.Medium.GLIDE && !onGround() ? 0.985 : 0.95;
        if (Math.abs(speed) < 0.01) speed = 0;

        // Steering: land vehicles need to be rolling to turn; boats and skiffs can turn in place a little.
        float grip = medium == VehicleFrame.Medium.LAND || medium == VehicleFrame.Medium.GLIDE ? (float) Math.min(1, Math.abs(speed) / 0.12) : 0.35f + (float) Math.min(0.65, Math.abs(speed) / 0.2);
        deltaYaw = -strafe * frame.turnRate * grip * (speed < 0 ? -1 : 1);
        setYRot(getYRot() + deltaYaw);

        // Vertical motion by medium.
        double vy = getDeltaMovement().y;
        switch (medium) {
            case LAND -> vy = onGround() ? 0 : (vy - 0.08) * 0.98;
            case WATER -> vy = wet > 0 ? vy * 0.6 + (wet - 0.3) * 0.12 : (vy - 0.08) * 0.98;
            case AIR -> vy = powered
                    ? -Math.sin(Math.toRadians(Mth.clamp(pitch, -45, 45))) * Math.abs(speed) * 0.9
                    : (onGround() ? 0 : -0.06);  // dry tank: a slow glide down
            case DEEP -> {
                // Level with the water it floats with its dome out; below, it holds its depth. Empty or dry, it comes up.
                boolean under = wet > getBbHeight() * 0.75;
                double steer = powered && isVehicle() ? -Math.sin(Math.toRadians(Mth.clamp(pitch, -60, 60))) * Math.abs(speed) : under ? 0.08 : 0;
                if (wet <= 0) vy = (vy - 0.08) * 0.98;
                else if (steer < -0.04 || under) vy = vy * 0.5 + (Math.abs(steer) < 0.04 ? 0 : steer) * 0.5;
                else vy = vy * 0.6 + (wet - getBbHeight() * 0.6) * 0.12;
            }
            case GLIDE -> vy = onGround() ? 0 : Math.max(-0.35, (vy - 0.04) * 0.98);
        }
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        var motion = new Vec3(-Mth.sin(yaw) * speed, vy, Mth.cos(yaw) * speed);
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        if (horizontalCollision) speed *= 0.5;
    }

    /** What the Dune Glider makes of its engine: on sand, snow and ice, and on any other ground; and its best speed. */
    static final double GLIDE_FAST = 1.7, GLIDE_SLOW = 0.7, GLIDE_CAP = 1.1;

    /** On sand, snow or ice, with or without a thin layer of snow on top. */
    private boolean onSlick() {
        if (!onGround()) return false;
        var in = level().getBlockState(BlockPos.containing(getX(), getY() + 0.05, getZ()));
        var under = level().getBlockState(BlockPos.containing(getX(), getY() - 0.2, getZ()));
        return slick(in) || slick(under);
    }

    private static boolean slick(BlockState state) {
        return state.is(BlockTags.SAND) || state.is(BlockTags.SNOW) || state.is(BlockTags.ICE)
                || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE);
    }

    /** Below the surface the submarine's riders breathe and see as if a conduit were near. */
    private void airForRiders() {
        if (frame.medium != VehicleFrame.Medium.DEEP || tickCount % 20 != 0 || getFluidHeight(FluidTags.WATER) <= 0) return;
        for (Entity e : getPassengers())
            if (e instanceof LivingEntity rider) rider.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, true, false, true));
    }

    /** Whoever leaves the Party Airship in mid-air floats down. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (frame == VehicleFrame.PARTY_AIRSHIP && !level().isClientSide && !onGround() && passenger instanceof Player rider && rider.isAlive())
            rider.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, true, false, true));
    }

    private void serverTick() {
        Vec3 pos = position();
        airForRiders();
        var driver = getControllingPassenger();
        long now = level().getGameTime();
        if (driver != lastDriver) boostUntil = 0;
        boolean boost = driver != null && now < boostUntil && powered();
        entityData.set(BOOSTING, boost);
        if (lastPos != null && driver != null && driver == lastDriver) {
            double d = frame.medium == VehicleFrame.Medium.AIR || frame.medium == VehicleFrame.Medium.DEEP ? pos.distanceTo(lastPos)
                    : Math.sqrt(Mth.square(pos.x - lastPos.x) + Mth.square(pos.z - lastPos.z));
            EngineTier tier = engineTier();
            if (tier != null) {
                if (manaDrive() && driver instanceof ServerPlayer mage) {
                    var magic = Casting.state(mage);
                    float cost = FuelMath.manaCost(tier, d, FuelMath.manaStrength(magic.level(), magic.prestige()), boost);
                    if (cost > 0 && magic.mana() > 0) {
                        boolean remains = magic.drain(cost, now);
                        if (!remains) ModNetwork.sync(mage);
                        else if (tickCount % 5 == 0) ModNetwork.syncMana(mage);
                    }
                } else if (fuel > 0) burn(FuelMath.tickCost(tier, d) * (boost ? 1.6 : 1));
            }
            if (frame == VehicleFrame.FOUR_WHEEL && powered() && d >= SCORCH_SHARE * topSpeed() && tickCount % 5 == 0)
                scorch();
        }
        lastPos = pos;
        lastDriver = driver;
        if (manaDrive()) entityData.set(MANA_POWER, manaPower());
        if (tickCount % 10 == 0 && driver instanceof ServerPlayer player)
            player.displayClientMessage(driverDisplay(player), true);
        // E3.2: Wanted.check counts an overclocked engine driven in the Royal City or Royal Plains.
    }

    private Component driverDisplay(ServerPlayer driver) {
        if (!fitted(VehiclePart.SE_PLUG)) return Component.literal(dashboard());
        var status = manaDrive()
                ? Component.translatable("engineering.arcaneguilds.mana", Math.round(Casting.state(driver).mana()))
                : Component.literal(dashboard());
        if (fitted(VehiclePart.CANNON)) status.append("  ·  ").append(Component.translatable(
                "engineering.arcaneguilds.cannon_key", Component.keybind("key.arcaneguilds.cast")));
        if (fitted(VehiclePart.BOOST)) status.append("  ·  ").append(Component.translatable(
                "engineering.arcaneguilds.boost_key", Component.keybind("key.arcaneguilds.dodge_key")));
        return status;
    }

    /** Share of top speed above which the Magic Four-Wheel's exhaust flames burn mobs behind it. */
    public static final double SCORCH_SHARE = 0.6;

    /**
     * Flat out, the Magic Four-Wheel's exhausts throw flame: hostile mobs just behind it catch fire. Magic hits mobs,
     * never terrain: nothing is set alight but them, and players, pets and passive animals are left alone.
     */
    private void scorch() {
        Vec3 at = local(0, 14, 42);
        var box = new AABB(at, at).inflate(1.3, 0.9, 1.3);
        for (var mob : level().getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.isAlive() && m.getVehicle() != this)) {
            mob.igniteForSeconds(3);
            mob.hurt(damageSources().onFire(), 2.0F);
        }
    }

    /**
     * A point on the model (model units: 1/16 block, y down from the ground at 24, the front toward -z) in the world,
     * following the vehicle's yaw. Used for effects and the exhaust.
     */
    public Vec3 local(double mx, double my, double mz) {
        return position().add(new Vec3(-mx / 16, (24 - my) / 16, -mz / 16).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    /** Client-only: exhaust smoke, the Magic Four-Wheel's flames, lacrima glints, wake and prop wash. */
    private void clientEffects(double moved) {
        if (!powered() || !isVehicle()) return;
        var r = random;
        var lvl = level();
        switch (frame) {
            case FOUR_WHEEL -> {
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 pipe = local(side * 7.5, 13.5, 36);
                    if (r.nextInt(3) == 0) lvl.addParticle(ParticleTypes.SMOKE, pipe.x, pipe.y, pipe.z, 0, 0.02, 0);
                    if (moved > 0.3) lvl.addParticle(ParticleTypes.FLAME, pipe.x, pipe.y, pipe.z, 0, 0.01, 0);
                }
                if (moved > 0.45)  // flat out, the wheels throw flames
                    for (double[] w : new double[][] {{-15, -18}, {15, -18}, {-15, 16}, {15, 16}})
                        if (r.nextInt(2) == 0) {
                            Vec3 at = local(w[0], 23, w[1]);
                            lvl.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, 0, 0.03, 0);
                        }
            }
            case CART, MAGIC_MOBILE, MAGIC_BIKE -> {
                if (r.nextInt(8) == 0) {
                    Vec3 at = local(0, 9, -13);
                    lvl.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, 0.01, 0);
                }
            }
            case RIVER_SKIFF, RIVER_BOAT -> {
                if (moved > 0.08 && isInWater())
                    for (int i = 0; i < 2; i++) {
                        Vec3 at = local((r.nextDouble() - 0.5) * 10, 22, 30);
                        lvl.addParticle(ParticleTypes.SPLASH, at.x, at.y, at.z, 0, 0.05, 0);
                        lvl.addParticle(ParticleTypes.BUBBLE, at.x, at.y - 0.3, at.z, 0, 0.02, 0);
                    }
            }
            case ROYAL_AIRSHIP -> {
                if (moved > 0.1 && r.nextInt(2) == 0)
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 at = local(side * 33, 15, (r.nextBoolean() ? -40 : 22));
                        lvl.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, 0, 0);
                    }
                if (r.nextInt(6) == 0) {
                    Vec3 at = local(0, 4, 45);
                    lvl.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, -0.02, 0);
                }
            }
            case PARTY_AIRSHIP -> {
                if (moved > 0.1 && r.nextInt(2) == 0)
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 at = local(side * 33, 12, 8);
                        lvl.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, 0, 0);
                    }
                if (r.nextInt(6) == 0) {
                    Vec3 at = local(0, 5, 48);
                    lvl.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, -0.02, 0);
                }
            }
            case SUBMARINE -> {
                if (!isInWater()) return;
                for (int i = 0; i < (moved > 0.08 ? 3 : r.nextInt(8) == 0 ? 1 : 0); i++) {
                    Vec3 at = local((r.nextDouble() - 0.5) * 10, 13 + r.nextDouble() * 4, 38);
                    lvl.addParticle(ParticleTypes.BUBBLE, at.x, at.y, at.z, 0, 0.04, 0);
                }
            }
            case DUNE_GLIDER -> {
                if (moved > 0.15 && onGround())
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 at = local(side * 8.25, 23.5, 20);
                        var under = lvl.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
                        if (!under.isAir()) lvl.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y, at.z, 0, 0.12, 0);
                        if (moved > 0.5) lvl.addParticle(under.is(BlockTags.SAND) ? ParticleTypes.WHITE_SMOKE : ParticleTypes.SNOWFLAKE, at.x, at.y + 0.1, at.z, 0, 0.05, 0);
                    }
            }
            case SKY_SKIFF -> {
                if (moved > 0.12 && r.nextInt(2) == 0)
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 at = local(side * 26, 16, -2);
                        lvl.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, 0, 0);
                    }
                if (r.nextInt(10) == 0) {
                    Vec3 at = local(0, 7, 27);
                    lvl.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, -0.02, 0);
                }
            }
        }
    }

    /** The airship's gasbag rises well above its hitbox, so keep drawing it while any of it is on screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = getBoundingBox();
        return switch (frame) {
            case SKY_SKIFF -> box.inflate(1.5, 0, 1.5).expandTowards(0, 3.4, 0);
            case ROYAL_AIRSHIP -> box.inflate(2.0, 0, 2.5).expandTowards(0, 5.2, 0);
            case PARTY_AIRSHIP -> box.inflate(2.0, 0, 2.5).expandTowards(0, 4.6, 0);
            case SUBMARINE, DUNE_GLIDER -> box.inflate(1.5, 1, 1.5);
            default -> box.inflate(0.75, 0.5, 0.75);
        };
    }

    private void burn(double cost) {
        double before = fuel;
        setFuel(FuelMath.burn(fuel, cost));
        shardsBurned += (before - fuel) / FuelMath.SHARD_FUEL;
        var server = level().getServer();
        int whole = 0;
        while (shardsBurned >= 1) {
            shardsBurned -= 1;
            whole++;
        }
        if (whole > 0 && server != null) {
            MagicReserves.get(server).shardsBurned(server, whole);
            if (getControllingPassenger() instanceof net.minecraft.server.level.ServerPlayer driver)
                com.arcaneguilds.world.edolas.faction.Factions.burned(driver, whole);  // E3.1
        }
    }

    /** The driver's action-bar line. */
    public String dashboard() {
        EngineTier tier = engineTier();
        if (tier == null) return frame.title + ": no engine. Fit a Tier " + frame.minTier.numeral() + " engine or better.";
        if (!frame.accepts(tier)) return "This " + tier.title + " Engine is too weak for the " + frame.title + ".";
        if (fuel() <= 0) return "Out of lacrima. Right-click with Lacrima Shards to refuel.";
        return String.format(Locale.ROOT, "%s Engine%s · %s %.0f/%d · about %d blocks", tier.title, overclocked() ? " (overclocked)" : "",
                fuel() < frame.tank * FuelMath.LOW ? "Low fuel" : "Fuel", Math.ceil(fuel()), frame.tank, FuelMath.blocksLeft(tier, fuel()));
    }

    // ---- interaction ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (held.isEmpty() && !engine().isEmpty()) {
                if (!level().isClientSide) {
                    var out = engine().copy();
                    setEngine(ItemStack.EMPTY);
                    if (!player.getInventory().add(out)) spawnAtLocation(out);
                    player.displayClientMessage(Component.literal("Engine removed."), true);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            return InteractionResult.PASS;
        }
        if (fitted(VehiclePart.SE_PLUG)) {
            for (var part : VehiclePart.values()) {
                if (part.bit <= VehiclePart.SE_PLUG.bit || !held.is(part.item())) continue;
                if (level().isClientSide) return InteractionResult.SUCCESS;
                return fitUpgrade(player, held, part) ? InteractionResult.CONSUME : InteractionResult.FAIL;
            }
        }
        if (held.getItem() instanceof LacrimaEngineItem item) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            return fitEngine(player, held, item.tier) ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        if (!manaDrive() && held.is(EdolasRegistry.LACRIMA_SHARD.get())) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            return refuel(player, held) ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        if (isVehicle() && getPassengers().size() >= frame.seats.length) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    public boolean fitEngine(Player player, ItemStack held, EngineTier tier) {
        if (!engine().isEmpty()) return say(player, "It already has an engine. Sneak and right-click with an empty hand to take it out.");
        if (!frame.accepts(tier)) return say(player, "The " + frame.title + " needs a Tier " + frame.minTier.numeral() + " engine or better.");
        setEngine(held.copyWithCount(1));
        held.consume(1, player);
        player.displayClientMessage(Component.literal(tier.title + " Engine fitted."), true);
        return true;
    }

    public boolean refuel(Player player, ItemStack held) {
        if (manaDrive()) return false;
        if (com.arcaneguilds.world.edolas.lacrima.Charges.over()) return say(player, "The shards are dead stone now. Nothing will burn.");
        int used = FuelMath.shardsToFill(fuel, frame.tank, held.getCount());
        if (used == 0) return say(player, "The tank is full.");
        setFuel(fuel + used * FuelMath.SHARD_FUEL);
        held.consume(used, player);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT, "Fuel %.0f/%d", Math.ceil(fuel), frame.tank)), true);
        return true;
    }

    private static boolean say(Player player, String text) {
        player.displayClientMessage(Component.literal(text), true);
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (level().isClientSide || isRemoved()) return true;
        // Only a player's own hands (or an explosion) take a vehicle apart; spells and arrows don't.
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            if (fitted(VehiclePart.ARMOUR)) {
                damage += amount * 5;
                markHurt();
                if (damage <= 40) return true;
            }
            breakApart();
            return true;
        }
        if (!(source.getDirectEntity() instanceof Player player) || source.getEntity() != player) return false;
        if (player.getAbilities().instabuild) {
            if (!engine().isEmpty()) spawnAtLocation(engine().copy());
            discard();
            return true;
        }
        damage += amount * (fitted(VehiclePart.ARMOUR) ? 5 : 10);
        markHurt();
        if (damage > 40) breakApart();
        return true;
    }

    /** Drops the frame (keeping its fuel) and the engine. */
    public void breakApart() {
        ejectPassengers();
        if (getTags().contains(EVENT_TAG)) {
            // An event ship comes apart in the air: its engine and fuel are lost with it.
            discard();
            return;
        }
        var packed = VehicleFrameItem.withFuel(new ItemStack(VehicleRegistry.frameItem(frame).get()), fuel);
        if (fitted(VehiclePart.SE_PLUG)) VehicleFrameItem.withBuild(packed, engine(), entityData.get(EQUIPMENT));
        else if (!engine().isEmpty()) spawnAtLocation(engine().copy());
        spawnAtLocation(packed);
        setEngine(ItemStack.EMPTY);
        discard();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(VehicleRegistry.frameItem(frame).get());
    }

    // ---- riding ----

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < frame.seats.length;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        // An event ship's crew keep the helm while any of them is aboard, wherever boarding players sit.
        if (getTags().contains(EVENT_TAG) && crewAboard() > 0) return null;
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    /** Non-player riders (an event ship's crew). */
    public int crewAboard() {
        int n = 0;
        for (Entity e : getPassengers()) if (!(e instanceof Player)) n++;
        return n;
    }

    /** Which seat a rider takes: in order of boarding, except that an event ship's crew sit ahead of players. */
    int seatOf(Entity passenger) {
        var all = getPassengers();
        if (!getTags().contains(EVENT_TAG)) return Math.max(0, all.indexOf(passenger));
        int i = 0;
        for (Entity e : all) if (!(e instanceof Player)) { if (e == passenger) return i; i++; }
        for (Entity e : all) if (e instanceof Player) { if (e == passenger) return i; i++; }
        return 0;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        int i = seatOf(passenger);
        Vec3 seat = frame.seats[Math.min(i, frame.seats.length - 1)];
        return new Vec3(seat.x, seat.y, seat.z).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        passenger.setYRot(passenger.getYRot() + deltaYaw);
        passenger.setYHeadRot(passenger.getYHeadRot() + deltaYaw);
        clampRotation(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        clampRotation(passenger);
    }

    private void clampRotation(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float rel = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(rel, -105.0F, 105.0F);
        passenger.yRotO += clamped - rel;
        passenger.setYRot(passenger.getYRot() + clamped - rel);
        passenger.setYHeadRot(passenger.getYRot());
    }

    @Override
    public float maxUpStep() {
        return switch (frame.medium) {
            case LAND, GLIDE -> 1.0f;
            case WATER, DEEP -> 0f;
            case AIR -> 0.6f;
        };
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        // Skiffs glide or float down; land vehicles pass a fall on to their riders, like a minecart.
        return frame.medium == VehicleFrame.Medium.LAND && super.causeFallDamage(distance, multiplier, source);
    }

    // ---- collisions ----

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return (other.canBeCollidedWith() || other.isPushable()) && !isPassengerOfSameVehicle(other);
    }

    // ---- client smoothing (vanilla boat style) ----

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpSteps = 10;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? (float) lerpYRot : getYRot();
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYRot, getXRot());
            lerpSteps--;
        }
    }

    // ---- saving ----

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setFuel(tag.getDouble("fuel"));
        setEquipment(tag.getInt("equipment"));
        shardsBurned = tag.getDouble("shards_burned");
        setEngine(tag.contains("engine") ? ItemStack.parse(registryAccess(), tag.get("engine")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("fuel", fuel);
        if (entityData.get(EQUIPMENT) != 0) tag.putInt("equipment", entityData.get(EQUIPMENT));
        tag.putDouble("shards_burned", shardsBurned);
        if (!engine().isEmpty()) tag.put("engine", engine().save(registryAccess()));
    }
}
