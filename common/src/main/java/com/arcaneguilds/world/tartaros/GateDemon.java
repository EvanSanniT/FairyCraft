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
 * Every few Curses it calls its signature, a great attack in one or more beats that has to be dodged, and through the
 * fight it calls {@link CubeGuard soldiers}. It is never saved ({@link GateBosses} puts one back when someone walks into its arena) and drops nothing; the
 * reward is XP and a seal, paid by {@link GateBosses#defeated}. The client draws it with the effects pass (TeacherFx).
 */
public class GateDemon extends PathfinderMob implements Enemy, com.arcaneguilds.magic.Casting.LastMoment {
    @Override public boolean hitsWithin(ServerPlayer p, int ticks) {
        return casting != null && landIn <= ticks;
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GateDemon.class, EntityDataSerializers.INT);
    /** Bits for the client's pose: 1 marking a Curse, 2 enraged, 4 charging Memento Mori, 8 the Cube awake (Alegria). */
    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(GateDemon.class, EntityDataSerializers.BYTE);
    /** Entity ids of the players held in Alegria's walls, comma-separated, so the client can draw the walls. */
    private static final EntityDataAccessor<String> TRAPPED = SynchedEntityData.defineId(GateDemon.class, EntityDataSerializers.STRING);

    /** Demons the client can see, so the effects pass knows it has something to draw. */
    public static final Set<GateDemon> CLIENT = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** A mark on the floor: a centre, an aim (lines) and a sector mask (sectors). */
    record Mark(double x, double z, double yaw, int sectors) {}

    /** A player held in Alegria's walls: where, ticks left, and how long an ally has been pulling. */
    private static final class Trap {
        final UUID id;
        final double x, y, z;
        int left = GateBossRules.TRAP_TICKS, pulled;

        Trap(ServerPlayer p) {
            id = p.getUUID();
            x = p.getX();
            y = p.getY();
            z = p.getZ();
        }
    }

    private BlockPos home = BlockPos.ZERO;
    private ServerBossEvent bar;
    private final Set<UUID> fighters = new HashSet<>();
    private int nextCurse = 40, curseIndex, emptyTicks;
    private Curse casting;
    private final List<Mark> marks = new ArrayList<>();
    private int landIn;
    private double markY;
    private double toughness = 1;
    /** The finale (the King only): the highest phase announced, Curses since the last finale Curse, finale Curses cast. */
    private int opened, since, specials;
    private final List<Trap> traps = new ArrayList<>();
    /** The signature being cast: the beats still to come, the last beat's sectors or angle, and how many were cast. */
    private final java.util.ArrayDeque<Curse> beats = new java.util.ArrayDeque<>();
    private boolean great;
    private int lastSectors, sinceGreat, greats;
    private double lastTurn = Double.NaN;
    /** Its soldiers, and the Captain that wards it. */
    private final List<CubeGuard> guards = new ArrayList<>();
    private CubeGuard captain;
    private int nextWave = GuardRules.FIRST_WAVE, captains;
    private boolean alone;
    private final RaidBlows blows = new RaidBlows();
    /** Share of its health lost lately, for {@link GateBossRules#lasts}. */
    private double recent, paceHealth = 1;
    private long paceAt;
    private String trappedKey = "";
    private int[] trappedIds = new int[0];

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
        b.define(TRAPPED, "");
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

    /** The King gathers Memento Mori (client pose). */
    public boolean chargingMemento() {
        return (entityData.get(POSE) & 4) != 0;
    }

    /** Alegria has woken the Cube (client pose). */
    public boolean plutogrim() {
        return (entityData.get(POSE) & 8) != 0;
    }

    /** Entity ids of the players held in Alegria's walls (client side, for the walls). */
    public int[] trappedIds() {
        String s = entityData.get(TRAPPED);
        if (!s.equals(trappedKey)) {
            trappedKey = s;
            trappedIds = s.isEmpty() ? new int[0] : java.util.Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray();
        }
        return trappedIds;
    }

    private byte pose(boolean marking) {
        int b = (marking ? 1 : 0) | (enraged() ? 2 : 0) | (casting == GateBossRules.MEMENTO_MORI ? 4 : 0) | (opened > 0 ? 8 : 0);
        return (byte) b;
    }

    /** Sets the kind, the arena's centre, and health for this many players. */
    void setup(int kind, BlockPos home, int players) {
        entityData.set(KIND, kind);
        this.home = home;
        double h = GateBossRules.health(kind, players) * dial();
        // the game caps health at 1024: past that, the demon keeps its share of health and takes a share of each blow
        toughness = Math.max(1, h / GateBossRules.HEALTH_CAP);
        com.arcaneguilds.quest.StoryFights.showTough(this, toughness);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(h / toughness);
        setHealth((float) (h / toughness));
        int colour = GateBossRules.COLOURS[kind];
        setCustomName(Component.literal(GateBossRules.title(kind)).withStyle(s -> s.withColor(colour)));
        setCustomNameVisible(true);
        bar = new com.arcaneguilds.quest.OverheadBar(this, Component.literal(GateBossRules.title(kind)).withStyle(s -> s.withColor(colour)),
                kind == GateBossRules.KING ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.NOTCHED_10);
        bar.setDarkenScreen(kind == GateBossRules.KING);
    }

    /** The staff's health dial, 1 for the rules' own numbers. */
    double dial() {
        return level() instanceof ServerLevel level ? Tartaros.Data.get(level.getServer()).bossHealth / 100.0 : 1;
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
        if (!traps.isEmpty()) holdTraps(level, arena);
        if (!arena.isEmpty()) musterGuards(level, arena);
        if (casting != null) {                                    // a Curse in flight lands even if everyone ran
            entityData.set(POSE, pose(true));
            if (!arena.isEmpty()) {
                getLookControl().setLookAt(nearest(arena), 30, 30);
                move(nearest(arena));
            }
            if (landIn % 3 == 0 || landIn < 10) drawMarks(level, landIn < 10);
            if ((great || casting == GateBossRules.MEMENTO_MORI) && landIn <= 40 && landIn % 10 == 0)      // a bell counts it down
                level.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 2.5f, 2f - landIn / 40f);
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
        entityData.set(POSE, pose(false));
        if (--nextCurse > 0) return;
        var list = GateBossRules.curses(kind());
        Curse finale = kind() == GateBossRules.KING
                ? GateBossRules.special(GateBossRules.phase(getHealth(), getMaxHealth()), opened, since, specials) : null;
        if (finale != null) {
            castFinale(level, finale, arena, target.position());
            return;
        }
        if (traps.isEmpty() && GateBossRules.signatureDue(sinceGreat, greats, enraged)) {
            castSignature(level, arena);
            return;
        }
        since++;
        sinceGreat++;
        great = false;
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
        beats.clear();
        great = false;
        casting = list.get(Math.floorMod(index, list.size()));
        landIn = GateBossRules.windup(casting, enraged());
        // with nobody in the arena (a staff preview), it aims at the gate in the south wall
        Vec3 aim = arena.isEmpty() ? Vec3.atBottomCenterOf(home).add(0, 0, 4) : nearest(arena).position();
        List<Vec3> spots = arena.isEmpty() ? List.of(aim, aim.add(-3.5, 0, -2), aim.add(3, 0, -5)) : spots(arena);
        placeMarks(level, spots, aim);
        return landIn;
    }

    /** Casts Alegria or Memento Mori now; the first time a phase's Curse comes, the whole Crown is told its name. */
    private void castFinale(ServerLevel level, Curse c, List<ServerPlayer> arena, Vec3 aim) {
        int phase = c == GateBossRules.MEMENTO_MORI ? 2 : 1;
        boolean first = phase > opened;
        opened = Math.max(opened, phase);
        since = 0;
        specials++;
        beats.clear();
        great = false;
        casting = c;
        landIn = GateBossRules.windup(c, enraged());
        placeMarks(level, spots(arena), aim);
        entityData.set(POSE, pose(true));
        level.playSound(null, blockPosition(), c == GateBossRules.ALEGRIA ? SoundEvents.WARDEN_ROAR : SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 2f, c == GateBossRules.ALEGRIA ? .6f : .5f);
        for (ServerPlayer p : arena) {
            if (first && c == GateBossRules.ALEGRIA)
                GateBosses.title(p, "ALEGRIA", "The Cube wakes. Step out of the red, or its walls take you");
            else if (first)
                GateBosses.title(p, "MEMENTO MORI", "Reach the light before it falls");
            p.displayClientMessage(Component.literal(GateBossRules.title(kind()) + ": " + c.name()
                    + (c == GateBossRules.MEMENTO_MORI ? " — reach the light!" : " — step out of the red!"))
                    .withStyle(s -> s.withColor(c == GateBossRules.MEMENTO_MORI ? 0xFFE9A8 : 0xD2152B)), true);
        }
    }

    /** Staff and tests: the King casts its finale Curse now (Alegria, or Memento Mori). Returns its warning ticks. */
    public int castFinaleNow(boolean memento) {
        if (!(level() instanceof ServerLevel level) || kind() != GateBossRules.KING) return 0;
        List<ServerPlayer> arena = GateBosses.arena(level, kind(), home);
        Vec3 aim = arena.isEmpty() ? Vec3.atBottomCenterOf(home).add(0, 0, 6) : nearest(arena).position();
        castFinale(level, memento ? GateBossRules.MEMENTO_MORI : GateBossRules.ALEGRIA, arena, aim);
        return landIn;
    }

    // ---- the signature ----

    /** Takes the arena's middle and calls its signature: everyone is told its name and where to stand. */
    private void castSignature(ServerLevel level, List<ServerPlayer> arena) {
        var signature = GateBossRules.signature(kind());
        sinceGreat = 0;
        greats++;
        great = true;
        lastSectors = 0;
        lastTurn = Double.NaN;
        getNavigation().stop();
        Vec3 middle = Vec3.atBottomCenterOf(home);
        if (position().distanceToSqr(middle) > 1) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 20, .5, 1, .5, .02);
            teleportTo(middle.x, middle.y, middle.z);
        }
        setGlowingTag(true);
        beats.clear();
        beats.addAll(signature.beats());
        nextBeat(level, arena);
        level.playSound(null, blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2f, kind() == GateBossRules.KING ? .6f : .9f);
        for (ServerPlayer p : arena) GateBosses.title(p, signature.name().toUpperCase(java.util.Locale.ROOT), signature.hint());
    }

    /** Marks the next beat of the signature round the arena's middle. */
    private void nextBeat(ServerLevel level, List<ServerPlayer> arena) {
        casting = beats.poll();
        landIn = casting.windup();
        marks.clear();
        markY = floorY();
        double cx = home.getX() + .5, cz = home.getZ() + .5;
        switch (casting.shape()) {
            case HAVENS -> {
                for (double[] h : GateBossRules.havenSpots(random.nextLong(), GateBossRules.signatureHavens(casting, arena.size()),
                        GateBossRules.CHAMBER_HAVEN_NEAR, GateBossRules.CHAMBER_HAVEN_FAR))
                    marks.add(new Mark(cx + h[0], cz + h[1], 0, 0));
            }
            case SECTORS -> {
                lastSectors = lastSectors != 0 ? ~lastSectors & 255 : GateBossRules.signatureSectors(random.nextLong(), casting.count());
                marks.add(new Mark(cx, cz, 0, lastSectors));
            }
            case LINE -> {
                lastTurn = Double.isNaN(lastTurn) ? random.nextDouble() * Math.PI : lastTurn + Math.PI / 4;
                for (int i = 0; i < casting.count(); i++)
                    marks.add(new Mark(cx, cz, lastTurn + i * Math.PI * 2 / casting.count(), 0));
            }
            default -> marks.add(new Mark(cx, cz, 0, 0));
        }
        entityData.set(POSE, pose(true));
        drawMarks(level, false);
        for (ServerPlayer p : arena)
            p.displayClientMessage(Component.literal(GateBossRules.title(kind()) + ": " + casting.name()).withStyle(s -> s.withColor(0xFF4A3A)), true);
    }

    /** Staff and tests: calls the signature now. Returns the first beat's warning ticks. */
    public int castSignatureNow() {
        if (!(level() instanceof ServerLevel level)) return 0;
        castSignature(level, GateBosses.arena(level, kind(), home));
        return landIn;
    }

    /** The floor players stand on: a step below a keeper's dais, the roof itself on the Crown. */
    private double floorY() {
        return kind() == GateBossRules.KING ? home.getY() : home.getY() - 1;
    }

    // ---- its soldiers ----

    /** Tests: no soldiers come. */
    public void fightAlone() {
        alone = true;
    }

    public List<CubeGuard> guards() {
        return List.copyOf(guards);
    }

    /** While its Captain stands, a demon takes only a share of each blow. */
    public boolean warded() {
        return captain != null && captain.isAlive() && !captain.isRemoved();
    }

    /** Calls a wave when one is due, and its Captain at two points in its health. */
    private void musterGuards(ServerLevel level, List<ServerPlayer> arena) {
        guards.removeIf(g -> g.isRemoved() || !g.isAlive());
        if (captain != null && !warded()) {
            captain = null;
            level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5f, .6f);
            for (ServerPlayer p : arena)
                p.displayClientMessage(Component.literal("The ward breaks! Strike the " + GateBossRules.title(kind()) + " now.")
                        .withStyle(s -> s.withColor(0xFFE9A8)), true);
        }
        if (alone) return;
        if (captain == null && GuardRules.captainDue(captains, getHealth() / getMaxHealth())) {
            captains++;
            callGuards(level, arena, true);
        } else if (--nextWave <= 0) callGuards(level, arena, false);
    }

    /** Calls a wave now; with a Captain, the demon is warded until they fall. */
    public void callGuards(ServerLevel level, List<ServerPlayer> arena, boolean withCaptain) {
        nextWave = GuardRules.WAVE_EVERY;
        int players = Math.max(1, arena.size());
        double life = 0;
        for (ServerPlayer p : arena)
            life += p.getMaxHealth() * com.arcaneguilds.magic.progress.Stats.healthScale(PlayerStore.INSTANCE.magic(p));
        life = arena.isEmpty() ? 20 : life / players;
        int n = Math.min(GuardRules.wave(players), GuardRules.most(players) - guards.size());
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = withCaptain ? -1 : 0; i < n; i++) {
            var g = com.arcaneguilds.core.registry.ModRegistry.CUBE_GUARD.get().create(level);
            if (g == null) continue;
            g.muster(this, i < 0, players, life);
            if (!place(level, g, turn + (i + 1) * Math.PI * 2 / (n + 1))) continue;
            level.addFreshEntity(g);
            guards.add(g);
            if (i < 0) captain = g;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, g.getX(), g.getY() + .8, g.getZ(), 14, .3, .7, .3, .03);
        }
        level.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.4f, .7f);
        var troop = GuardRules.troop(kind());
        for (ServerPlayer p : arena) {
            if (withCaptain) GateBosses.title(p, "WARDED", "Bring down the " + troop.captain() + " to break the ward");
            else p.displayClientMessage(Component.literal("The " + GateBossRules.title(kind()) + " calls its soldiers!")
                    .withStyle(s -> s.withColor(GateBossRules.COLOURS[kind()])), true);
        }
    }

    /** Sets a soldier down near the arena's rim, where there is room for it. */
    private boolean place(ServerLevel level, CubeGuard g, double angle) {
        double far = kind() == GateBossRules.KING ? 13 : 5.2;
        for (int t = 0; t < 12; t++) {
            double a = angle + t * .55, r = far - t * .15;
            double x = home.getX() + .5 + Math.cos(a) * r, z = home.getZ() + .5 + Math.sin(a) * r;
            for (int up = 0; up < 2; up++) {
                g.moveTo(x, floorY() + up, z, (float) Math.toDegrees(a) + 90, 0);
                if (level.noCollision(g)) return true;
            }
        }
        g.moveTo(home.getX() + .5, home.getY(), home.getZ() + .5, 0, 0);
        return g.captain();
    }

    // ---- Alegria's walls ----

    /** Whether a player is held in Alegria's walls. */
    public boolean trapped(UUID id) {
        for (Trap t : traps) if (t.id.equals(id)) return true;
        return false;
    }

    /** Lets a player out of the walls (the timer, an ally, and later the Spirit King's pact). */
    public boolean free(ServerPlayer p) {
        boolean out = traps.removeIf(t -> t.id.equals(p.getUUID()));
        if (out) {
            p.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            p.displayClientMessage(Component.literal("The walls let you go.").withStyle(s -> s.withColor(0xFFE9A8)), true);
            if (p.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 30, .6, .8, .6, .02);
                level.playSound(null, p.blockPosition(), SoundEvents.SCULK_BLOCK_BREAK, SoundSource.HOSTILE, 1.2f, .7f);
            }
            syncTrapped();
        }
        return out;
    }

    private void trap(ServerPlayer p) {
        if (trapped(p.getUUID())) return;
        Trap t = new Trap(p);
        traps.add(t);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.displayClientMessage(Component.literal("The walls close round you! Crouch beside a friend to pull them out.")
                .withStyle(s -> s.withColor(0xD2152B)), true);
        syncTrapped();
    }

    /** Holds each trapped player in place and drains them; a crouching ally beside them pulls them out. */
    private void holdTraps(ServerLevel level, List<ServerPlayer> arena) {
        var source = GateBosses.curse(level, this);
        for (Trap t : List.copyOf(traps)) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(t.id);
            if (p == null || !p.isAlive() || p.level() != level || !arena.contains(p)) {   // gone, dead or carried off
                traps.remove(t);
                syncTrapped();
                continue;
            }
            if (--t.left <= 0) {
                free(p);
                continue;
            }
            boolean pulling = false;
            for (ServerPlayer ally : arena)
                if (ally != p && ally.isShiftKeyDown() && !trapped(ally.getUUID())
                        && ally.distanceToSqr(t.x, t.y, t.z) <= GateBossRules.FREE_REACH * GateBossRules.FREE_REACH) pulling = true;
            if (pulling && ++t.pulled >= GateBossRules.FREE_TICKS) {
                free(p);
                continue;
            }
            if (p.distanceToSqr(t.x, t.y, t.z) > .09) p.teleportTo(t.x, t.y, t.z);
            p.setDeltaMovement(Vec3.ZERO);
            if (t.left % 10 == 0)
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 15, 6, false, false));
            if (t.left % GateBossRules.DRAIN_EVERY == 0) {
                p.invulnerableTime = 0;
                p.hurt(source, GateBossRules.drain(p.getMaxHealth()));
            }
            if (t.left % 5 == 0) {
                level.sendParticles(dust(false), t.x, t.y + 1, t.z, 6, .55, .8, .55, 0);
                if (pulling) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, t.x, t.y + 1.2, t.z, 3, .4, .5, .4, 0);
            }
        }
    }

    private void syncTrapped() {
        StringBuilder b = new StringBuilder();
        if (level() instanceof ServerLevel level)
            for (Trap t : traps) {
                var p = level.getServer().getPlayerList().getPlayer(t.id);
                if (p != null) b.append(b.length() > 0 ? "," : "").append(p.getId());
            }
        entityData.set(TRAPPED, b.toString());
    }

    private void freeAll() {
        if (!(level() instanceof ServerLevel level)) return;
        for (Trap t : List.copyOf(traps)) {
            var p = level.getServer().getPlayerList().getPlayer(t.id);
            if (p != null) free(p);
        }
        traps.clear();
        syncTrapped();
    }

    /** Where the current Curse's marks are centred (for a haven, its middle), on the floor (tests, staff). */
    public List<Vec3> markCentres() {
        List<Vec3> out = new ArrayList<>();
        for (Mark m : marks) out.add(new Vec3(m.x(), markY, m.z()));
        return out;
    }

    /** The Curse being marked, or null. */
    public Curse casting() {
        return casting;
    }

    private void syncBar(List<ServerPlayer> arena) {
        if (bar == null) return;
        bar.setProgress(Math.clamp(getHealth() / getMaxHealth(), 0f, 1f));
        boolean warded = warded();
        if (warded != (bar.getOverlay() == BossEvent.BossBarOverlay.PROGRESS)) {      // a smooth white bar while it is warded
            bar.setOverlay(warded ? BossEvent.BossBarOverlay.PROGRESS : BossEvent.BossBarOverlay.NOTCHED_10);
            bar.setColor(warded ? BossEvent.BossBarColor.WHITE : kind() == GateBossRules.KING ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
            bar.setName(warded ? Component.literal(GateBossRules.title(kind()) + " (warded by the " + GuardRules.troop(kind()).captain() + ")")
                    .withStyle(s -> s.withColor(0xD8D8E8)) : getCustomName());
        }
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
        markY = floorY();
        Curse c = casting;
        double aim = Math.atan2(target.z - getZ(), target.x - getX());
        if (c == GateBossRules.ALEGRIA) {                       // a circle under each player it reaches for
            List<Vec3> pool = new ArrayList<>(arena);
            java.util.Collections.shuffle(pool, new java.util.Random(random.nextLong()));
            int n = Math.min(pool.size(), GateBossRules.trapCount(pool.size()));
            for (int i = 0; i < n; i++) marks.add(new Mark(pool.get(i).x, pool.get(i).z, 0, 0));
            if (marks.isEmpty()) marks.add(new Mark(target.x, target.z, 0, 0));
            drawMarks(level, false);
            return;
        }
        switch (c.shape()) {
            case HAVENS -> {                                      // the only safe ground: circles round the Crown
                int n = GateBossRules.havens(arena.size());
                for (double[] h : GateBossRules.havenSpots(random.nextLong(), n))
                    marks.add(new Mark(home.getX() + .5 + h[0], home.getZ() + .5 + h[1], 0, 0));
            }
            case RING -> marks.add(new Mark(getX(), getZ(), 0, 0));
            case SECTORS -> {                                     // always the target's own sector, so standing still loses
                int mine = 1 << GateBossRules.sector(target.x - getX(), target.z - getZ());
                marks.add(new Mark(getX(), getZ(), 0, GateBossRules.sectors(random.nextLong(), c.count()) | mine));
            }
            case LINE -> {
                int n = Math.max(1, c.count());
                if (n == 1) {                                         // a single line runs at up to three of the party
                    marks.add(new Mark(getX(), getZ(), aim, 0));
                    for (Vec3 p : arena) {
                        if (marks.size() >= 3) break;
                        if (p.distanceToSqr(target) > 4) marks.add(new Mark(getX(), getZ(), Math.atan2(p.z - getZ(), p.x - getX()), 0));
                    }
                    break;
                }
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
                    for (int i = 0; i < GateBossRules.circles(c, arena.size()); i++) {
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

    /** A signature strikes the whole floor, so nobody waits it out down the hall. */
    private boolean inSectors(double dx, double dz, int mask) {
        double d = dx * dx + dz * dz;
        return (great || d <= sectorReach() * sectorReach()) && d > .64 && (mask & 1 << GateBossRules.sector(dx, dz)) != 0;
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
        if (c == GateBossRules.ALEGRIA) d = new DustParticleOptions(new Vector3f(.55f, .02f, .08f), bright ? 2.6f : 2.2f);
        if (c.shape() == Shape.HAVENS) {                          // light where it is safe, a red rim round the rest
            var light = new DustParticleOptions(new Vector3f(1f, .93f, .62f), 2.2f);
            for (Mark m : marks) {
                outline(level, light, m.x(), m.z(), c.a());
                outline(level, light, m.x(), m.z(), c.a() * .55);
                if (landIn % 6 == 0) for (int up = 0; up < 6; up++)
                    level.sendParticles(ParticleTypes.END_ROD, m.x(), markY + .5 + up * 1.2, m.z(), 1, .05, .2, .05, 0);
            }
            if (kind() == GateBossRules.KING) outline(level, d, home.getX() + .5, home.getZ() + .5, GateBossRules.CROWN_RADIUS - .5);
            scatter(level, d, 24);
            return;
        }
        if (great) scatter(level, new DustParticleOptions(new Vector3f(1f, .15f, .1f), 2.2f), 36);
        for (Mark m : marks) {
            switch (c.shape()) {
                case CIRCLE -> outline(level, d, m.x(), m.z(), c.a());
                case HAVENS -> {
                }
                case RING -> {
                    outline(level, d, m.x(), m.z(), c.a());
                    if (c.b() < GateBossRules.EVERYWHERE) outline(level, d, m.x(), m.z(), c.b());
                }
                case LINE -> {
                    double ux = Math.cos(m.yaw()), uz = Math.sin(m.yaw());
                    for (double t = 0; t <= Math.min(c.a(), sectorReach()); t += .6) {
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

    /** Red across the ground that is about to be struck. */
    private void scatter(ServerLevel level, ParticleOptions d, int n) {
        double reach = sectorReach() - 1;
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 1.5 + random.nextDouble() * (reach - 1.5);
            double x = home.getX() + .5 + Math.cos(a) * r, z = home.getZ() + .5 + Math.sin(a) * r;
            if (inMarks(x, z)) dot(level, d, x, z);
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
        if (c.shape() == Shape.HAVENS) {                         // everywhere on the Crown but the havens
            for (Mark m : marks) if (GateBossRules.inCircle(x - m.x(), z - m.z(), c.a())) return false;
            if (kind() != GateBossRules.KING) return true;
            double dx = x - home.getX() - .5, dz = z - home.getZ() - .5;
            return dx * dx + dz * dz <= (GateBossRules.CROWN_RADIUS + 1) * (GateBossRules.CROWN_RADIUS + 1);
        }
        for (Mark m : marks) {
            double dx = x - m.x(), dz = z - m.z();
            boolean in = switch (c.shape()) {
                case CIRCLE -> GateBossRules.inCircle(dx, dz, c.a());
                case RING -> GateBossRules.inRing(dx, dz, c.a(), c.b());
                case LINE -> GateBossRules.inLine(dx, dz, m.yaw(), c.a(), c.b());
                case SECTORS -> inSectors(dx, dz, m.sectors());
                case HAVENS -> false;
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
        int fed = 0;
        for (ServerPlayer p : arena) {
            // a mark reaches up through the air above it, so flying over one is no way out
            if (p.getY() < markY - 3.2 || p.getY() > markY + 12 || !inMarks(p.getX(), p.getZ())) continue;
            float dmg = GateBossRules.damage(c, p.getMaxHealth());
            if (c == GateBossRules.ALEGRIA && trapped(p.getUUID())) continue;
            p.invulnerableTime = 0;
            boolean hit = p.hurt(source, dmg);
            if (c == GateBossRules.ALEGRIA && p.isAlive()) trap(p);           // the walls close even if the blow was spared
            if (hit) {
                fed++;
                afflict(p, k);
                if (c == GateBossRules.MEMENTO_MORI) {
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 80, 0));
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 0));
                }
            }
        }
        if (k == GateBossRules.SOUL && fed > 0) heal(getMaxHealth() * fed * (great ? .03f : .01f));      // the Soul-Eater feeds on whoever it hits
        landFx(level, c);
        if (c == GateBossRules.MEMENTO_MORI)
            for (ServerPlayer p : arena) if (!inMarks(p.getX(), p.getZ()))
                p.displayClientMessage(Component.literal("The light held. You are still here.").withStyle(s -> s.withColor(0xFFE9A8)), true);
        if (great && !beats.isEmpty()) {
            nextBeat(level, arena);
            return;
        }
        if (great) setGlowingTag(false);
        great = false;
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
        if (c == GateBossRules.MEMENTO_MORI) {                    // the Crown is unmade, all but the light
            double cx = home.getX() + .5, cz = home.getZ() + .5;
            for (int i = 0; i < 48; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 1.5 + random.nextDouble() * (GateBossRules.CROWN_RADIUS - 2);
                double x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r;
                if (!inMarks(x, z)) continue;
                level.sendParticles(i % 3 == 0 ? ParticleTypes.SCULK_SOUL : ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 4, .6, 1.2, .6, .04);
            }
            for (Mark m : marks) level.sendParticles(ParticleTypes.END_ROD, m.x(), y + 1, m.z(), 20, c.a() * .4, 1, c.a() * .4, .02);
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3f, .5f);
            level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2f, .5f);
            return;
        }
        if (c == GateBossRules.ALEGRIA) {
            for (Mark m : marks) level.sendParticles(ParticleTypes.CRIMSON_SPORE, m.x(), y + .8, m.z(), 40, c.a() * .5, 1, c.a() * .5, .02);
            level.playSound(null, blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 2f, .6f);
            return;
        }
        for (Mark m : marks) {
            switch (c.shape()) {
                case CIRCLE -> level.sendParticles(burst, m.x(), y, m.z(), k == GateBossRules.BOMB ? 3 : 14, c.a() * .4, .3, c.a() * .4, .02);
                case RING -> {
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8, r = (c.a() + Math.min(c.b(), sectorReach())) / 2;
                        level.sendParticles(burst, m.x() + Math.cos(a) * r, y, m.z() + Math.sin(a) * r, 2, .4, .3, .4, .02);
                    }
                }
                case LINE -> {
                    for (double t = 1; t <= Math.min(c.a(), sectorReach()); t += 2)
                        level.sendParticles(burst, m.x() + Math.cos(m.yaw()) * t, y, m.z() + Math.sin(m.yaw()) * t, 2, .3, .3, .3, .02);
                }
                case HAVENS -> level.sendParticles(ParticleTypes.END_ROD, m.x(), y + 1, m.z(), 12, c.a() * .4, 1, c.a() * .4, .02);
                case SECTORS -> {
                    for (int s = 0; s < 8; s++) {
                        if ((m.sectors() & 1 << s) == 0) continue;
                        for (double r = 2; r <= sectorReach(); r += 2.5)
                            level.sendParticles(burst, m.x() + Math.cos(s * Math.PI / 4) * r, y, m.z() + Math.sin(s * Math.PI / 4) * r, 1, .5, .2, .5, 0);
                    }
                }
            }
        }
        if (great) {
            for (int i = 0; i < 40; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 1.5 + random.nextDouble() * (sectorReach() - 2);
                double x = home.getX() + .5 + Math.cos(a) * r, z = home.getZ() + .5 + Math.sin(a) * r;
                if (inMarks(x, z)) level.sendParticles(burst, x, y, z, 2, .4, .8, .4, .03);
            }
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2f, .7f);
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
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        blows.open(this, source);
        if (warded()) amount *= (float) GuardRules.WARDED_TAKES;
        return super.hurt(source, braced(amount));
    }

    /** What a blow takes from its shown health: the faster it has been losing health, the less each blow counts. */
    private float braced(float amount) {
        final double window = 80;
        double now = getHealth() / getMaxHealth();
        recent = recent * Math.exp((paceAt - level().getGameTime()) / window) + Math.max(0, paceHealth - now);
        paceHealth = now;
        paceAt = level().getGameTime();
        return (float) (getMaxHealth() * com.arcaneguilds.quest.StoryFights.braced(amount / fullHealth(), recent,
                window / 20 / GateBossRules.lasts(kind())));
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isRemoved() && !dead) {
            freeAll();
            GateBosses.defeated(this);
        }
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bar != null) bar.removeAllPlayers();
        if (!level().isClientSide) {
            freeAll();
            for (CubeGuard g : guards) if (!g.isRemoved()) g.crumble();
            guards.clear();
        }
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
