package com.arcaneguilds.world.edolas.raid;

import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.arms.Arms;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.raid.RaidRules.Phase;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * E4.2: the Dorma Anim, the Royal Army's lacrima war-machine, and the raid's boss ({@link RaidRules}).
 * <ul>
 *   <li>Only slayer damage hurts it ({@link EdolasMagic#slayerHit}); anything else glances off its hull.</li>
 *   <li>It raises a lacrima shield every {@link RaidRules#SHIELD_EVERY} ticks that only the hangar turrets break
 *   ({@link #turretHit}).</li>
 *   <li>In the hangar it stomps, fires its cannon and calls Royal soldiers. At half health the Black Sky begins: it
 *   climbs {@link RaidRules#SKY_HEIGHT} above the hangar and circles, the sky darkens (the boss bar's darken and fog
 *   flags), it drains every raider's lacrima items, and lacrima nodes float around it to recharge them.</li>
 * </ul>
 * It is never saved: a server restart ends a raid in progress, and nobody's weekly claim is used.
 */
public class DormaAnim extends PathfinderMob implements net.minecraft.world.entity.PowerableMob {
    private static final EntityDataAccessor<Boolean> SHIELD = SynchedEntityData.defineId(DormaAnim.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SKY = SynchedEntityData.defineId(DormaAnim.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bar = new com.arcaneguilds.quest.OverheadBar(this, Component.literal("Dread Engine"), BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private @Nullable BlockPos hangar;
    private int raiders = RaidRules.MIN_PLAYERS;
    private int timer, attacks, shieldTimer, shieldLeft, drainTimer;
    private double circle;
    private final List<UUID> adds = new ArrayList<>();
    private final List<UUID> nodes = new ArrayList<>();
    private final List<Integer> nodeRespawn = new ArrayList<>();
    private final Map<UUID, Long> told = new HashMap<>();

    public DormaAnim(EntityType<? extends DormaAnim> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 500;
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, RaidRules.HEALTH)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SHIELD, false);
        b.define(SKY, false);
    }

    @Override
    protected void registerGoals() {}

    /** Sets its hangar and its health for {@code players} raiders, then heals it full. */
    public void start(BlockPos hangar, int players) {
        this.hangar = hangar.immutable();
        raiders = players;
        var max = getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(RaidRules.health(players));
        setHealth(getMaxHealth());
        shieldTimer = RaidRules.SHIELD_EVERY / 2;
    }

    public @Nullable BlockPos hangar() {
        return hangar;
    }

    public boolean shielded() {
        return entityData.get(SHIELD);
    }

    /** The shield layer draws while this is true. */
    @Override
    public boolean isPowered() {
        return shielded();
    }

    public Phase phase() {
        return Phase.of(getHealth(), getMaxHealth());
    }

    public boolean blackSky() {
        return entityData.get(SKY);
    }

    public List<UUID> adds() {
        return adds;
    }

    // ---- the shield ----

    public void raiseShield() {
        shieldLeft = RaidRules.shieldHits(raiders);
        entityData.set(SHIELD, true);
        if (level() instanceof ServerLevel level) {
            tell(level, "The Dread Engine raises a lacrima shield. Man the turrets!", ChatFormatting.AQUA);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4f, 0.5f);
        }
    }

    /** A turret shot landed; true if that broke the shield. */
    public boolean turretHit() {
        if (!shielded()) return false;
        if (--shieldLeft > 0) return false;
        entityData.set(SHIELD, false);
        shieldTimer = 0;
        if (level() instanceof ServerLevel level) {
            tell(level, "The shield shatters! Dragon mages, strike now!", ChatFormatting.GOLD);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 4f, 0.5f);
            Arms.fxAt(level, this, "countermand", position().add(0, 2.5, 0), getLookAngle(), 8);
        }
        return true;
    }

    // ---- damage ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide) return false;
        if (!(source.getEntity() instanceof ServerPlayer p) || !EdolasMagic.slayerHit(p)) {
            if (source.getEntity() instanceof ServerPlayer p) warn(p, "Only a Dragon mage's blow can crack the Dread Engine's hull.");
            return false;
        }
        if (shielded()) {
            warn(p, "The lacrima shield holds. The turrets must break it first.");
            return false;
        }
        return super.hurt(source, amount);
    }

    private void warn(ServerPlayer p, String text) {
        long now = level().getGameTime();
        Long last = told.get(p.getUUID());
        if (last != null && now - last < 60) return;
        told.put(p.getUUID(), now);
        p.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.GRAY), true);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- the fight ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) return;
        bar.setProgress(getHealth() / Math.max(1, getMaxHealth()));
        if (hangar == null) hangar = blockPosition();
        if (phase() == Phase.BLACK_SKY && !blackSky()) beginBlackSky(level);
        var target = quarry(level);
        move(level, target);
        if (!shielded() && ++shieldTimer >= RaidRules.SHIELD_EVERY) raiseShield();
        adds.removeIf(id -> !(level.getEntity(id) instanceof RoyalSoldier s) || !s.isAlive());
        if (blackSky()) {
            keepNodes(level);
            if (++drainTimer >= RaidRules.DRAIN_EVERY) {
                drainTimer = 0;
                drain(level);
            }
        }
        if (target != null && ++timer >= RaidRules.period(phase())) {
            timer = 0;
            attack(level, target);
        }
    }

    private @Nullable ServerPlayer quarry(ServerLevel level) {
        ServerPlayer best = null;
        double bestD = Double.MAX_VALUE;
        for (ServerPlayer p : raidersIn(level)) {
            double d = p.distanceToSqr(this);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    /** Players in the arena, alive and in survival or adventure. */
    public List<ServerPlayer> raidersIn(ServerLevel level) {
        var out = new ArrayList<ServerPlayer>();
        BlockPos h = hangar != null ? hangar : blockPosition();
        double r2 = (double) RaidRules.ARENA * RaidRules.ARENA;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && !p.isCreative() && p.isAlive()
                    && p.distanceToSqr(h.getX() + 0.5, p.getY(), h.getZ() + 0.5) <= r2) out.add(p);
        return out;
    }

    private void move(ServerLevel level, @Nullable ServerPlayer target) {
        Vec3 v = getDeltaMovement();
        if (blackSky()) {
            // Circles above the hangar, a little faster when hurt.
            circle += 0.012;
            Vec3 c = Vec3.atBottomCenterOf(hangar).add(Math.cos(circle) * 18, RaidRules.SKY_HEIGHT, Math.sin(circle) * 18);
            Vec3 to = c.subtract(position());
            double d = to.length();
            Vec3 want = d > 0.3 ? to.scale(Math.min(0.5, d * 0.1) / d) : Vec3.ZERO;
            setDeltaMovement(v.lerp(want, 0.1));
        } else if (target != null) {
            // Strides slowly toward the nearest raider, but never leaves the hangar floor.
            Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
            Vec3 home = Vec3.atBottomCenterOf(hangar).subtract(position()).multiply(1, 0, 1);
            Vec3 dir = home.length() > RaidRules.ARENA * 0.4 ? home : to;
            if (dir.length() > 6) {
                dir = dir.normalize().scale(0.09);
                setDeltaMovement(dir.x, v.y, dir.z);
            } else {
                setDeltaMovement(v.x * 0.5, v.y, v.z * 0.5);
            }
        }
        if (target != null) {
            Vec3 to = target.position().subtract(position());
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
    }

    private void beginBlackSky(ServerLevel level) {
        entityData.set(SKY, true);
        setNoGravity(true);
        bar.setDarkenScreen(true).setCreateWorldFog(true);
        for (int i = 0; i < RaidRules.NODES; i++) nodeRespawn.add(1);  // the first nodes appear at once
        bar.setColor(BossEvent.BossBarColor.PURPLE);
        tell(level, "The Dread Engine tears into the sky. Black Sky! It drinks the lacrima from your gear. Break the floating nodes!",
                ChatFormatting.DARK_PURPLE);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 4f, 0.6f);
        Raid.blackSky(level, this);
    }

    // ---- attacks ----

    private void attack(ServerLevel level, ServerPlayer target) {
        attacks++;
        if (!blackSky() && attacks % RaidRules.ADDS_EVERY == 0 && adds.size() < RaidRules.MAX_ADDS) {
            callAdds(level);
            return;
        }
        if (!blackSky() && attacks % 2 == 0 && target.distanceToSqr(this) < RaidRules.STOMP_RADIUS * RaidRules.STOMP_RADIUS * 2) stomp(level);
        else cannon(level, target);
    }

    /** Public for tests and staff. */
    public void stomp(ServerLevel level) {
        double r2 = RaidRules.STOMP_RADIUS * RaidRules.STOMP_RADIUS;
        for (ServerPlayer p : raidersIn(level)) {
            if (p.distanceToSqr(this) > r2 || !p.onGround()) continue;  // jump it
            if (p.hurt(damageSources().mobAttack(this), RaidRules.STOMP_DAMAGE)) {
                Vec3 away = p.position().subtract(position()).multiply(1, 0, 1);
                if (away.lengthSqr() > 1e-4) p.knockback(1.5, -away.x, -away.z);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3f, 0.5f);
        Arms.fxAt(level, this, "countermand", position().add(0, 0.2, 0), getLookAngle(), (int) RaidRules.STOMP_RADIUS);
    }

    /** Fires its lacrima cannon at {@code target}. Public for tests and staff. */
    public void cannon(ServerLevel level, Entity target) {
        Vec3 from = position().add(0, getBbHeight() * 0.7, 0);
        Vec3 dir = target.getEyePosition().subtract(from).normalize();
        int hit = 0;
        for (ServerPlayer p : raidersIn(level)) {
            Vec3 at = p.position().add(0, p.getBbHeight() / 2, 0);
            if (RaidRules.inBeam(from.x, from.y, from.z, dir.x, dir.y, dir.z, at.x, at.y, at.z)
                    && p.hurt(damageSources().mobAttack(this), RaidRules.CANNON_DAMAGE)) hit++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 4f, 0.5f);
        Arms.fxAt(level, this, "spear_ultimate", from, dir, hit);
    }

    private void callAdds(ServerLevel level) {
        for (int i = 0; i < RaidRules.ADDS; i++) {
            var s = WantedRegistry.patrolType(i).create(level);
            if (s == null) continue;
            double a = level.random.nextDouble() * Math.PI * 2;
            s.moveTo(getX() + Math.cos(a) * 6, getY(), getZ() + Math.sin(a) * 6, getYRot(), 0);
            s.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null);
            s.escort(this);
            level.addFreshEntity(s);
            adds.add(s.getUUID());
        }
        tell(level, "Royal soldiers pour into the hangar!", ChatFormatting.RED);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 1.2f);
    }

    // ---- the Black Sky ----

    /** Takes {@link RaidRules#DRAIN} charges from every lacrima item each raider carries. Public for tests. */
    public void drain(ServerLevel level) {
        int total = 0;
        for (ServerPlayer p : raidersIn(level)) {
            int took = 0;
            for (ItemStack s : p.getInventory().items) {
                if (!Charges.charged(s)) continue;
                int have = Charges.get(s);
                int after = RaidRules.drained(have);
                if (after != have) {
                    Charges.set(s, after, Charges.max(s));
                    took += have - after;
                }
            }
            if (took > 0) p.displayClientMessage(Component.literal("The Black Sky drinks " + took + " charges from your gear.")
                    .withStyle(ChatFormatting.DARK_PURPLE), true);
            total += took;
        }
        if (total > 0) Arms.fxAt(level, this, "spear_anti_magic", position().add(0, 2, 0), getLookAngle(), Math.min(20, total));
    }

    /** Keeps {@link RaidRules#NODES} nodes around it: a broken one comes back {@link RaidRules#NODE_RESPAWN} ticks later. */
    private void keepNodes(ServerLevel level) {
        nodes.removeIf(id -> {
            if (level.getEntity(id) instanceof LacrimaNode n && n.isAlive()) return false;
            nodeRespawn.add(RaidRules.NODE_RESPAWN);
            return true;
        });
        int due = 0;
        for (int i = nodeRespawn.size() - 1; i >= 0; i--) {
            int t = nodeRespawn.get(i) - 1;
            if (t <= 0) {
                nodeRespawn.remove(i);
                due++;
            } else {
                nodeRespawn.set(i, t);
            }
        }
        for (int i = 0; i < due; i++) {
            var n = RaidRegistry.NODE.get().create(level);
            if (n == null) continue;
            double a = level.random.nextDouble() * Math.PI * 2, r = 8 + level.random.nextDouble() * 16;
            n.moveTo(hangar.getX() + 0.5 + Math.cos(a) * r, hangar.getY() + 4 + level.random.nextInt(RaidRules.SKY_HEIGHT),
                    hangar.getZ() + 0.5 + Math.sin(a) * r, 0, 0);
            level.addFreshEntity(n);
            nodes.add(n.getUUID());
        }
    }

    public List<UUID> nodes() {
        return nodes;
    }

    // ---- the end ----

    void tell(ServerLevel level, String text, ChatFormatting colour) {
        for (ServerPlayer p : raidersIn(level)) p.sendSystemMessage(Component.literal(text).withStyle(colour));
    }

    /** Removes its adds and nodes (on defeat, or when the raid is stopped). */
    void clearUp(ServerLevel level) {
        for (var id : adds) if (level.getEntity(id) instanceof Entity e) e.discard();
        for (var id : nodes) if (level.getEntity(id) instanceof Entity e) e.discard();
        adds.clear();
        nodes.clear();
    }

    @Override
    public void die(DamageSource source) {
        boolean already = dead;
        super.die(source);
        if (!already && level() instanceof ServerLevel level) {
            clearUp(level);
            Raid.defeated(level, this);
        }
        bar.removeAllPlayers();
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        if (reason.shouldDestroy() && level() instanceof ServerLevel level) clearUp(level);
        super.remove(reason);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {}
}
