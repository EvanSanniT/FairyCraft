package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.tartaros.GateBossRules.Curse;
import com.arcaneguilds.world.tartaros.GateBossRules.Shape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Step T1.4: an Etherious keeper of one of the Nine Gates, or the Underworld King on the Crown. It fights only with
 * Curses ({@link GateBossRules}): each is marked on the floor first, then lands on whoever is still inside the mark.
 * It is never saved ({@link GateBosses} puts one back when someone walks into its arena) and drops nothing; the
 * reward is XP and a seal, paid by {@link GateBosses#defeated}. The client draws it with the effects pass (TeacherFx).
 */
public class GateDemon extends PathfinderMob implements Enemy {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GateDemon.class, EntityDataSerializers.INT);
    /** 0 idle, 1 marking a Curse, 2 enraged and idle, 3 enraged and marking: for the client's pose. */
    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(GateDemon.class, EntityDataSerializers.BYTE);

    /** Demons the client can see, so the effects pass knows it has something to draw. */
    public static final Set<GateDemon> CLIENT = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** A mark on the floor: a centre, an aim (lines) and a sector mask (sectors). */
    record Mark(double x, double z, double yaw, int sectors) {}

    private BlockPos home = BlockPos.ZERO;
    private ServerBossEvent bar;
    private final Set<UUID> fighters = new HashSet<>();
    private int nextCurse = 40, curseIndex, emptyTicks;
    private Curse casting;
    private final List<Mark> marks = new ArrayList<>();
    private int landIn;
    private double markY;
    private double toughness = 1;

    public GateDemon(EntityType<? extends GateDemon> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KIND, 0);
        b.define(POSE, (byte) 0);
    }

    public int kind() {
        return Math.floorMod(entityData.get(KIND), GateBossRules.KINDS);
    }

    public boolean marking() {
        return (entityData.get(POSE) & 1) != 0;
    }

    public boolean enragedPose() {
        return (entityData.get(POSE) & 2) != 0;
    }

    /** Sets the kind, the arena's centre, and health for this many players. */
    void setup(int kind, BlockPos home, int players) {
        entityData.set(KIND, kind);
        this.home = home;
        double h = GateBossRules.health(kind, players);
        // the game caps health at 1024: past that, the demon keeps its share of health and takes a share of each blow
        toughness = Math.max(1, h / GateBossRules.HEALTH_CAP);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(h / toughness);
        setHealth((float) (h / toughness));
        int colour = GateBossRules.COLOURS[kind];
        setCustomName(Component.literal(GateBossRules.title(kind)).withStyle(s -> s.withColor(colour)));
        setCustomNameVisible(true);
        bar = new ServerBossEvent(Component.literal(GateBossRules.title(kind)).withStyle(s -> s.withColor(colour)),
                kind == GateBossRules.KING ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.NOTCHED_10);
        bar.setDarkenScreen(kind == GateBossRules.KING);
    }

    public BlockPos home() {
        return home;
    }

    public Set<UUID> fighters() {
        return fighters;
    }

    /** Its full health as the rules count it (the attribute is capped; see {@link #setup}). */
    public double fullHealth() {
        return getMaxHealth() * toughness;
    }

    public boolean enraged() {
        return GateBossRules.enraged(getHealth(), getMaxHealth());
    }

    // ---- the fight ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) CLIENT.add(this);
    }

    public static boolean anyOnClient() {
        CLIENT.removeIf(d -> d.isRemoved());
        return !CLIENT.isEmpty();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) return;
        List<ServerPlayer> arena = GateBosses.arena(level, kind(), home);
        syncBar(arena);
        if (casting != null) {                                    // a Curse in flight lands even if everyone ran
            entityData.set(POSE, (byte) (1 | (enraged() ? 2 : 0)));
            if (!arena.isEmpty()) {
                getLookControl().setLookAt(nearest(arena), 30, 30);
                move(nearest(arena));
            }
            if (landIn % 3 == 0 || landIn < 10) drawMarks(level, landIn < 10);
            if (--landIn <= 0) land(level, arena);
            return;
        }
        if (arena.isEmpty()) {
            if (++emptyTicks > GateBossRules.EMPTY_TICKS) discard();      // nobody left: the gate resets
            return;
        }
        emptyTicks = 0;
        ServerPlayer target = nearest(arena);
        getLookControl().setLookAt(target, 30, 30);
        move(target);
        boolean enraged = enraged();
        entityData.set(POSE, (byte) (enraged ? 2 : 0));
        if (--nextCurse > 0) return;
        var list = GateBossRules.curses(kind());
        casting = list.get(curseIndex++ % list.size());
        landIn = GateBossRules.windup(casting, enraged);
        placeMarks(level, spots(arena), target.position());
        level.playSound(null, blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, .7f,
                kind() == GateBossRules.KING ? .5f : .9f);
        for (ServerPlayer p : arena)
            p.displayClientMessage(Component.literal(GateBossRules.title(kind()) + ": " + casting.name())
                    .withStyle(s -> s.withColor(GateBossRules.COLOURS[kind()])), true);
    }

    /** Marks one of its Curses now, aimed at the nearest player in the arena (tests, staff). Returns its warning ticks. */
    public int castNow(int index) {
        if (!(level() instanceof ServerLevel level)) return 0;
        List<ServerPlayer> arena = GateBosses.arena(level, kind(), home);
        var list = GateBossRules.curses(kind());
        casting = list.get(Math.floorMod(index, list.size()));
        landIn = GateBossRules.windup(casting, enraged());
        // with nobody in the arena (a staff preview), it aims at the gate in the south wall
        Vec3 aim = arena.isEmpty() ? Vec3.atBottomCenterOf(home).add(0, 0, 4) : nearest(arena).position();
        List<Vec3> spots = arena.isEmpty() ? List.of(aim, aim.add(-3.5, 0, -2), aim.add(3, 0, -5)) : spots(arena);
        placeMarks(level, spots, aim);
        return landIn;
    }

    /** The Curse being marked, or null. */
    public Curse casting() {
        return casting;
    }

    private void syncBar(List<ServerPlayer> arena) {
        if (bar == null) return;
        bar.setProgress(Math.clamp(getHealth() / getMaxHealth(), 0f, 1f));
        for (ServerPlayer p : List.copyOf(bar.getPlayers())) if (!arena.contains(p)) bar.removePlayer(p);
        for (ServerPlayer p : arena) bar.addPlayer(p);
    }

    private ServerPlayer nearest(List<ServerPlayer> arena) {
        ServerPlayer best = arena.get(0);
        for (ServerPlayer p : arena) if (p.distanceToSqr(this) < best.distanceToSqr(this)) best = p;
        return best;
    }

    /** Walk after the nearest player, but never off the arena; some keepers hold their dais (GateBossRules.holdsDais). */
    private void move(ServerPlayer target) {
        int k = kind();
        if (casting != null || GateBossRules.holdsDais(k)) {
            getNavigation().stop();
            if (position().distanceToSqr(Vec3.atBottomCenterOf(home)) > 2.5)
                getNavigation().moveTo(home.getX() + .5, home.getY(), home.getZ() + .5, 1.0);
            return;
        }
        double leash = k == GateBossRules.KING ? GateBossRules.CROWN_RADIUS - 4 : GateBossRules.CHAMBER_HALF - 1.5;
        double tx = target.getX() - home.getX() - .5, tz = target.getZ() - home.getZ() - .5;
        double d = Math.hypot(tx, tz);
        if (d > leash) {
            tx *= leash / d;
            tz *= leash / d;
        }
        if (distanceTo(target) > 3.5) getNavigation().moveTo(home.getX() + .5 + tx, target.getY(), home.getZ() + .5 + tz, 1.0);
        else getNavigation().stop();
    }

    private static List<Vec3> spots(List<ServerPlayer> arena) {
        List<Vec3> out = new ArrayList<>();
        for (ServerPlayer p : arena) out.add(p.position());
        return out;
    }

    /** Marks the floor for the current Curse: circles on the given spots, the rest aimed at {@code target}. */
    private void placeMarks(ServerLevel level, List<Vec3> arena, Vec3 target) {
        marks.clear();
        // marks lie on the floor players stand on: a step below a keeper's dais, the roof itself on the Crown
        markY = kind() == GateBossRules.KING ? home.getY() : home.getY() - 1;
        Curse c = casting;
        double aim = Math.atan2(target.z - getZ(), target.x - getX());
        switch (c.shape()) {
            case RING -> marks.add(new Mark(getX(), getZ(), 0, 0));
            case SECTORS -> {                                     // always the target's own sector, so standing still loses
                int mine = 1 << GateBossRules.sector(target.x - getX(), target.z - getZ());
                marks.add(new Mark(getX(), getZ(), 0, GateBossRules.sectors(random.nextLong(), c.count()) | mine));
            }
            case LINE -> {
                int n = Math.max(1, c.count());
                double spread = Math.toRadians(n > 2 ? 90.0 / n : 28);
                for (int i = 0; i < n; i++) {
                    double yaw = c.count() == 2 && kind() == GateBossRules.ARMS ? aim + i * Math.PI / 2   // a cross
                            : c.count() == 4 ? aim + i * Math.PI / 2
                            : aim + (i - (n - 1) / 2.0) * spread;
                    marks.add(new Mark(getX(), getZ(), yaw, 0));
                }
            }
            case CIRCLE -> {
                if (c.count() == 0) {
                    marks.add(new Mark(getX(), getZ(), 0, 0));
                } else {
                    for (int i = 0; i < c.count(); i++) {
                        Vec3 p = arena.get(i % arena.size());
                        double ox = i < arena.size() ? 0 : (random.nextDouble() - .5) * 6;
                        double oz = i < arena.size() ? 0 : (random.nextDouble() - .5) * 6;
                        marks.add(new Mark(p.x + ox, p.z + oz, 0, 0));
                    }
                }
            }
        }
        drawMarks(level, false);
    }

    /** Radius the sectors reach: the whole arena. */
    private double sectorReach() {
        return kind() == GateBossRules.KING ? GateBossRules.CROWN_RADIUS + 1 : GateBossRules.CHAMBER_HALF * 1.5;
    }

    private DustParticleOptions dust(boolean bright) {
        int c = GateBossRules.COLOURS[kind()];
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        return new DustParticleOptions(bright ? new Vector3f(1f, .15f, .1f) : new Vector3f(r, g, b), bright ? 2.4f : 2f);
    }

    /** Outlines every mark on the floor; brighter in the last moments before it lands. */
    private void drawMarks(ServerLevel level, boolean bright) {
        ParticleOptions d = dust(bright);
        Curse c = casting;
        for (Mark m : marks) {
            switch (c.shape()) {
                case CIRCLE -> outline(level, d, m.x(), m.z(), c.a());
                case RING -> {
                    outline(level, d, m.x(), m.z(), c.a());
                    outline(level, d, m.x(), m.z(), c.b());
                }
                case LINE -> {
                    double ux = Math.cos(m.yaw()), uz = Math.sin(m.yaw());
                    for (double t = 0; t <= c.a(); t += .6) {
                        for (int s = -1; s <= 1; s += 2)
                            dot(level, d, m.x() + ux * t - uz * c.b() * s, m.z() + uz * t + ux * c.b() * s);
                    }
                }
                case SECTORS -> {
                    double reach = sectorReach();
                    for (int k = 0; k < 8; k++) {
                        if ((m.sectors() & 1 << k) == 0) continue;
                        double mid = k * Math.PI / 4;
                        for (double r = 1; r <= reach; r += .8)
                            for (int s = -1; s <= 1; s++) {
                                double a = mid + s * Math.PI / 9;
                                dot(level, d, m.x() + Math.cos(a) * r, m.z() + Math.sin(a) * r);
                            }
                    }
                }
            }
        }
    }

    private void outline(ServerLevel level, ParticleOptions d, double x, double z, double r) {
        int n = Math.max(14, (int) (r * 9));
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            dot(level, d, x + Math.cos(a) * r, z + Math.sin(a) * r);
        }
    }

    /** One mark particle, lying on whatever is underfoot there (the floor, a dais step); none inside a wall. */
    private void dot(ServerLevel level, ParticleOptions d, double x, double z) {
        var pos = net.minecraft.core.BlockPos.containing(x, markY, z).mutable();
        for (int up = 0; up < 3; up++, pos.move(0, 1, 0)) {
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            double top = shape.isEmpty() ? pos.getY() : pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            if (top < pos.getY() + 1) {
                level.sendParticles(d, x, top + .15, z, 1, 0, 0, 0, 0);
                return;
            }
        }
    }

    /** Whether a point on the floor lies inside any mark of the current Curse. */
    public boolean inMarks(double x, double z) {
        Curse c = casting;
        if (c == null) return false;
        for (Mark m : marks) {
            double dx = x - m.x(), dz = z - m.z();
            boolean in = switch (c.shape()) {
                case CIRCLE -> GateBossRules.inCircle(dx, dz, c.a());
                case RING -> GateBossRules.inRing(dx, dz, c.a(), c.b());
                case LINE -> GateBossRules.inLine(dx, dz, m.yaw(), c.a(), c.b());
                case SECTORS -> dx * dx + dz * dz <= sectorReach() * sectorReach() && dx * dx + dz * dz > .64
                        && (m.sectors() & 1 << GateBossRules.sector(dx, dz)) != 0;
            };
            if (in) return true;
        }
        return false;
    }

    private void land(ServerLevel level, List<ServerPlayer> arena) {
        Curse c = casting;
        int k = kind();
        if (k == GateBossRules.WINGED && c.shape() == Shape.CIRCLE && !marks.isEmpty()) {
            Mark m = marks.get(0);                                            // the dive: it lands where it marked
            teleportTo(m.x(), getY(), m.z());
        }
        var source = GateBosses.curse(level, this);
        float healed = 0;
        for (ServerPlayer p : arena) {
            if (Math.abs(p.getY() - markY) > 3.2 || !inMarks(p.getX(), p.getZ())) continue;
            float dmg = GateBossRules.damage(c, p.getMaxHealth());
            if (p.hurt(source, dmg)) {
                healed += dmg;
                afflict(p, k);
            }
        }
        if (k == GateBossRules.SOUL && healed > 0) heal(healed * .5f);      // the Soul-Eater feeds on what it takes
        landFx(level, c);
        casting = null;
        marks.clear();
        nextCurse = GateBossRules.gap(k, enraged());
    }

    /** What the last four keepers leave behind: frost slows, thorns root, plague poisons, the grave withers. */
    private static void afflict(ServerPlayer p, int k) {
        var e = switch (k) {
            case GateBossRules.FROST -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
            case GateBossRules.THORN -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 25, 3);
            case GateBossRules.PLAGUE -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 80, 0);
            case GateBossRules.NECRO -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 60, 0);
            default -> null;
        };
        if (e != null) p.addEffect(e);
    }

    private void landFx(ServerLevel level, Curse c) {
        int k = kind();
        ParticleOptions burst = switch (k) {
            case GateBossRules.BOMB -> ParticleTypes.EXPLOSION;
            case GateBossRules.STORM -> ParticleTypes.ELECTRIC_SPARK;
            case GateBossRules.WINGED -> ParticleTypes.CLOUD;
            case GateBossRules.SOUL -> ParticleTypes.SCULK_SOUL;
            case GateBossRules.ARMS -> ParticleTypes.SWEEP_ATTACK;
            case GateBossRules.FROST -> ParticleTypes.SNOWFLAKE;
            case GateBossRules.THORN -> ParticleTypes.CRIMSON_SPORE;
            case GateBossRules.PLAGUE -> ParticleTypes.SNEEZE;
            case GateBossRules.NECRO -> ParticleTypes.SOUL;
            default -> ParticleTypes.SOUL_FIRE_FLAME;
        };
        SoundEvent sound = switch (k) {
            case GateBossRules.BOMB -> SoundEvents.GENERIC_EXPLODE.value();
            case GateBossRules.STORM -> SoundEvents.LIGHTNING_BOLT_THUNDER;
            case GateBossRules.WINGED -> SoundEvents.PHANTOM_SWOOP;
            case GateBossRules.SOUL -> SoundEvents.SCULK_SHRIEKER_SHRIEK;
            case GateBossRules.ARMS -> SoundEvents.PLAYER_ATTACK_SWEEP;
            case GateBossRules.FROST -> SoundEvents.GLASS_BREAK;
            case GateBossRules.THORN -> SoundEvents.SWEET_BERRY_BUSH_BREAK;
            case GateBossRules.PLAGUE -> SoundEvents.BREWING_STAND_BREW;
            case GateBossRules.NECRO -> SoundEvents.SKELETON_AMBIENT;
            default -> SoundEvents.WITHER_SHOOT;
        };
        double y = markY + .4;
        for (Mark m : marks) {
            switch (c.shape()) {
                case CIRCLE -> level.sendParticles(burst, m.x(), y, m.z(), k == GateBossRules.BOMB ? 3 : 14, c.a() * .4, .3, c.a() * .4, .02);
                case RING -> {
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8, r = (c.a() + c.b()) / 2;
                        level.sendParticles(burst, m.x() + Math.cos(a) * r, y, m.z() + Math.sin(a) * r, 2, .4, .3, .4, .02);
                    }
                }
                case LINE -> {
                    for (double t = 1; t <= c.a(); t += 2)
                        level.sendParticles(burst, m.x() + Math.cos(m.yaw()) * t, y, m.z() + Math.sin(m.yaw()) * t, 2, .3, .3, .3, .02);
                }
                case SECTORS -> {
                    for (int s = 0; s < 8; s++) {
                        if ((m.sectors() & 1 << s) == 0) continue;
                        for (double r = 2; r <= sectorReach(); r += 2.5)
                            level.sendParticles(burst, m.x() + Math.cos(s * Math.PI / 4) * r, y, m.z() + Math.sin(s * Math.PI / 4) * r, 1, .5, .2, .5, 0);
                    }
                }
            }
        }
        level.playSound(null, blockPosition(), sound, SoundSource.HOSTILE, 1.2f, k == GateBossRules.KING ? .6f : 1f);
    }

    // ---- being hurt ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)) return false;
        if (source.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
            var school = PlayerStore.INSTANCE.magic(p).school;
            if (school != null && GateBossRules.devilSlayer(school.id)) amount *= (float) GateBossRules.DEVIL_SLAYER_BONUS;
        }
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount /= (float) toughness;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isRemoved() && !dead) GateBosses.defeated(this);
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bar != null) bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }
}
