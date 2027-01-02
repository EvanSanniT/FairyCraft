package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.cosmetic.ExceedLooks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 3.12c (Evan, Dec 11 and Dec 15): Dragon Slayers get no movement form in {@link TravelModes}. Instead, each
 * of the 7 Dragon Slayer schools summons an Exceed companion on {@code H} (unlocked at Prestige II):
 * <ul>
 *   <li>Summoning puts the Exceed behind the Slayer's shoulders with Aera wings, lifting them into real flight
 *       (climbing, turning and wing beats via {@link Wings});</li>
 *   <li>Mana drains continuously like a held movement form; {@code H} or running out of Mana sets the Slayer
 *       down gently with no fall damage;</li>
 *   <li>Spells still cast on R while carried (Evan, Dec 16); {@code C} fires the Exceed's tap effect and
 *       {@code H} lands (Evan, Dec 20). Dodges, transformations and Unison Raids stay blocked in the air.</li>
 * </ul>
 */
public final class Exceeds {
    private Exceeds() {}

    public record ExceedDef(String schoolId, String slug, String name, boolean canon,
                            String tapName, boolean tapCanon, int primaryRgb, int accentRgb,
                            String lookSummary) {
        public String lookId() {
            return "exceed:" + slug;
        }
    }

    public static final float SUMMON_COST = 4.0f, DRAIN_PER_SEC = 6.0f, TAP_COST = 5.0f;
    public static final int COOLDOWN_TICKS = 20, TAP_COOLDOWN_TICKS = 40;
    /** The rush (Evan, Dec 26 2026): what it costs, how long it lasts and how long until the next, in ticks. */
    public static final float RUSH_COST = 8.0f;
    public static final int RUSH_TICKS = 40, RUSH_COOLDOWN_TICKS = 100;
    /** How fast a rush is, in blocks a tick: about a firework-driven elytra. */
    public static final double RUSH_SPEED = 1.7;
    private static final int RUSH_TRAIL_TICKS = 4;
    public static final int LAUNCH_GRACE_TICKS = 8, SAFE_LANDING_TICKS = 160;
    public static final int FORESIGHT_TICKS = 40;
    public static final double FORESIGHT_RADIUS = 10.0, FORESIGHT_SLOW = 0.30;
    public static final float BUSTER_DROP_DAMAGE = 3.5f, STATIC_SNAP_DAMAGE = 2.0f;

    public static final List<ExceedDef> ALL = List.of(
            new ExceedDef(School.FIRE_DRAGON_SLAYER.id, "happy", "Happy", true,
                    "Max Speed", true, 0x5CA8EE, 0x44A858,
                    "Sky-blue tabby Exstallian with cream tummy, green pack and white Aera wings"),
            new ExceedDef(School.SKY_DRAGON_SLAYER.id, "carla", "Carla", true,
                    "Premonition", false, 0xFAF7F2, 0xE06090,
                    "Ivory-white Exstallian with pink ear ribbon, maroon vest trim and white Aera wings"),
            new ExceedDef(School.IRON_DRAGON_SLAYER.id, "pantherlily", "Pantherlily", true,
                    "Buster Drop", false, 0x2D2D36, 0xE0A830,
                    "Charcoal panther Exstallian with gold eye scar, navy iron armour vest and white Aera wings"),
            new ExceedDef(School.WHITE_DRAGON_SLAYER.id, "lector", "Lector", true,
                    "Halo Switch", false, 0xB83848, 0x2B4478,
                    "Crimson-maroon Exstallian with cream muzzle, navy waistcoat and white Aera wings"),
            new ExceedDef(School.SHADOW_DRAGON_SLAYER.id, "frosch", "Frosch", true,
                    "Ribbit Switch", false, 0x48A848, 0xF08CB0,
                    "Emerald frog-hooded Exstallian with pink dotted belly and white Aera wings"),
            new ExceedDef(School.LIGHTNING_DRAGON_SLAYER.id, "volt", "Volt", false,
                    "Static Snap", false, 0xF4C842, 0x4CE0FF,
                    "Warm gold and cream Exstallian with thunderbolt ears, cyan goggles and white Aera wings"),
            new ExceedDef(School.POISON_DRAGON_SLAYER.id, "nox", "Nox", false,
                    "Venom Haze", false, 0x5E2B7A, 0x6AD868,
                    "Deep plum-violet Exstallian with amber eyes, snake scarf, vial satchel and white Aera wings"));

    public static final Map<String, ExceedDef> BY_SCHOOL;
    public static final Map<String, ExceedDef> BY_SLUG;

    static {
        var bySchool = new HashMap<String, ExceedDef>();
        var bySlug = new HashMap<String, ExceedDef>();
        for (var e : ALL) {
            bySchool.put(e.schoolId(), e);
            bySlug.put(e.slug(), e);
        }
        BY_SCHOOL = Map.copyOf(bySchool);
        BY_SLUG = Map.copyOf(bySlug);
    }

    private static final class Carried {
        final ExceedDef def;
        final long launchUntil;

        Carried(ExceedDef def, long launchUntil) {
            this.def = def;
            this.launchUntil = launchUntil;
        }
    }

    private static final Map<UUID, Carried> active = new HashMap<>();
    private static final Map<UUID, Long> ready = new HashMap<>();
    private static final Map<UUID, Long> tapReady = new HashMap<>();
    private static final Map<UUID, Long> rushUntil = new HashMap<>();
    private static final Map<UUID, Long> safeLandingUntil = new HashMap<>();
    private static final Map<UUID, Long> busterDiveUntil = new HashMap<>();
    private static final Map<UUID, Long> foresightUntil = new HashMap<>();
    private static final Map<UUID, Long> phaseUntil = new HashMap<>();

    public static ExceedDef forSchool(String schoolId) {
        return schoolId == null ? null : BY_SCHOOL.get(schoolId);
    }

    public static ExceedDef bySlug(String slug) {
        return slug == null ? null : BY_SLUG.get(slug);
    }

    public static boolean unlocked(ServerPlayer p) {
        return p != null && PlayerStore.INSTANCE.magic(p).prestige() >= TravelModes.UNLOCK_PRESTIGE;
    }

    public static boolean isCarrying(ServerPlayer p) {
        return p != null && active.containsKey(p.getUUID());
    }

    /** Only the server's timed descent after dismissal, never a potion or a dive timer alone. */
    public static boolean landing(ServerPlayer p) {
        Long until = safeLandingUntil.get(p.getUUID());
        return until != null && now(p) < until && p.isAlive() && !isCarrying(p)
                && !p.onGround() && !p.isInWater() && !p.isPassenger() && p.hasEffect(MobEffects.SLOW_FALLING);
    }

    public static ExceedDef activeExceed(ServerPlayer p) {
        var c = p == null ? null : active.get(p.getUUID());
        return c == null ? null : c.def;
    }

    public static boolean launching(ServerPlayer p) {
        var c = p == null ? null : active.get(p.getUUID());
        return c != null && now(p) <= c.launchUntil;
    }

    public static boolean isPhasing(ServerPlayer p) {
        return p != null && now(p) <= phaseUntil.getOrDefault(p.getUUID(), Long.MIN_VALUE);
    }

    public static float drainPerSec(ServerPlayer p) {
        return (float) (DRAIN_PER_SEC * TravelModes.lerp(TravelModes.DRAIN_START, 1.0, TravelModes.growth(p)));
    }

    public static int cooldown(ServerPlayer p) {
        return p == null ? 0 : (int) Math.clamp(ready.getOrDefault(p.getUUID(), 0L) - now(p), 0L, 200L);
    }

    public static int tapCooldown(ServerPlayer p) {
        return p == null ? 0 : (int) Math.clamp(tapReady.getOrDefault(p.getUUID(), 0L) - now(p), 0L, 200L);
    }

    /**
     * Handles {@code B} when pressed by a Dragon Slayer: lifts off into real Aera flight if grounded/free, or sets
     * down gently if already carried. Returns false for non-Dragon Slayers so {@link TravelModes} runs.
     */
    /**
     * Evan (Dec 26 2026): "I want exceeds to be faster" (before, they stayed below High Speed's 0.56 blocks a tick). The
     * speed grows with level and rank: 0.60 blocks a tick at level 1 up to 0.85 at level 100, +0.02 per prestige
     * (0.95 at Prestige V level 100). Wings in full forms keep their own 1.1.
     */
    public static double cruise(int level, int prestige) {
        double lv = Math.clamp((level - 1) / 99.0, 0, 1);
        return 0.60 + 0.25 * lv + 0.02 * Math.clamp(prestige, 0, 5);
    }

    public static boolean use(ServerPlayer p, MagicData d) {
        ExceedDef def = forSchool(d.schoolId());
        if (def == null) return false;
        if (!unlocked(p)) {
            Casting.hintPublic(p, ExceedLooks.name(p, def) + " opens at Prestige II.");
            return true;
        }
        if (active.containsKey(p.getUUID())) {
            end(p, true, false);
            return true;
        }
        long time = now(p);
        if (time < ready.getOrDefault(p.getUUID(), 0L)) return true;
        if (Casting.isPinned(p)) {
            Casting.hintPublic(p, "You can't fly while held.");
            return true;
        }
        if (d.mana() < SUMMON_COST || !d.drain(SUMMON_COST, time)) {
            Casting.hintPublic(p, "Not enough Mana for " + ExceedLooks.name(p, def) + ".");
            return true;
        }
        busterDiveUntil.remove(p.getUUID());
        active.put(p.getUUID(), new Carried(def, time + LAUNCH_GRACE_TICKS));
        liftIntoFlight(p);
        ModNetwork.broadcastTravel(p, def.lookId());
        ModNetwork.sync(p);
        return true;
    }

    private static void liftIntoFlight(ServerPlayer p) {
        if (p.onGround()) {
            Vec3 up = p.position().add(0, 0.65, 0);
            if (p.level().noCollision(p, p.getBoundingBox().move(0, 0.65, 0))) {
                p.moveTo(up.x, up.y, up.z);
            }
        }
        p.setOnGround(false);
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, Math.max(v.y, 0.52), v.z);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.startFallFlying();
    }

    /** Applies an upward climb beat while carried (also usable from tests and client climb feedback). */
    public static boolean climb(ServerPlayer p) {
        if (!isCarrying(p)) return false;
        p.setOnGround(false);
        if (!p.isFallFlying()) p.startFallFlying();
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, Math.min(0.85, Math.max(0.25, v.y + 0.32)), v.z);
        p.move(MoverType.SELF, new Vec3(0, 0.45, 0));
        p.resetFallDistance();
        p.hurtMarked = true;
        return true;
    }

    /** Whether the Exceed is rushing, and for how many more ticks. */
    public static int rushing(ServerPlayer p) {
        return !isCarrying(p) ? 0 : (int) Math.clamp(rushUntil.getOrDefault(p.getUUID(), 0L) - now(p), 0L, RUSH_TICKS);
    }

    public static int rushCooldown(ServerPlayer p) {
        Long until = p == null ? null : rushUntil.get(p.getUUID());
        return until == null ? 0 : (int) Math.clamp(until - RUSH_TICKS + RUSH_COOLDOWN_TICKS - now(p), 0L, RUSH_COOLDOWN_TICKS);
    }

    /** All the Exceed has, straight ahead, for two seconds. The client flies it (WingsClient). */
    public static boolean rush(ServerPlayer p, MagicData d) {
        Carried carried = active.get(p.getUUID());
        if (carried == null) return false;
        long time = now(p);
        if (rushCooldown(p) > 0) return true;
        if (Casting.isPinned(p)) {
            Casting.hintPublic(p, "You can't fly while held.");
            return true;
        }
        if (d.mana() < RUSH_COST || !d.drain(RUSH_COST, time)) {
            Casting.hintPublic(p, "Not enough Mana to rush.");
            return true;
        }
        rushUntil.put(p.getUUID(), time + RUSH_TICKS);
        if (!p.isFallFlying()) p.startFallFlying();
        p.serverLevel().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, net.minecraft.sounds.SoundSource.PLAYERS, .9f, .6f);
        p.serverLevel().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.ELYTRA_FLYING, net.minecraft.sounds.SoundSource.PLAYERS, .25f, 1.6f);
        ModNetwork.sync(p);
        return true;
    }

    /** The white path its wings cut, in the Exceed's own element, over and over while the rush lasts. */
    private static void rushTrail(ServerPlayer p, ExceedDef def, long time) {
        if (time % RUSH_TRAIL_TICKS != 0) return;
        Vec3 at = p.position();
        ModNetwork.broadcastTravelTap(p, "exceed_" + def.slug(), at.subtract(p.getLookAngle().scale(RUSH_SPEED * RUSH_TRAIL_TICKS)), at);
    }

    /** Whether what was drawn from {@code from} to {@code to} is a piece of a rush's trail, not an ability: it is just that long. */
    public static boolean rushTrail(Vec3 from, Vec3 to) {
        return Math.abs(from.distanceTo(to) - RUSH_SPEED * RUSH_TRAIL_TICKS) < 1e-3;
    }

    /** Triggers the carried Exceed's unique tap effect without hurting the caster. */
    public static boolean tap(ServerPlayer p, MagicData d) {
        Carried carried = active.get(p.getUUID());
        if (carried == null) return false;
        long time = now(p);
        if (time < tapReady.getOrDefault(p.getUUID(), 0L)) return true;
        if (d.mana() < TAP_COST || !d.drain(TAP_COST, time)) {
            Casting.hintPublic(p, "Not enough Mana for " + carried.def.tapName() + ".");
            return true;
        }
        tapReady.put(p.getUUID(), time + TAP_COOLDOWN_TICKS);
        ExceedDef def = carried.def;
        Vec3 from = p.position(), to = from;
        switch (def.slug()) {
            case "happy" -> {
                Vec3 dir = horizontalOrLook(p.getLookAngle(), p.getYRot());
                p.setDeltaMovement(dir.scale(1.35).add(0, 0.14, 0));
                p.hurtMarked = true;
                p.resetFallDistance();
                to = from.add(dir.scale(4.0));
            }
            case "carla" -> {
                foresightUntil.put(p.getUUID(), time + FORESIGHT_TICKS);
                slowNearbyVanillaProjectiles(p, from);
                for (var e : TravelModes.enemiesNear(p, from, 12.0)) {
                    TravelModes.effect(e, MobEffects.GLOWING, FORESIGHT_TICKS, 0, p);
                }
                to = from.add(0, 0.5, 0);
            }
            case "pantherlily" -> {
                end(p, true, false);
                p.setOnGround(false);
                p.setDeltaMovement(p.getLookAngle().x * 0.35, -1.35, p.getLookAngle().z * 0.35);
                p.hurtMarked = true;
                p.resetFallDistance();
                safeLandingUntil.put(p.getUUID(), time + SAFE_LANDING_TICKS);
                busterDiveUntil.put(p.getUUID(), time + 30);
                if (nearGround(p)) {
                    busterSlam(p);
                    busterDiveUntil.remove(p.getUUID());
                }
                to = from.add(0, -1.5, 0);
            }
            case "lector", "frosch" -> to = switchMidair(p, "lector".equals(def.slug()));
            case "volt" -> {
                Vec3 dir = p.getLookAngle();
                if (dir.lengthSqr() < 1e-6) dir = Vec3.directionFromRotation(0, p.getYRot());
                to = Casting.dashDestination(p, dir.normalize(), 4.5);
                if (!to.equals(from)) p.teleportTo(to.x, to.y, to.z);
                p.resetFallDistance();
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
                for (var e : TravelModes.enemiesNear(p, to, 2.5)) {
                    TravelModes.hurt(p, e, STATIC_SNAP_DAMAGE);
                    TravelModes.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1, p);
                }
            }
            case "nox" -> {
                Vec3 dir = horizontalOrLook(p.getLookAngle(), p.getYRot());
                p.setDeltaMovement(dir.scale(0.85).add(0, 0.2, 0));
                p.hurtMarked = true;
                p.resetFallDistance();
                to = from.add(dir.scale(3.0));
                for (var e : TravelModes.enemiesNear(p, from, 3.0)) {
                    TravelModes.effect(e, MobEffects.POISON, 60, 0, p);
                    TravelModes.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 0, p);
                }
            }
            default -> {}
        }
        ModNetwork.broadcastTravelTap(p, "exceed_" + def.slug(), from, to);
        ModNetwork.sync(p);
        return true;
    }

    private static Vec3 switchMidair(ServerPlayer p, boolean lightFlash) {
        Vec3 from = p.position();
        Vec3 look = p.getLookAngle();
        if (look.lengthSqr() < 1e-6) look = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 aim = look.normalize();
        LivingEntity best = null;
        double bestDot = 0.72;
        for (var e : TravelModes.enemiesNear(p, from.add(aim.scale(5.0)), 6.5)) {
            Vec3 delta = e.position().subtract(from);
            double dist = delta.length();
            if (dist < 1.0 || dist > 12.0) continue;
            double dot = delta.normalize().dot(aim);
            if (dot > bestDot && !Casting.wallBetween(p, p.getEyePosition(), e.getEyePosition())) {
                bestDot = dot;
                best = e;
            }
        }
        if (best != null) {
            Vec3 targetPos = best.position();
            if (p.level().noCollision(p, p.getBoundingBox().move(targetPos.subtract(from)))) {
                p.teleportTo(targetPos.x, targetPos.y, targetPos.z);
                p.resetFallDistance();
                if (best.level().noCollision(best, best.getBoundingBox().move(from.subtract(targetPos)))) {
                    best.teleportTo(from.x, from.y, from.z);
                    best.resetFallDistance();
                }
                if (lightFlash) {
                    TravelModes.effect(best, MobEffects.BLINDNESS, 20, 0, p);
                    TravelModes.effect(best, MobEffects.GLOWING, 30, 0, p);
                } else {
                    phaseUntil.put(p.getUUID(), now(p) + 10);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
                }
                return targetPos;
            }
        }
        Vec3 dest = Casting.dashDestination(p, aim, 4.5);
        if (!dest.equals(from)) p.teleportTo(dest.x, dest.y, dest.z);
        p.resetFallDistance();
        if (lightFlash) {
            for (var e : TravelModes.enemiesNear(p, from, 2.5)) TravelModes.effect(e, MobEffects.BLINDNESS, 20, 0, p);
        } else {
            phaseUntil.put(p.getUUID(), now(p) + 10);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
        }
        return dest;
    }

    private static boolean nearGround(ServerPlayer p) {
        BlockPos below = p.blockPosition().below();
        return p.onGround() || !p.level().getBlockState(below).getCollisionShape(p.level(), below).isEmpty();
    }

    private static void busterSlam(ServerPlayer p) {
        Vec3 at = p.position();
        for (var e : TravelModes.enemiesNear(p, at, 3.0)) {
            TravelModes.hurt(p, e, BUSTER_DROP_DAMAGE);
            e.knockback(0.8, at.x - e.getX(), at.z - e.getZ());
            e.hurtMarked = true;
        }
    }

    private static void slowNearbyVanillaProjectiles(ServerPlayer p, Vec3 at) {
        var box = new AABB(at, at).inflate(FORESIGHT_RADIUS);
        for (var proj : p.level().getEntitiesOfClass(Projectile.class, box,
                pr -> pr.isAlive() && !p.equals(pr.getOwner()) && pr.position().distanceToSqr(at) <= FORESIGHT_RADIUS * FORESIGHT_RADIUS)) {
            proj.setDeltaMovement(proj.getDeltaMovement().scale(FORESIGHT_SLOW));
            proj.hurtMarked = true;
        }
    }

    /** Slows incoming enemy {@code SpellShot}s near any Sky Dragon Slayer with active Carla Premonition. */
    public static double shotSlowFactor(ServerLevel level, Vec3 at, ServerPlayer shooter) {
        if (level == null || at == null) return 1.0;
        long time = level.getGameTime();
        double minSq = FORESIGHT_RADIUS * FORESIGHT_RADIUS;
        for (var entry : foresightUntil.entrySet()) {
            if (time > entry.getValue()) continue;
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (owner == null || owner.level() != level || owner == shooter) continue;
            if (shooter != null && !Casting.enemy(owner, shooter)) continue;
            if (owner.position().distanceToSqr(at) <= minSq) return FORESIGHT_SLOW;
        }
        return 1.0;
    }

    public static void tick(ServerPlayer p) {
        long time = now(p);
        Long landUntil = safeLandingUntil.get(p.getUUID());
        if (landUntil != null) {
            p.resetFallDistance();
            if (busterDiveUntil.containsKey(p.getUUID())) {
                if (time > busterDiveUntil.get(p.getUUID()) || nearGround(p)) {
                    busterDiveUntil.remove(p.getUUID());
                    if (nearGround(p)) busterSlam(p);
                }
            }
            if (p.onGround() || p.isInWater() || time > landUntil) {
                safeLandingUntil.remove(p.getUUID());
                p.removeEffect(MobEffects.SLOW_FALLING);
            }
        }
        Long pre = foresightUntil.get(p.getUUID());
        if (pre != null) {
            if (time > pre) foresightUntil.remove(p.getUUID());
            else slowNearbyVanillaProjectiles(p, p.position());
        }
        Carried c = active.get(p.getUUID());
        if (c == null) return;
        MagicData d = Casting.state(p);
        if (!d.hasChosen() || forSchool(d.schoolId()) == null
                || !d.drain(drainPerSec(p) / 20f, time)) {
            end(p, true, true);
            return;
        }
        p.resetFallDistance();
        if (rushing(p) > 0) rushTrail(p, c.def, time);
        if (time == rushUntil.getOrDefault(p.getUUID(), 0L)) ModNetwork.sync(p);
        else if (time % 10 == 0) ModNetwork.syncMana(p);
        if (time % 100 == 0) ModNetwork.broadcastTravel(p, c.def.lookId());
    }

    /** Dismisses the carried Exceed and sets the Slayer down gently with no fall damage. */
    public static void end(ServerPlayer p, boolean cooldown, boolean outOfMana) {
        Carried c = active.remove(p.getUUID());
        if (c == null) return;
        long time = now(p);
        if (p.isFallFlying()) p.stopFallFlying();
        p.resetFallDistance();
        if (!p.onGround() && !p.isInWater()) {
            safeLandingUntil.put(p.getUUID(), time + SAFE_LANDING_TICKS);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SAFE_LANDING_TICKS, 0, false, false, true));
        }
        if (outOfMana) Casting.hintPublic(p, "Out of Mana: " + ExceedLooks.name(p, c.def) + " sets you down.");
        ModNetwork.broadcastTravel(p, "");
        if (cooldown) ready.put(p.getUUID(), time + COOLDOWN_TICKS);
        ModNetwork.sync(p);
    }

    public static void clear(ServerPlayer p) {
        if (p == null) return;
        boolean was = active.remove(p.getUUID()) != null;
        if (was && p.isFallFlying()) p.stopFallFlying();
        if (was) ModNetwork.broadcastTravel(p, "");
        ready.remove(p.getUUID());
        tapReady.remove(p.getUUID());
        rushUntil.remove(p.getUUID());
        safeLandingUntil.remove(p.getUUID());
        busterDiveUntil.remove(p.getUUID());
        foresightUntil.remove(p.getUUID());
        phaseUntil.remove(p.getUUID());
    }

    public static void reset() {
        active.clear();
        ready.clear();
        tapReady.clear();
        rushUntil.clear();
        safeLandingUntil.clear();
        busterDiveUntil.clear();
        foresightUntil.clear();
        phaseUntil.clear();
    }

    private static Vec3 horizontalOrLook(Vec3 look, float yRot) {
        Vec3 dir = look == null ? Vec3.ZERO : look;
        if (dir.lengthSqr() < 1e-6) dir = Vec3.directionFromRotation(0, yRot);
        return dir.normalize();
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }
}
