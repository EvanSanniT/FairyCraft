package com.arcaneguilds.magic;

import dev.architectury.networking.NetworkManager;

import com.arcaneguilds.core.platform.PlayerStore;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

import java.util.*;

import static com.arcaneguilds.magic.CastTargets.*;

/** Cast controller: keys, cost, cooldown, items and forms, then each move's server shape. */
public final class Casting {
    private Casting() {}

    private record Tell(Move move, long start, int revision, LivingEntity target, Vec3 floor) {}

    private static final class Form {
        final Move move;
        final long until;
        boolean spent;

        Form(Move move, long until) {
            this.move = move;
            this.until = until;
        }
    }

    /** A solid magic wall: Ice-Make: Shield's floating ice, or Iron Rock Wall's stone (step 1.3). */
    private static final class Guard {
        final ServerPlayer owner;
        final Move move;
        final Vec3 center, normal;
        final double radius, halfHeight;
        final long until;
        /** The solid columns players and mobs bump into. */
        final List<IceWallPart> parts;
        int hits = 2;

        Guard(ServerPlayer owner, Move move, Vec3 center, Vec3 normal, double radius, double halfHeight, long until,
              List<IceWallPart> parts) {
            this.owner = owner;
            this.move = move;
            this.center = center;
            this.normal = normal;
            this.radius = radius;
            this.halfHeight = halfHeight;
            this.until = until;
            this.parts = parts;
        }

        /** Whether a point on the wall's plane (offsets from the centre) is inside the drawn wall. */
        boolean covers(double horizontal, double vertical) {
            return Math.abs(horizontal) <= radius && Math.abs(vertical) <= halfHeight;
        }
    }

    /** Timed damage-over-time hold (Water Lock every 20 t, Dark Écriture: Pain every 15 t). */
    private static final class Hold {
        final Move move;
        final LivingEntity target;
        final int interval;
        final long until;
        long next;

        Hold(Move move, LivingEntity target, int interval, long next, long until) {
            this.move = move;
            this.target = target;
            this.interval = interval;
            this.next = next;
            this.until = until;
        }
    }

    /** A fast-moving bolt or lane wave that crosses the battlefield tick-by-tick and can clash mid-air. */
    private static final class SpellShot {
        final Move move;
        final ServerPlayer owner;
        final long stamp;
        final Vec3 origin, direction;
        final double speed, width, maxDistance;
        final LivingEntity target;
        final int homingDuration;
        final boolean pierce, domeOnEnd;
        final int maxTargets;
        final Set<LivingEntity> struck;
        final Map<LivingEntity, Integer> castHits;
        Vec3 pos;
        double traveled;
        int age;
        float damage;

        SpellShot(Move move, ServerPlayer owner, long stamp, Vec3 origin, Vec3 direction, double speed,
                  double width, double maxDistance, LivingEntity target, int homingDuration, boolean pierce,
                  boolean domeOnEnd, int maxTargets, float damage, Map<LivingEntity, Integer> castHits) {
            this.move = move;
            this.owner = owner;
            this.stamp = stamp;
            this.origin = origin;
            this.pos = origin;
            this.direction = direction;
            this.speed = speed;
            this.width = width;
            this.maxDistance = maxDistance;
            this.target = target;
            this.homingDuration = homingDuration;
            this.pierce = pierce;
            this.domeOnEnd = domeOnEnd;
            this.maxTargets = maxTargets;
            this.damage = damage;
            this.struck = Collections.newSetFromMap(new IdentityHashMap<>());
            this.castHits = castHits;
        }
    }

    /** Second pulse queued slightly after release (Storm Shred's follow-up wind crescent). */
    private record QueuedShot(Move move, Vec3 origin, Vec3 direction, float damage, long due) {}

    /**
     * Everything one mage has in flight (step 1.7): the wound-up cast, form, wall, aura, shots and
     * timed hits. One per player, keyed by UUID, so nothing hangs on to an old ServerPlayer after a
     * respawn, and {@link #clear} drops it all in one place on death, logout and dimension change.
     */
    private static final class CasterState {
        Tell pending;
        Form form;
        Guard guard;
        Aura aura;
        Long fizzled;
        List<Hold> holds;
        List<Delayed> delayed;
        List<Sweep> sweeps;
        List<Landing> landings;
        List<SpellShot> shots;
        List<QueuedShot> queued;

        boolean empty() {
            return pending == null && form == null && guard == null && aura == null
                    && fizzled == null && holds == null && delayed == null && sweeps == null
                    && landings == null && shots == null && queued == null;
        }
    }

    private static final Map<UUID, CasterState> casters = new HashMap<>();

    /** One field of every mage's {@link CasterState}, read and written like the per-player map it replaced. */
    private static final class Slot<V> {
        private final java.util.function.Function<CasterState, V> read;
        private final java.util.function.BiConsumer<CasterState, V> write;

        Slot(java.util.function.Function<CasterState, V> read, java.util.function.BiConsumer<CasterState, V> write) {
            this.read = read;
            this.write = write;
        }

        V get(ServerPlayer p) {
            var s = casters.get(p.getUUID());
            return s == null ? null : read.apply(s);
        }

        V put(ServerPlayer p, V value) {
            var s = casters.computeIfAbsent(p.getUUID(), k -> new CasterState());
            V old = read.apply(s);
            write.accept(s, value);
            return old;
        }

        V remove(ServerPlayer p) {
            var s = casters.get(p.getUUID());
            if (s == null) return null;
            V old = read.apply(s);
            write.accept(s, null);
            if (s.empty()) casters.remove(p.getUUID());
            return old;
        }

        V computeIfAbsent(ServerPlayer p, java.util.function.Function<? super ServerPlayer, ? extends V> make) {
            V v = get(p);
            if (v == null) {
                v = make.apply(p);
                put(p, v);
            }
            return v;
        }

        /** A snapshot of every mage's value, so callers may end walls while they walk it. */
        List<V> values() {
            var out = new ArrayList<V>();
            for (var s : casters.values()) {
                V v = read.apply(s);
                if (v != null) out.add(v);
            }
            return out;
        }

        boolean isEmpty() {
            for (var s : casters.values()) if (read.apply(s) != null) return false;
            return true;
        }
    }

    private static final Slot<List<Hold>> holds = new Slot<>(s -> s.holds, (s, v) -> s.holds = v);

    /** An area blast that lands a while after the cast, when its drawn warning ends (Thunder Palace). */
    private record Delayed(Move move, Vec3 at, double radius, float damage, long due) {}

    private static final Slot<List<Delayed>> delayed = new Slot<>(s -> s.delayed, (s, v) -> s.delayed = v);

    /** A timed self-buff that is not a transformation (Storm Mail's wind armor). */
    private record Aura(Move move, long until) {}

    private static final Slot<Aura> auras = new Slot<>(s -> s.aura, (s, v) -> s.aura = v);

    /** Step 1.3 & Step 1.4 timings, drawn by clients for the same ticks. */
    public static final int WATER_LOCK_TICKS = 60, NET_TICKS = 40, MAIL_TICKS = 100, PALACE_DELAY = 15,
            ROCK_WALL_TICKS = 120, PAIN_TICKS = 40, REFLECT_TICKS = 40, SCRIPT_GUARD_TICKS = 100,
            X_FORMATION_TICKS = 80, CAT_FORM_TICKS = 40, PENGUIN_FORM_TICKS = 16, PENGUIN_DELAY = 6,
            GRAVITY_TICKS = 40, CHARIOT_DELAY = 10;

    /** A strike that travels down its lane over a few ticks and hits each foe when it gets there, as drawn. */
    private record Sweep(Move move, Vec3 from, Vec3 to, double width, float damage, long start, int ticks,
                         Set<LivingEntity> struck) {}

    private static final Slot<List<Sweep>> sweeps = new Slot<>(s -> s.sweeps, (s, v) -> s.sweeps = v);

    /** A hit that lands a few ticks after the cast, when the drawn shot or combo arrives. */
    private record Landing(Move move, LivingEntity target, float damage, long at, boolean resetImmunity) {
        Landing(Move move, LivingEntity target, float damage, long at) {
            this(move, target, damage, at, false);
        }
    }

    private static final Slot<List<Landing>> landings = new Slot<>(s -> s.landings, (s, v) -> s.landings = v);

    /** Ethernano a transformation burns each second while it is held (Evan: like DBC forms burn Ki). */
    public static final float FORM_DRAIN = 4;
    /**
     * Ice-Make: Shield (Evan): made ice costs Ethernano only when cast (SHIELD_DRAIN 0), then
     * stands until its SHIELD_HIT_LIMIT-th blocked hit shatters it, or the caster casts anything
     * else or lets it go. Hits cost no extra Ethernano.
     */
    public static final float SHIELD_DRAIN = 0, SHIELD_HIT_COST = 0;
    public static final int SHIELD_HIT_LIMIT = 2;

    /** About 40 blocks/s (2 blocks per tick), so bolts and lanes can meet and clash mid-air. */
    public static final double SHOT_SPEED = 2.0;

    private static final Slot<Tell> pending = new Slot<>(s -> s.pending, (s, v) -> s.pending = v);
    private static final Slot<Form> forms = new Slot<>(s -> s.form, (s, v) -> s.form = v);
    private static final Slot<Guard> guards = new Slot<>(s -> s.guard, (s, v) -> s.guard = v);
    private static final Slot<List<SpellShot>> shots = new Slot<>(s -> s.shots, (s, v) -> s.shots = v);
    private static final Slot<List<QueuedShot>> queued = new Slot<>(s -> s.queued, (s, v) -> s.queued = v);

    private record Pin(Vec3 anchor, long until, boolean heavyGravity) {}

    private static final Map<LivingEntity, Pin> pins = new WeakHashMap<>();

    private static void pin(LivingEntity target, long until, boolean heavyGravity) {
        if (!target.isAlive()) return;
        pins.put(target, new Pin(target.position(), until, heavyGravity));
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    private static void hint(ServerPlayer p, String msg) {
        p.displayClientMessage(Component.literal(msg), true);
    }

    private static final Slot<Long> fizzled = new Slot<>(s -> s.fizzled, (s, v) -> s.fizzled = v);

    /** A cast that cannot start (no Ethernano, cooling down) visibly sputters out; at most twice a second. */
    private static void fizzle(ServerPlayer p, Move m) {
        long time = now(p);
        Long last = fizzled.get(p);
        if (last != null && time - last < 10) return;
        fizzled.put(p, time);
        Vec3 eye = p.getEyePosition();
        fx(p, m, "nomana", eye, eye.add(p.getLookAngle()), 20, 1);
    }

    /** Own and party/guild spells never clash against each other. */
    private static boolean sameSide(ServerPlayer a, ServerPlayer b) {
        return a == b || a.isAlliedTo(b) || GuildData.get(a.server).sameGuild(a.getUUID(), b.getUUID());
    }

    /** Who a cast can hurt; see {@link CastTargets#enemy}. */
    public static boolean enemy(ServerPlayer p, LivingEntity e) {
        return CastTargets.enemy(p, e);
    }

    /** Where a line from a to b stops: at a solid block, or at an ice wall raised by someone else. */
    private static Vec3 clip(ServerPlayer p, Vec3 a, Vec3 b) {
        Vec3 end =
                p.level()
                        .clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                        .getLocation();
        var wall = wallHit(p, a, end);
        return wall == null ? end : wall.at;
    }

    private record WallHit(Guard guard, Vec3 at) {}

    /** The first ice wall, not the caster's own, that the line from a to b runs into. */
    private static WallHit wallHit(ServerPlayer p, Vec3 a, Vec3 b) {
        WallHit best = null;
        double bestT = 2;
        for (Guard g : guards.values()) {
            if (g.owner == p || g.owner.level() != p.level()) continue;
            double t =
                    SpellGeometry.crossing(
                            a.subtract(g.center).dot(g.normal), b.subtract(g.center).dot(g.normal));
            if (t < 0 || t >= bestT) continue;
            Vec3 at = a.lerp(b, t), local = at.subtract(g.center);
            if (!g.covers(local.dot(new Vec3(-g.normal.z, 0, g.normal.x)), local.y))
                continue;
            bestT = t;
            best = new WallHit(g, at);
        }
        return best;
    }

    /**
     * The end of a spell's lane from a towards b. If an enemy's ice wall stops it, the wall takes
     * one hit (shown as a clash on the ice), as for an arrow.
     */
    private static Vec3 lane(ServerPlayer p, Vec3 a, Vec3 b) {
        Vec3 end =
                p.level()
                        .clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                        .getLocation();
        var wall = wallHit(p, a, end);
        if (wall == null) return end;
        clash(wall.guard, wall.at, p);
        return wall.at;
    }

    /** A blocked hit: clash effect, reflection on Dark Écriture: Reflection, hit limit on shields. */
    private static void clash(Guard g, Vec3 at, ServerPlayer spellAttacker) {
        fx(g.owner, g.move, "clash", at, at.add(g.normal), 1, 1);
        if (g.move == Move.IRON_ROCK_WALL || g.move == Move.SOLID_SCRIPT_GUARD) return;
        if (g.move == Move.DARK_ECRITURE_REFLECTION) {
            if (spellAttacker != null && enemy(g.owner, spellAttacker)) {
                fx(g.owner, g.move, "strike", at, body(spellAttacker), 8, 1);
                hit(g.owner, g.move, spellAttacker, 5);
            }
            if (--g.hits <= 0) endGuard(g.owner, g);
            return;
        }
        if (g.move == Move.X_FORMATION) {
            if (--g.hits <= 0) endGuard(g.owner, g);
            return;
        }
        boolean broken = SHIELD_HIT_LIMIT > 0 && --g.hits <= 0;
        if (broken || SHIELD_HIT_COST > 0 && !state(g.owner).drain(SHIELD_HIT_COST, now(g.owner))) {
            endGuard(g.owner, g);
            ModNetwork.sync(g.owner);
        }
    }

    private static Vec3 body(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    private static LivingEntity lock(ServerPlayer p, double range) {
        Vec3 a = p.getEyePosition(), b = clip(p, a, a.add(p.getLookAngle().scale(range)));
        return targets(p, a, b, 0.45).stream()
                .min(Comparator.comparingDouble(p::distanceToSqr))
                .orElse(null);
    }

    private static List<LivingEntity> targets(ServerPlayer p, Vec3 a, Vec3 b, double width) {
        return p.level()
                .getEntitiesOfClass(
                        LivingEntity.class,
                        new AABB(a, b).inflate(width + 1),
                        e ->
                                enemy(p, e)
                                        && (e.getBoundingBox().inflate(width).clip(a, b).isPresent()
                                                || e.getBoundingBox().inflate(width).contains(a))
                                        && clip(p, a, body(e)).distanceToSqr(body(e)) < 0.01);
    }

    private static Vec3 ground(ServerPlayer p) {
        LivingEntity e = lock(p, Move.IRON_ROCK_SPIKES.range());
        Vec3 a = e == null ? p.getEyePosition() : e.position().add(0, 0.65, 0);
        Vec3 b = e == null ? a.add(p.getLookAngle().scale(Move.IRON_ROCK_SPIKES.range())) : a.add(0, -2, 0);
        var hit =
                p.level()
                        .clip(
                                new ClipContext(
                                        a,
                                        b,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        p));
        return hit.getType() == HitResult.Type.BLOCK
                        && hit.getDirection() == net.minecraft.core.Direction.UP
                ? hit.getLocation()
                : null;
    }

    /** Transient practice data while trying a school in the arena, otherwise the player's saved data. */
    public static MagicData state(ServerPlayer p) {
        MagicData trial = PracticeArena.magic(p);
        return trial != null ? trial : PlayerStore.INSTANCE.magic(p);
    }

    public static void input(ServerPlayer p, String action) {
        if (!p.isAlive() || p.isSpectator()) return;
        var d = state(p);
        var hold = pending.get(p);
        var f = forms.get(p);
        if (action.equals("cancel")) {
            pending.remove(p);
            return;
        }
        if (action.equals("exit")) {
            if (f != null) endForm(p);
            var g = guards.get(p);
            if (g != null) endGuard(p, g);
            return;
        }
        if (action.startsWith("release")) {
            if (hold != null && hold.move == Move.ICE_MAKE_SHIELD) commit(p, hold);
            return;
        }
        if (!action.startsWith("start") || hold != null || !d.hasChosen()) return;
        int slot = action.equals("start2") ? 2 : 1;
        if (!com.arcaneguilds.core.config.ServerSettings.schoolEnabled(d.school)) {
            hint(p, "This magic is turned off on this server.");
            return;
        }
        Move m = slotMove(d, slot);
        if (m == null) {
            hint(p, MagicKits.catalog().isEnabled(d.school.id) || MagicKits.catalog().schools().isEmpty()
                    ? "Nothing is bound to that slot yet."
                    : "This magic is turned off on this server.");
            return;
        }
        startCast(p, d, m);
    }

    /** GameTest helper for school pool moves not yet assigned to a cast slot (step 2.0 audit). */
    public static void castPoolForTest(ServerPlayer p, Move m) {
        if (!p.isAlive() || p.isSpectator() || pending.get(p) != null) return;
        var d = state(p);
        if (!d.hasChosen()) return;
        startCast(p, d, m);
    }

    private static void startCast(ServerPlayer p, MagicData d, Move m) {
        var f = forms.get(p);
        if (m == Move.BEAST_ARM_IRON_BULL && f != null && f.move == Move.BEAST_ARM_IRON_BULL) {
            hint(p, "Already transformed. Punch bare-handed, or let the form go with V.");
            return;
        }
        if (m == Move.BEAST_SOUL_LIZARDMAN && f != null && f.move == Move.BEAST_SOUL_LIZARDMAN) {
            hint(p, "Already in Lizardman. Let the form go with V.");
            return;
        }
        boolean inSatanSoul = f != null && f.move == Move.SATAN_SOUL;
        if (m == Move.SOUL_EXTINCTOR) {
            if (!inSatanSoul) {
                hint(p, "Enter Satan Soul first.");
                return;
            }
            if (f.spent) {
                hint(p, "Soul Extinctor is spent. Leave Satan Soul to recover.");
                return;
            }
        } else if (m == Move.SATAN_SOUL && inSatanSoul) {
            hint(p, "Already in Satan Soul.");
            return;
        }
        if (!ModNetwork.owns(p, m)) {
            hint(p, (m.inventoryFocus()
                    ? "Keep your bound key in your inventory."
                    : "Hold your bound focus.") + " Use /ledger claim for pending equipment.");
            return;
        }
        if (m != Move.SOUL_EXTINCTOR && !d.canCast(m, now(p))) {
            fizzle(p, m);
            return;
        }
        if (d.mana() < m.cost()) {
            fizzle(p, m);
            hint(p, "Recover more Ethernano first.");
            return;
        }
        LivingEntity target = m == Move.HOMING_SHOT ? lock(p, m.range()) : null;
        Vec3 floor = m == Move.IRON_ROCK_SPIKES ? ground(p) : null;
        if (m == Move.HOMING_SHOT && target == null
                || m == Move.IRON_ROCK_SPIKES && floor == null) {
            hint(p, "Aim at a visible " + (m == Move.HOMING_SHOT ? "foe." : "floor."));
            return;
        }
        pending.put(p, new Tell(m, now(p), d.revision, target, floor));
        Vec3 eye = p.getEyePosition();
        fx(
                p,
                m,
                "tell",
                eye,
                target != null ? body(target) : floor != null ? floor : eye.add(p.getLookAngle()),
                m.tell(),
                1);
        // Players nearby play the move's layered windup sound from the tell message.
    }

    /**
     * The move a cast key fires: the school's starter for that slot from the loaded data. A legacy
     * school with one move (until step 1.3) fires it from either key. Null when the school is
     * disabled by the kit rule or the slot is empty.
     */
    public static Move slotMove(MagicData d, int slot) {
        if (d.school == null) return null;
        var catalog = MagicKits.catalog();
        var school = catalog.schools().get(d.school.id);
        if (school == null) {
            // Before the first data load (and in unit tests): the 0.8.x order.
            var moves = d.school.moves;
            return moves.size() == 1 ? moves.getFirst() : slot <= moves.size() ? moves.get(slot - 1) : null;
        }
        if (!catalog.isEnabled(d.school.id)) return null;
        var def = catalog.starter(d.school.id, slot);
        if (def == null && school.legacyKit() && school.starterMoves().size() == 1)
            def = catalog.move(school.starterMoves().getFirst());
        return def == null ? null : Move.byId(def.id());
    }

    private static void commit(ServerPlayer p, Tell t) {
        pending.remove(p);
        var d = state(p);
        Move m = t.move;
        long time = now(p);
        if (!d.hasChosen()
                || d.revision != t.revision
                || d.mana() < m.cost()
                || !ModNetwork.owns(p, m)
                || !p.isAlive()
                || p.isSpectator()) return;
        if (m == Move.SOUL_EXTINCTOR) {
            var f = forms.get(p);
            if (f == null || f.spent || f.until <= time || f.move != Move.SATAN_SOUL) return;
            f.spent = true;
        }
        if (t.target != null
                && (!enemy(p, t.target)
                        || !p.hasLineOfSight(t.target)
                        || p.distanceTo(t.target) > m.range() + 1)) return;
        if (t.floor != null
                && (p.getEyePosition().distanceTo(t.floor) > m.range() + 1
                        || clip(p, p.getEyePosition(), t.floor).distanceTo(t.floor) > 0.1
                        || p.level()
                                .getBlockState(BlockPos.containing(t.floor.add(0, -0.03, 0)))
                                .isAir())) return;
        Vec3 a = p.getEyePosition(), dir = p.getLookAngle();
        // Casting anything else lets the ice wall go (Evan); a new wall replaces the old one.
        // Iron Rock Wall stands its time whatever else the mage casts, unless it is raised again.
        var standing = guards.get(p);
        if (standing != null && (standing.move == Move.ICE_MAKE_SHIELD || standing.move == m)) endGuard(p, standing);
        if (m == Move.ICE_MAKE_SHIELD) {
            var surface = IceGuard.aim(p, time - t.start >= 9);
            if (surface == null) {
                hint(p, "Make room in front of the shield.");
                return;
            }
            var center = surface.center();
            var front = surface.normal();
            double radius = surface.radius();
            guards.put(p, new Guard(p, m, center, front, radius, IceGuard.HEIGHT, Long.MAX_VALUE,
                    IceWallPart.raise(p.serverLevel(), surface)));
            fx(p, m, "guard", center, center.add(front), FORM_TICKS, radius);
        } else if (m == Move.BEAST_ARM_IRON_BULL || m == Move.SATAN_SOUL || m == Move.BEAST_SOUL_LIZARDMAN) {
            // No timer: the form holds until Ethernano runs out or the mage lets it go (V).
            // Elfman swaps straight from one Take Over to the other.
            var old = forms.get(p);
            if (old != null && old.move != m) endForm(p);
            forms.put(p, new Form(m, Long.MAX_VALUE));
            fx(p, m, "form", a, a.add(dir), FORM_TICKS, 1);
        } else if (m == Move.ICE_MAKE_LANCE || m == Move.EXPLOSION_CARDS
                || m == Move.OPEN_GATE_LEO || m == Move.SOLID_SCRIPT_FIRE
                || m == Move.LINE_FORMATION || m == Move.ALTAIRIS
                || m == Move.YURI_LIGHTNING_MAGIC) {
            shot(p, m, a, dir, time);
        } else if (m == Move.WATER_LOCK) {
            waterLock(p, m, a, dir, time);
        } else if (m == Move.DARK_ECRITURE_PAIN) {
            painHold(p, m, a, dir, time);
        } else if (m == Move.PURPLE_NET) {
            // Fire erupts in a ring round Macao and laces into a net: everyone inside is held and burnt.
            Vec3 feet = p.position().add(0, .3, 0);
            double radius = netRadius(m);
            fx(p, m, "strike", feet, feet.add(flatDir(p, dir)), NET_TICKS, radius);
            for (var e : areaTargets(p, m, feet, radius, List.of())) {
                hit(p, m, e, m.damage());
                pin(e, time + NET_TICKS, false);
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, NET_TICKS, 1), p);
            }
        } else if (m == Move.STORM_MAIL) {
            auras.put(p, new Aura(m, time + MAIL_TICKS));
            fx(p, m, "aura", p.position(), p.position().add(dir), MAIL_TICKS, 1);
        } else if (m == Move.THUNDER_PALACE) {
            Vec3 spot = aimedSpot(p, m, a, dir);
            double radius = netRadius(m);
            fx(p, m, "strike", spot, spot.add(0, 3, 0), PALACE_DELAY + 12, radius);
            delayed.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Delayed(m, spot.add(0, .9, 0), radius, m.damage(), time + PALACE_DELAY));
        } else if (m == Move.GRAND_CHARIOT) {
            Vec3 spot = aimedSpot(p, m, a, dir);
            double radius = netRadius(m);
            fx(p, m, "strike", spot, spot.add(0, 7, 0), CHARIOT_DELAY + 14, radius);
            delayed.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Delayed(m, spot.add(0, .9, 0), radius, m.damage(), time + CHARIOT_DELAY));
        } else if (m == Move.FIVE_LAYERED_SACRED_SONG) {
            Vec3 spot = aimedSpot(p, m, a, dir);
            double radius = netRadius(m);
            fx(p, m, "strike", spot, spot.add(0, 6, 0), 16, radius);
            blast(p, m, spot.add(0, .9, 0), radius, m.damage(), List.of());
        } else if (m == Move.OPEN_GATE_AQUARIUS) {
            Vec3 spot = aimedSpot(p, m, a, dir), flat = flatDir(p, dir);
            double radius = netRadius(m);
            fx(p, m, "strike", spot, spot.add(flat), 22, radius);
            for (var e : blast(p, m, spot.add(0, .9, 0), radius, m.damage(), List.of())) {
                Vec3 away = e.position().subtract(p.position());
                Vec3 push = away.lengthSqr() < 1e-4 ? flat : away.normalize();
                e.push(push.x * .65, .25, push.z * .65);
            }
            p.hurt(p.damageSources().magic(), 1f);
        } else if (m == Move.IRON_ROCK_WALL || m == Move.SOLID_SCRIPT_GUARD) {
            double hh = m == Move.IRON_ROCK_WALL ? ROCK_HALF_HEIGHT : 1.4;
            int life = m == Move.IRON_ROCK_WALL ? ROCK_WALL_TICKS : SCRIPT_GUARD_TICKS;
            if (!wallGuard(p, m, hh, life, time)) {
                hint(p, "Make room in front of you for the wall.");
                return;
            }
        } else if (m == Move.DARK_ECRITURE_REFLECTION || m == Move.X_FORMATION) {
            shieldGuard(p, m, time);
        } else if (m == Move.ANIMAL_SOUL_CAT) {
            catCombo(p, m, a, dir, time);
        } else if (m == Move.ANIMAL_SOUL_PENGUIN) {
            forms.put(p, new Form(m, time + PENGUIN_FORM_TICKS));
            fx(p, m, "form", a, a.add(dir), PENGUIN_FORM_TICKS, 1);
            p.push(0, .38, 0);
            p.hurtMarked = true;
            Vec3 slam = p.position().add(0, .3, 0);
            fx(p, m, "strike", slam, slam.add(flatDir(p, dir)), PENGUIN_DELAY + 12, netRadius(m));
            delayed.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new Delayed(m, p.position().add(0, .9, 0), netRadius(m), m.damage(), time + PENGUIN_DELAY));
        } else if (m == Move.GROUND_SHATTERING_WAVE) {
            Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
            var first = firstIn(p, a, end, .65);
            Vec3 spot = first == null ? end : first.position();
            fx(p, m, "strike", spot, spot.add(0, 3, 0), 14, 1);
            if (first != null) hit(p, m, first, m.damage());
        } else if (m == Move.UNDRAWN_SLICE_KATA) {
            Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
            var first = firstIn(p, a, end, .6);
            fx(p, m, "strike", a, first == null ? end : body(first), 12, 1);
            if (first != null && hit(p, m, first, m.damage())) {
                first.push(0, -.35, 0);
                first.hurtMarked = true;
            }
        } else if (m == Move.GRAVITY_CHANGE) {
            Vec3 feet = p.position().add(0, .3, 0);
            double radius = netRadius(m);
            fx(p, m, "strike", feet, feet.add(flatDir(p, dir)), GRAVITY_TICKS, radius);
            for (var e : areaTargets(p, m, feet, radius, List.of())) {
                hit(p, m, e, m.damage());
                e.push(0, -.45, 0);
                e.hurtMarked = true;
                pin(e, time + GRAVITY_TICKS, true);
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, GRAVITY_TICKS, 1), p);
            }
        } else if (m == Move.BLACK_WING_MOON_FLASH) {
            moonFlash(p, m, a, dir, time);
        } else if (m == Move.IRON_ROCK_SPIKES) {
            fx(p, m, "strike", t.floor, t.floor.add(0, 1, 0), SpellGeometry.SPIKES_TICKS, 1);
            Vec3 origin = t.floor.add(0, 0.5, 0);
            for (var e :
                    nearest(p, m, p.level()
                            .getEntitiesOfClass(
                                    LivingEntity.class,
                                    new AABB(
                                            t.floor.x - SpellGeometry.SPIKES_RADIUS,
                                            t.floor.y - .2,
                                            t.floor.z - SpellGeometry.SPIKES_RADIUS,
                                            t.floor.x + SpellGeometry.SPIKES_RADIUS,
                                            t.floor.y + SpellGeometry.SPIKES_HEIGHT,
                                            t.floor.z + SpellGeometry.SPIKES_RADIUS),
                                    e -> enemy(p, e)
                                            && standingOnGround(p.level(), e)
                                            && clip(p, origin, body(e)).distanceToSqr(body(e)) < 0.01))) {
                if (hit(p, m, e, m.damage())) pin(e, time + SpellGeometry.SPIKES_TICKS, false);
            }
        } else if (m == Move.HEAVENS_WHEEL_BLUMENBLATT) {
            // A speed blitz (Evan): the mage darts up to `range` blocks down the lane, through
            // foes but not through blocks or ice walls, and the swords sweep the whole path,
            // cutting every foe they pass, then a little past where the mage stops.
            Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize(), from = p.position(), to = from;
            Vec3 start = p.getEyePosition().add(0, -0.45, 0);
            int steps = (int) Math.round(m.range() / 0.25);
            for (int i = 1; i <= steps; i++) {
                Vec3 step = flat.scale(i * 0.25);
                if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                        || !p.level()
                                .getWorldBorder()
                                .isWithinBounds(BlockPos.containing(from.add(step)))) break;
                to = from.add(step);
            }
            p.teleportTo(to.x, to.y, to.z);
            Vec3 h = p.getEyePosition().add(0, -0.45, 0);
            sweep(p, m, start, h.add(flat.scale(2.2)), 0.9, m.damage(), time, BLITZ_TICKS);
        } else if (m == Move.PURPLE_RAIN) {
            purpleRainShots(p, m, a, dir, time);
        } else if (m == Move.TORNADO_SHOT || m == Move.HOMING_SHOT || m == Move.ICE_MAKE_EAGLE) {
            homingOrTornadoShot(p, m, a, dir, t.target, time);
        } else if (m == Move.STORM_SHRED) {
            launchLaneShot(p, m, a, dir, STORM_WIDTH, m.damage(), time);
            queued.computeIfAbsent(p, k -> new ArrayList<>())
                    .add(new QueuedShot(m, a, dir, effectiveDamage(p, 2f), time + 11));
        } else if (m == Move.WATER_SLICER || m == Move.ICE_MAKE_SNOW_DRAGON) {
            launchLaneShot(p, m, a, dir, m == Move.WATER_SLICER ? 1.45 : 1.6, effectiveDamage(p, m.damage()), time);
        } else if (m == Move.THUNDERBOLTS_FATE) {
            fate(p, m, a, dir);
        } else if (m == Move.SOUL_EXTINCTOR) {
            soulExtinctorShot(p, m, a, dir, time);
        } else {
            strike(p, m, a, lane(p, a, a.add(dir.scale(m.range()))), 0.45, m.damage());
        }
        d.commit(m, time);
        ModNetwork.sync(p);
    }

    /** The radius of a move's area (its data), at least one block. */
    private static double netRadius(Move m) {
        var d = m.def();
        return d == null ? 4 : Math.max(1, d.radius());
    }

    /** The floor under a point (up to 6 blocks down), or the point itself when there is none. */
    private static Vec3 floorBelow(ServerPlayer p, Vec3 at) {
        var hit = p.level().clip(new ClipContext(at, at.add(0, -6, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : at;
    }

    private static float effectiveDamage(ServerPlayer p, float raw) {
        return state(p).mageLevel().spellDamage(raw);
    }

    private static boolean standingOnGround(net.minecraft.world.level.Level level, LivingEntity e) {
        if (e.onGround()) return true;
        AABB box = e.getBoundingBox();
        AABB feet = new AABB(box.minX, box.minY - 0.35, box.minZ, box.maxX, box.minY - 0.01, box.maxZ);
        return !level.noBlockCollision(e, feet);
    }

    /** Travelling straight bolt: creates a server-side SpellShot (~40 blocks/s) and its client trail. */
    private static void shot(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        Vec3 end = clip(p, a, a.add(dir.scale(m.range())));
        int ticks = Math.max(2, (int) Math.round(a.distanceTo(end) / SHOT_SPEED));
        fx(p, m, "strike", a, end, ticks, 1);
        shots.computeIfAbsent(p, k -> new ArrayList<>())
                .add(new SpellShot(m, p, time, a, dir, SHOT_SPEED, 0.45, m.range(), null, 0,
                        false, false, 1, effectiveDamage(p, m.damage()), null));
    }

    private static void purpleRainShots(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        var hits = new IdentityHashMap<LivingEntity, Integer>();
        var list = shots.computeIfAbsent(p, k -> new ArrayList<>());
        float dmg = effectiveDamage(p, m.damage());
        double speed = Math.max(SHOT_SPEED, m.range() / SpellGeometry.RAIN_TICKS);
        for (int i = -2; i <= 2; i++) {
            Vec3 fan = dir.yRot(i * 0.105f);
            Vec3 end = clip(p, a, a.add(fan.scale(m.range())));
            fx(p, m, "strike", a, end, SpellGeometry.RAIN_TICKS, 1);
            list.add(new SpellShot(m, p, time, a, fan, speed, 0.23, m.range(), null, 0,
                    false, false, m.maxTargets(), dmg, hits));
        }
    }

    private static void launchLaneShot(ServerPlayer p, Move m, Vec3 a, Vec3 dir, double width, float damage, long time) {
        Vec3 end = clip(p, a, a.add(dir.scale(m.range())));
        int ticks = SpellGeometry.sweepTicks(a.distanceTo(end));
        double speed = Math.max(SHOT_SPEED, m.range() / Math.max(1, ticks));
        fx(p, m, "strike", a, end, ticks, width);
        shots.computeIfAbsent(p, k -> new ArrayList<>())
                .add(new SpellShot(m, p, time, a, dir, speed, width, m.range(), null, 0,
                        true, false, m.maxTargets(), damage, null));
    }

    private static void homingOrTornadoShot(ServerPlayer p, Move m, Vec3 a, Vec3 dir, LivingEntity lockTarget, long time) {
        LivingEntity target = m == Move.ICE_MAKE_EAGLE
                ? firstIn(p, a, clip(p, a, a.add(dir.scale(m.range()))), 0.7)
                : lockTarget;
        boolean homing = (m == Move.HOMING_SHOT || m == Move.ICE_MAKE_EAGLE) && target != null;
        int duration = homing
                ? (int) Math.clamp(Math.round(a.distanceTo(body(target)) / SHOT_SPEED), 4, SpellGeometry.HOMING_TICKS)
                : SpellGeometry.TORNADO_TICKS;
        if (m == Move.ICE_MAKE_EAGLE) {
            Vec3 end = target != null ? body(target) : clip(p, a, a.add(dir.scale(m.range())));
            fx(p, m, "strike", a, end, duration, 1);
        }
        shots.computeIfAbsent(p, k -> new ArrayList<>())
                .add(new SpellShot(m, p, time, a, dir, SHOT_SPEED, homing ? 0.35 : 0.6, m.range(), target,
                        homing ? duration : 0, m == Move.TORNADO_SHOT, false, m.maxTargets(),
                        effectiveDamage(p, m.damage()), null));
    }

    private static void soulExtinctorShot(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        Vec3 end = clip(p, a, a.add(dir.scale(m.range())));
        int ticks = Math.max(2, (int) Math.round(a.distanceTo(end) / 2.8));
        fx(p, m, "strike", a, end, ticks, 1);
        shots.computeIfAbsent(p, k -> new ArrayList<>())
                .add(new SpellShot(m, p, time, a, dir, 2.8, 0.45, m.range(), null, 0,
                        false, true, m.maxTargets(), effectiveDamage(p, m.damage()), null));
    }

    /** What a landed shot does besides damage. */
    private static void landed(ServerPlayer p, Move m, LivingEntity e) {
        if (m == Move.ICE_MAKE_LANCE || m == Move.ICE_MAKE_EAGLE)
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 0), p);
        else if (m == Move.SOLID_SCRIPT_FIRE) e.igniteForTicks(40);
        else if (m == Move.ALTAIRIS) e.setDeltaMovement(e.getDeltaMovement().scale(.2));
    }

    private static Vec3 flatDir(ServerPlayer p, Vec3 dir) {
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        return flat.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, p.getYRot()) : flat.normalize();
    }

    private static Vec3 aimedSpot(ServerPlayer p, Move m, Vec3 a, Vec3 dir) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = targets(p, a, end, 1.0).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(a)))
                .orElse(null);
        return floorBelow(p, first == null ? end.subtract(dir.scale(.3)) : first.position().add(0, .3, 0));
    }

    /** The first foe in a lane from a (nearest first), or null. */
    private static LivingEntity firstIn(ServerPlayer p, Vec3 a, Vec3 b, double width) {
        return targets(p, a, b, width).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(a)))
                .orElse(null);
    }

    /**
     * Water Lock: a ribbon of water whips to the first foe in the lane and a sphere of water closes
     * round it. Both mobs and players are pinned in place for 3 s; it hurts once a second.
     */
    private static void waterLock(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = firstIn(p, a, end, 0.6);
        if (first == null) {
            fx(p, m, "strike", a, end, 4, 0);
            return;
        }
        fx(p, m, "strike", a, body(first), WATER_LOCK_TICKS, first.getBbWidth() * .5 + first.getBbHeight() * .35);
        holds.computeIfAbsent(p, k -> new ArrayList<>()).add(new Hold(m, first, 20, time, time + WATER_LOCK_TICKS));
        pin(first, time + WATER_LOCK_TICKS, false);
        if (first instanceof ServerPlayer) first.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, WATER_LOCK_TICKS, 3), p);
    }

    /** Dark Écriture: Pain writes a pulsing curse rune onto the first foe (3 hits over 2 s). */
    private static void painHold(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = firstIn(p, a, end, 0.55);
        if (first == null) {
            fx(p, m, "strike", a, end, 4, 0);
            return;
        }
        fx(p, m, "strike", body(first), body(first).add(0, 1, 0), PAIN_TICKS, 1);
        holds.computeIfAbsent(p, k -> new ArrayList<>()).add(new Hold(m, first, 15, time, time + PAIN_TICKS));
    }

    /** Animal Soul: Cat dashes into close range and delivers three rapid claw slashes 2 ticks apart. */
    private static void catCombo(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = firstIn(p, a, end, 0.7);
        forms.put(p, new Form(m, time + CAT_FORM_TICKS));
        fx(p, m, "form", a, a.add(dir), CAT_FORM_TICKS, 1);
        Vec3 flat = flatDir(p, dir);
        if (first != null) {
            double reach = Math.max(0, Math.sqrt(p.distanceToSqr(first)) - 1.5);
            if (reach > 0.4) dash(p, flat, Math.min(reach, m.range()));
        }
        Vec3 from = p.getEyePosition().add(0, -.3, 0);
        fx(p, m, "strike", from, first == null ? from.add(flat.scale(3)) : body(first), 12, 1);
        if (first != null && enemy(p, first)) {
            hit(p, m, first, m.damage());
            var q = landings.computeIfAbsent(p, k -> new ArrayList<>());
            q.add(new Landing(m, first, m.damage(), time + 2, true));
            q.add(new Landing(m, first, m.damage(), time + 4, true));
        }
    }

    /** Frontal solid barrier (Dark Écriture: Reflection, X Formation) using IceWallPart columns. */
    private static void shieldGuard(ServerPlayer p, Move m, long time) {
        Vec3 front = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 center = p.getEyePosition().add(front.scale(1.8)).add(0, -.2, 0);
        double radius = netRadius(m);
        int hits = m == Move.DARK_ECRITURE_REFLECTION ? 1 : 3;
        long until = time + (m == Move.DARK_ECRITURE_REFLECTION ? REFLECT_TICKS : X_FORMATION_TICKS);
        Vec3 base = new Vec3(center.x, Math.min(p.getY() + 0.1, center.y - IceGuard.HEIGHT), center.z);
        var parts = IceWallPart.raise(p.serverLevel(), ModRegistry.ICE_WALL.get(), base, front, radius);
        var g = new Guard(p, m, center, front, radius, 1.3, until, parts);
        g.hits = hits;
        guards.put(p, g);
        fx(p, m, "guard", center, center.add(front), (int) (until - time), radius);
    }

    /** Iron Rock Wall & Solid Script: Guard: solid magic wall columns standing in front of the mage. */
    public static final double ROCK_REACH = 2.6, ROCK_HALF_HEIGHT = 1.5;

    private static boolean wallGuard(ServerPlayer p, Move m, double halfHeight, int life, long time) {
        Vec3 front = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 base = floorBelow(p, p.position().add(front.scale(ROCK_REACH)).add(0, 1.2, 0));
        if (base.y < p.getY() - 2.5) base = new Vec3(base.x, p.getY(), base.z);
        Vec3 center = base.add(0, halfHeight, 0);
        Vec3 eye = p.getEyePosition();
        if (p.level().clip(new ClipContext(eye, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                        .getLocation().distanceTo(center) > .05) return false;
        double radius = netRadius(m);
        var parts = IceWallPart.raise(p.serverLevel(), ModRegistry.ROCK_WALL.get(), base, front, radius);
        guards.put(p, new Guard(p, m, center, front, radius, halfHeight, time + life, parts));
        fx(p, m, "guard", center, center.add(front), life, radius);
        return true;
    }

    /**
     * Black Wing: Moon Flash: Erza dashes to the first foe in the lane (up to the move's range,
     * stopping at blocks and walls) and cuts it with a cross slash. With no foe she dashes the lane.
     */
    private static void moonFlash(ServerPlayer p, Move m, Vec3 a, Vec3 dir, long time) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = firstIn(p, a, end, 0.6);
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        if (flat.lengthSqr() < 1e-4) flat = Vec3.directionFromRotation(0, p.getYRot());
        flat = flat.normalize();
        double reach = first == null ? m.range() : Math.max(0, Math.sqrt(p.distanceToSqr(first)) - 1.3);
        Vec3 start = p.getEyePosition().add(0, -0.45, 0);
        dash(p, flat, reach);
        Vec3 to = first == null ? p.getEyePosition().add(0, -0.45, 0).add(flat.scale(1.2)) : body(first);
        fx(p, m, "strike", start, to, 14, 1);
        if (first != null && enemy(p, first)) hit(p, m, first, m.damage());
    }

    /** Moves the mage up to {@code reach} blocks along a flat direction, stopping at blocks. */
    private static void dash(ServerPlayer p, Vec3 flat, double reach) {
        Vec3 from = p.position(), to = from;
        int steps = (int) Math.round(reach / 0.25);
        for (int i = 1; i <= steps; i++) {
            Vec3 step = flat.scale(i * 0.25);
            if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                    || !p.level().getWorldBorder().isWithinBounds(BlockPos.containing(from.add(step)))
                    || wallHit(p, p.getEyePosition(), p.getEyePosition().add(step)) != null) break;
            to = from.add(step);
        }
        if (to != from) p.teleportTo(to.x, to.y, to.z);
    }

    private static boolean hit(ServerPlayer p, Move m, LivingEntity e, float damage) {
        return hitRaw(p, m, e, effectiveDamage(p, damage));
    }

    private static boolean hitRaw(ServerPlayer p, Move m, LivingEntity e, float damage) {
        boolean accepted = damage > 0 && e.hurt(p.damageSources().indirectMagic(p, p), damage);
        // Players nearby draw our own impact burst; the server spawns no particles.
        if (accepted) fx(p, m, "hit", body(e), body(e), 1, damage >= 10 ? 1 : 0);
        return accepted;
    }

    private static List<LivingEntity> strike(ServerPlayer p, Move m, Vec3 a, Vec3 b, double width, float damage) {
        fx(p, m, "strike", a, b, 10, width);
        var found = nearest(p, m, targets(p, a, b, width));
        for (var e : found)
            if (hit(p, m, e, damage) && m == Move.TORNADO_SHOT) {
                Vec3 push = b.subtract(a).normalize().scale(0.45);
                e.push(push.x, 0.12, push.z);
            }
        return found;
    }

    /** Storm Shred's crescent reaches about half a block either side of its lane. */
    private static final double STORM_WIDTH = 0.45;
    /** How long the client keeps a form drawn per message; the server re-sends before it runs out. */
    private static final int FORM_TICKS = 24000;

    /** Starts a sweeping strike: drawn and resolved over the same ticks from a to the lane's end. */
    private static void sweep(ServerPlayer p, Move m, Vec3 a, Vec3 b, double width, float damage, long time) {
        sweep(p, m, a, b, width, damage, time, -1);
    }

    /** Heaven's Wheel's swords cross the whole blitz in this many ticks. */
    private static final int BLITZ_TICKS = 4;

    private static void sweep(ServerPlayer p, Move m, Vec3 a, Vec3 b, double width, float damage, long time,
                              int ticks) {
        Vec3 end = lane(p, a, b);
        if (ticks < 0) ticks = SpellGeometry.sweepTicks(a.distanceTo(end));
        fx(p, m, "strike", a, end, ticks, width);
        var s = new Sweep(m, a, end, width, damage, time, ticks,
                Collections.newSetFromMap(new IdentityHashMap<>()));
        sweeps.computeIfAbsent(p, k -> new ArrayList<>()).add(s);
    }

    /** Moves each sweep's front on by a tick and cuts the foes it has reached. True when it is done. */
    private static boolean sweepStep(ServerPlayer p, Sweep s, long time) {
        double u = SpellGeometry.sweepFront(time - s.start, s.ticks);
        if (u <= 0) return false;
        Vec3 front = s.from.lerp(s.to, u);
        for (var e : nearest(p, s.move, targets(p, s.from, front, s.width))) {
            if (s.struck.size() >= s.move.maxTargets()) break;
            if (s.struck.add(e) && hit(p, s.move, e, s.damage) && s.move == Move.ICE_MAKE_SNOW_DRAGON)
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 0), p);
        }
        return u >= 1;
    }

    /**
     * Thunderbolt's Fate: the bolt comes down from the sky onto the first foe in the aimed lane
     * (or where the lane stops), and strikes everything within FATE_RADIUS of where it lands.
     */
    private static void fate(ServerPlayer p, Move m, Vec3 a, Vec3 dir) {
        Vec3 end = lane(p, a, a.add(dir.scale(m.range())));
        var first = targets(p, a, end, 1.1).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(a)))
                .orElse(null);
        Vec3 at = first == null ? end : body(first);
        fx(p, m, "strike", a, at, 10, SpellGeometry.FATE_RADIUS);
        blast(p, m, at, SpellGeometry.FATE_RADIUS, m.damage(), List.of());
    }

    /** Foes within {@code radius} of {@code at} with clear sight (blocks and walls protect targets). */
    private static List<LivingEntity> areaTargets(ServerPlayer p, Move m, Vec3 at, double radius,
                                                  Collection<LivingEntity> already) {
        var out = new ArrayList<LivingEntity>();
        var area = new AABB(at, at).inflate(radius);
        var found = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, area.inflate(1), e -> enemy(p, e)));
        found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        int left = m.maxTargets() - already.size();
        for (var e : found) {
            if (left <= 0) break;
            if (already.contains(e)) continue;
            Vec3 near = closest(e.getBoundingBox(), at);
            if (near.distanceToSqr(at) > radius * radius) continue;
            if (clip(p, at, body(e)).distanceToSqr(body(e)) > 0.01) continue;
            out.add(e);
            left--;
        }
        return out;
    }

    /** Hits every foe within {@code radius} of a point that the point can see, except those already struck. */
    private static List<LivingEntity> blast(ServerPlayer p, Move m, Vec3 at, double radius, float damage,
                                            Collection<LivingEntity> already) {
        return blastRaw(p, m, at, radius, effectiveDamage(p, damage), already);
    }

    private static List<LivingEntity> blastRaw(ServerPlayer p, Move m, Vec3 at, double radius, float damage,
                                               Collection<LivingEntity> already) {
        var struck = new ArrayList<LivingEntity>();
        for (var e : areaTargets(p, m, at, radius, already))
            if (hitRaw(p, m, e, damage)) struck.add(e);
        return struck;
    }

    private static Vec3 closest(AABB box, Vec3 v) {
        return new Vec3(
                Math.clamp(v.x, box.minX, box.maxX),
                Math.clamp(v.y, box.minY, box.maxY),
                Math.clamp(v.z, box.minZ, box.maxZ));
    }

    private static Vec3 homingPoint(Vec3 origin, Vec3 dir, LivingEntity target, int step, int duration) {
        double u = step / (double) Math.max(1, duration);
        Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(Math.sin(u * Math.PI) * 0.9);
        return origin.lerp(body(target), u).add(side);
    }

    private static final class ShotStep {
        final SpellShot shot;
        final Vec3 oldPos, end;
        final boolean blockedByBlock;
        final WallHit wall;
        final LivingEntity earliestMob;
        final double earliestDistSq;
        boolean killedInClash;

        ShotStep(SpellShot shot, Vec3 oldPos, Vec3 end, boolean blockedByBlock, WallHit wall,
                 LivingEntity earliestMob, double earliestDistSq) {
            this.shot = shot;
            this.oldPos = oldPos;
            this.end = end;
            this.blockedByBlock = blockedByBlock;
            this.wall = wall;
            this.earliestMob = earliestMob;
            this.earliestDistSq = earliestDistSq;
        }
    }

    private static void advanceShots(net.minecraft.server.MinecraftServer server) {
        var steps = new ArrayList<ShotStep>();
        for (var list : shots.values()) {
            list.removeIf(s -> {
                if (!s.owner.isAlive() || s.owner.isSpectator() || s.damage <= 0) return true;
                if (s.target != null && (!enemy(s.owner, s.target)
                        || !s.owner.hasLineOfSight(s.target)
                        || s.origin.distanceTo(body(s.target)) > s.maxDistance + 1)) return true;
                Vec3 oldPos = s.pos;
                Vec3 nextPos;
                if (s.target != null) {
                    s.age++;
                    nextPos = homingPoint(s.origin, s.direction, s.target, s.age, s.homingDuration);
                } else {
                    double step = Math.min(s.speed, Math.max(0, s.maxDistance - s.traveled));
                    nextPos = oldPos.add(s.direction.scale(step));
                }
                Vec3 blockEnd = s.owner.level().clip(new ClipContext(oldPos, nextPos,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s.owner)).getLocation();
                WallHit wall = wallHit(s.owner, oldPos, blockEnd);
                Vec3 end = wall != null ? wall.at : blockEnd;
                boolean blockedByBlock = wall == null && blockEnd.distanceToSqr(nextPos) > 1e-6;
                LivingEntity earliest = null;
                double earliestDist = Double.MAX_VALUE;
                if (!s.pierce) {
                    var contacts = targets(s.owner, oldPos, end, s.width);
                    if (s.target != null) contacts.removeIf(e -> e != s.target);
                    earliest = contacts.stream()
                            .min(Comparator.comparingDouble(e -> oldPos.distanceToSqr(body(e))))
                            .orElse(null);
                    if (earliest != null) earliestDist = oldPos.distanceToSqr(body(earliest));
                }
                steps.add(new ShotStep(s, oldPos, end, blockedByBlock, wall, earliest, earliestDist));
                return false;
            });
        }
        // R8: resolve mid-air capsule-vs-capsule clashes between enemy travelling shots.
        for (int i = 0; i < steps.size(); i++) {
            ShotStep a = steps.get(i);
            if (a.killedInClash || a.shot.damage <= 0) continue;
            for (int j = i + 1; j < steps.size(); j++) {
                ShotStep b = steps.get(j);
                if (b.killedInClash || b.shot.damage <= 0) continue;
                if (a.shot.owner.level() != b.shot.owner.level() || sameSide(a.shot.owner, b.shot.owner)) continue;
                double radius = a.shot.width + b.shot.width;
                var hit = SpellGeometry.closestSegments(
                        a.oldPos.x, a.oldPos.y, a.oldPos.z, a.end.x, a.end.y, a.end.z,
                        b.oldPos.x, b.oldPos.y, b.oldPos.z, b.end.x, b.end.y, b.end.z);
                if (hit.distSq() > radius * radius) continue;
                Vec3 midA = a.oldPos.lerp(a.end, hit.tA());
                Vec3 midB = b.oldPos.lerp(b.end, hit.tB());
                if (a.earliestMob != null && a.oldPos.distanceToSqr(midA) > a.earliestDistSq) continue;
                if (b.earliestMob != null && b.oldPos.distanceToSqr(midB) > b.earliestDistSq) continue;
                Vec3 mid = midA.lerp(midB, 0.5);
                float da = a.shot.damage, db = b.shot.damage, diff = da - db;
                if (Math.abs(diff) <= 1e-4f) {
                    a.shot.damage = 0;
                    b.shot.damage = 0;
                    a.killedInClash = true;
                    b.killedInClash = true;
                } else if (diff > 0) {
                    a.shot.damage = diff;
                    b.shot.damage = 0;
                    b.killedInClash = true;
                } else {
                    b.shot.damage = -diff;
                    a.shot.damage = 0;
                    a.killedInClash = true;
                }
                fx(a.shot.owner, a.shot.move, "clash", mid, mid.add(a.shot.direction), 1, 1);
                fx(b.shot.owner, b.shot.move, "clash", mid, mid.add(b.shot.direction), 1, 1);
                if (a.killedInClash) break;
            }
        }
        // Apply remaining impacts, wall hits and travel.
        for (ShotStep step : steps) {
            SpellShot s = step.shot;
            boolean done = step.killedInClash || s.damage <= 0;
            if (!done) {
                if (s.move == Move.TORNADO_SHOT || s.move == Move.HOMING_SHOT)
                    fx(s.owner, s.move, "strike", step.oldPos, step.end, 4, 1);
                var contacts = targets(s.owner, step.oldPos, step.end, s.width);
                if (s.target != null) contacts.removeIf(e -> e != s.target);
                contacts.sort(Comparator.comparingDouble(e -> step.oldPos.distanceToSqr(body(e))));
                if (!s.pierce) {
                    if (!contacts.isEmpty()) {
                        var target = contacts.getFirst();
                        boolean shouldHit = true;
                        if (s.castHits != null) {
                            int count = s.castHits.getOrDefault(target, 0);
                            if (count >= 3) shouldHit = false;
                            else {
                                s.castHits.put(target, count + 1);
                                target.invulnerableTime = 0;
                            }
                        }
                        if (shouldHit && hitRaw(s.owner, s.move, target, s.damage)) {
                            landed(s.owner, s.move, target);
                            s.struck.add(target);
                        }
                        if (s.domeOnEnd)
                            blastRaw(s.owner, s.move, body(target), SpellGeometry.DOME_RADIUS, s.damage, s.struck);
                        done = true;
                    }
                } else {
                    for (var e : contacts) {
                        if (s.struck.size() >= s.maxTargets) break;
                        if (s.struck.add(e) && hitRaw(s.owner, s.move, e, s.damage)) {
                            if (s.move == Move.TORNADO_SHOT)
                                e.push(s.direction.x * 0.4, 0.14, s.direction.z * 0.4);
                            else landed(s.owner, s.move, e);
                        }
                    }
                }
            }
            if (!done) {
                if (step.wall != null) {
                    clash(step.wall.guard, step.wall.at, s.owner);
                    done = true;
                } else if (step.blockedByBlock) {
                    if (s.domeOnEnd)
                        blastRaw(s.owner, s.move, step.end, SpellGeometry.DOME_RADIUS, s.damage, s.struck);
                    done = true;
                } else {
                    s.pos = step.end;
                    s.traveled += step.oldPos.distanceTo(step.end);
                    boolean reached = s.target != null
                            ? s.age >= s.homingDuration
                            : s.traveled >= s.maxDistance - 1e-4;
                    if (reached) {
                        if (s.domeOnEnd)
                            blastRaw(s.owner, s.move, step.end, SpellGeometry.DOME_RADIUS, s.damage, s.struck);
                        done = true;
                    }
                }
            }
            if (done) removeShot(s);
        }
    }

    private static void removeShot(SpellShot s) {
        var list = shots.get(s.owner);
        if (list == null) return;
        list.remove(s);
        if (list.isEmpty()) shots.remove(s.owner);
    }

    public static void tick(net.minecraft.server.MinecraftServer server) {
        for (var p : server.getPlayerList().getPlayers()) advance(p);
        advanceShots(server);
    }

    private static void advance(ServerPlayer p) {
        long time = now(p);
        if (!p.isAlive() || p.isSpectator()) {
            clear(p);
            return;
        }
        var f = forms.get(p);
        if (f != null && time >= f.until) endForm(p);
        else if (f != null && f.until == Long.MAX_VALUE) {
            // Persistent forms burn Ethernano every tick; timed Animal Soul forms drop automatically.
            var d = state(p);
            if (!d.drain(FORM_DRAIN / 20f, time)) {
                endForm(p);
                hint(p, "Out of Ethernano: the transformation fades.");
                ModNetwork.sync(p);
            } else if (time % 10 == 0) ModNetwork.sync(p);
        }
        var g = guards.get(p);
        if (g != null && time >= g.until) endGuard(p, g);
        else if (g != null && g.move == Move.ICE_MAKE_SHIELD && SHIELD_DRAIN > 0) {
            var d = state(p);
            if (!d.drain(SHIELD_DRAIN / 20f, time)) {
                endGuard(p, g);
                hint(p, "Out of Ethernano: the ice wall melts.");
                ModNetwork.sync(p);
            } else if (time % 10 == 0 && forms.get(p) == null) ModNetwork.sync(p);
        }
        var t = pending.get(p);
        if (t != null) {
            if (!ModNetwork.owns(p, t.move)) pending.remove(p);
            else if (time >= t.start + t.move.tell()) commit(p, t);
        }
        var q = queued.get(p);
        if (q != null) {
            q.removeIf(qs -> {
                if (time < qs.due) return false;
                launchLaneShot(p, qs.move, qs.origin, qs.direction, STORM_WIDTH, qs.damage, time);
                return true;
            });
            if (q.isEmpty()) queued.remove(p);
        }
        var list = sweeps.get(p);
        if (list != null) {
            list.removeIf(s -> sweepStep(p, s, time));
            if (list.isEmpty()) sweeps.remove(p);
        }
        var due = landings.get(p);
        if (due != null) {
            due.removeIf(l -> {
                if (time < l.at) return false;
                if (enemy(p, l.target)) {
                    if (l.resetImmunity) l.target.invulnerableTime = 0;
                    if (hit(p, l.move, l.target, l.damage)) landed(p, l.move, l.target);
                }
                return true;
            });
            if (due.isEmpty()) landings.remove(p);
        }
        var held = holds.get(p);
        if (held != null) {
            held.removeIf(h -> {
                if (!h.target.isAlive() || !enemy(p, h.target)) {
                    pins.remove(h.target);
                    return true;
                }
                if (time >= h.next && time < h.until) {
                    if (h.move == Move.DARK_ECRITURE_PAIN) h.target.invulnerableTime = 0;
                    hit(p, h.move, h.target, h.move.damage());
                    h.next += h.interval;
                }
                return time >= h.until;
            });
            if (held.isEmpty()) holds.remove(p);
        }
        var blasts = delayed.get(p);
        if (blasts != null) {
            blasts.removeIf(b -> {
                if (time < b.due) return false;
                blast(p, b.move, b.at, b.radius, b.damage, List.of());
                return true;
            });
            if (blasts.isEmpty()) delayed.remove(p);
        }
        var aura = auras.get(p);
        if (aura != null && time >= aura.until) auras.remove(p);
        enforcePinVelocity(p, time);
        holdPinPosition(p);
    }

    private static void enforcePinVelocity(LivingEntity living, long time) {
        var pin = pins.get(living);
        if (pin == null) return;
        if (!living.isAlive() || time >= pin.until) {
            pins.remove(living);
            return;
        }
        double vy = pin.heavyGravity && !living.isNoGravity() && !living.onGround()
                ? Math.min(living.getDeltaMovement().y, -0.5)
                : Math.min(0, living.getDeltaMovement().y);
        living.setDeltaMovement(0, vy, 0);
        living.hurtMarked = true;
        if (living instanceof Mob mob) mob.getNavigation().stop();
    }

    private static void holdPinPosition(LivingEntity living) {
        if (!living.isAlive()) {
            pins.remove(living);
            return;
        }
        var pin = pins.get(living);
        if (pin == null) return;
        if (pin.heavyGravity && living.getY() < pin.anchor.y) {
            pin = new Pin(new Vec3(pin.anchor.x, living.getY(), pin.anchor.z), pin.until, true);
            pins.put(living, pin);
        }
        double dy = living.getY() - pin.anchor.y;
        double y = dy > 0.02 ? pin.anchor.y : living.getY();
        double dx = living.getX() - pin.anchor.x, dz = living.getZ() - pin.anchor.z;
        if (dx * dx + dz * dz > 1e-6 || dy > 0.02) {
            living.setPos(pin.anchor.x, y, pin.anchor.z);
            if (living instanceof ServerPlayer sp && sp.connection != null)
                sp.connection.teleport(pin.anchor.x, y, pin.anchor.z, sp.getYRot(), sp.getXRot());
        }
    }

    public static void entityTick(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (entity instanceof LivingEntity living) enforcePinVelocity(living, level.getServer().overworld().getGameTime());
        if (!(entity instanceof Projectile bolt) || guards.isEmpty()) return;
        for (Guard g : guards.values()) {
            var p = g.owner;
            if (p.level() != level || bolt.getOwner() == p) continue;
            Vec3 a = bolt.position().subtract(g.center), v = bolt.getDeltaMovement();
            double z = a.dot(g.normal), dz = v.dot(g.normal);
            if (z < 0 || dz >= 0 || z + dz > 0) continue;
            Vec3 contact = a.add(v.scale(-z / dz));
            if (!g.covers(contact.dot(new Vec3(-g.normal.z, 0, g.normal.x)), contact.y))
                continue;
            if (g.move == Move.DARK_ECRITURE_REFLECTION) {
                Entity shooter = bolt.getOwner();
                bolt.setOwner(p);
                Vec3 back = shooter instanceof LivingEntity living
                        ? body(living).subtract(bolt.position()).normalize().scale(Math.max(1.2, v.length()))
                        : v.scale(-1.1);
                bolt.setDeltaMovement(back);
                bolt.hasImpulse = true;
                fx(p, g.move, "strike", g.center.add(contact), g.center.add(contact).add(back.scale(4)), 8, 1);
                clash(g, g.center.add(contact), null);
                break;
            }
            // A trident is someone's weapon: it bounces off and drops instead of vanishing.
            if (bolt instanceof ThrownTrident) {
                bolt.setDeltaMovement(v.scale(-.15));
                bolt.hasImpulse = true;
            }
            else bolt.discard();
            clash(g, g.center.add(contact), null);
            break;
        }
    }
    public static void holdPinned(Entity entity) {
        if (entity instanceof LivingEntity living) holdPinPosition(living);
    }
    /**
     * Every hit on a living thing passes through here on both loaders (NeoForge's incoming-damage
     * event, Fabric's hurt mixin): Iron Bull's punches, Storm Mail and Lizardman change the amount.
     */
    public static float punch(LivingEntity entity, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof ServerPlayer p
                && source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) {
            var f = forms.get(p);
            if (f != null
                    && f.move == Move.BEAST_ARM_IRON_BULL
                    && now(p) < f.until
                    && p.getMainHandItem().isEmpty()
                    && enemy(p, entity)) {
                // Every bare-handed punch lands with the iron fist while the form holds (it burns
                // Ethernano instead of ending on the first punch). A half-charged swing hits for less,
                // as a vanilla punch does: an empty hand deals 1 at full charge, so amount is the charge.
                amount = state(p).mageLevel().spellDamage(6) * Math.min(1.5f, amount);
            }
            // Storm Mail strengthens Erigor's blows.
            var aura = auras.get(p);
            if (aura != null && aura.move == Move.STORM_MAIL && now(p) < aura.until) amount *= MAIL_MELEE_BONUS;
        }
        if (entity instanceof ServerPlayer wearer) amount = guarded(wearer, source, amount);
        return amount;
    }

    /** Storm Mail: projectiles and enemy spells lose this share; melee attackers are thrown back; own blows gain 15%. */
    public static final float MAIL_PROJECTILE = .6f, MAIL_MELEE_BONUS = 1.15f;
    /** Lizardman: melee hits are halved and the rest cut by a quarter; melee attackers take 2. */
    public static final float LIZARD_MELEE = .5f, LIZARD_OTHER = .75f, LIZARD_THORNS = 2;
    /** Satan Soul: partial demon form cuts incoming hits by a quarter while held. */
    public static final float SATAN_DAMAGE = .75f;

    private static boolean melee(net.minecraft.world.damagesource.DamageSource source) {
        return source.getDirectEntity() instanceof LivingEntity
                && (source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                        || source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)
                        || source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK_NO_AGGRO));
    }

    private static boolean spell(net.minecraft.world.damagesource.DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)
                || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC);
    }

    private static float guarded(ServerPlayer p, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (amount <= 0 || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        long time = now(p);
        // Only the first hit that gets through the target's damage immunity throws back or bites.
        boolean fresh = p.invulnerableTime <= 10;
        var aura = auras.get(p);
        if (aura != null && aura.move == Move.STORM_MAIL && time < aura.until) {
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) || spell(source)) {
                amount *= MAIL_PROJECTILE;
                if (fresh) fx(p, Move.STORM_MAIL, "clash", body(p), body(p).add(p.getLookAngle()), 1, 1);
            } else if (melee(source) && fresh && source.getDirectEntity() instanceof LivingEntity attacker) {
                attacker.knockback(.9, p.getX() - attacker.getX(), p.getZ() - attacker.getZ());
                attacker.hurtMarked = true;
                fx(p, Move.STORM_MAIL, "clash", body(attacker), body(p), 1, 1);
            }
        }
        var f = forms.get(p);
        if (f != null && f.move == Move.BEAST_SOUL_LIZARDMAN && time < f.until) {
            if (melee(source)) {
                amount *= LIZARD_MELEE;
                if (fresh && source.getDirectEntity() instanceof LivingEntity attacker && attacker != p) {
                    attacker.hurt(p.damageSources().thorns(p), LIZARD_THORNS);
                    fx(p, Move.BEAST_SOUL_LIZARDMAN, "clash", body(p), body(attacker), 1, 1);
                }
            } else amount *= LIZARD_OTHER;
        } else if (f != null && f.move == Move.SATAN_SOUL && time < f.until) {
            amount *= SATAN_DAMAGE;
            if (fresh && source.getDirectEntity() instanceof LivingEntity attacker && attacker != p)
                fx(p, Move.SATAN_SOUL, "clash", body(p), body(attacker), 1, 1);
        }
        return amount;
    }

    /** Whether a solid wall column (ice or rock) still belongs to a standing wall. */
    static boolean standing(IceWallPart part) {
        for (var g : guards.values()) if (g.parts.contains(part)) return true;
        return false;
    }

    /** Whether the player holds this transformation right now. */
    public static boolean inForm(ServerPlayer p, Move m) {
        var f = forms.get(p);
        return f != null && f.move == m;
    }

    public static boolean finisherSpent(ServerPlayer p) {
        var form = forms.get(p);
        return form != null && form.spent;
    }

    private static void endGuard(ServerPlayer p, Guard g) {
        if (guards.get(p) == g) guards.remove(p);
        for (var part : g.parts) part.discard();
        fx(p, g.move, "end", g.center, g.center.add(g.normal), 2, 1);
    }

    private static void endForm(ServerPlayer p) {
        var f = forms.remove(p);
        if (f != null) fx(p, f.move, "end", p.position(), p.position(), 2, 1);
    }

    public static void clear(ServerPlayer p) {
        pending.remove(p);
        shots.remove(p);
        queued.remove(p);
        sweeps.remove(p);
        landings.remove(p);
        holds.remove(p);
        delayed.remove(p);
        pins.remove(p);
        if (auras.remove(p) != null) fx(p, Move.STORM_MAIL, "end", p.position(), p.position(), 2, 1);
        endForm(p);
        var g = guards.get(p);
        if (g != null) endGuard(p, g);
        casters.remove(p.getUUID());
    }

    /** Server stopped: forget every mage's casts (walls were entities of the closed world). */
    public static void reset() {
        casters.clear();
        pins.clear();
    }

    /** Whether the player has anything in flight; GameTests use it to check {@link #clear}. */
    public static boolean idle(ServerPlayer p) {
        return !casters.containsKey(p.getUUID());
    }

    public static void track(ServerPlayer viewer, ServerPlayer p) {
        var f = forms.get(p);
        var g = guards.get(p);
        if (f != null)
            send(
                    viewer,
                    packet(
                            p,
                            f.move,
                            "form",
                            p.position(),
                            p.position(),
                            (int) Math.min(FORM_TICKS, f.until - now(p)),
                            1));
        if (g != null)
            send(
                    viewer,
                    packet(
                            p,
                            g.move,
                            "guard",
                            g.center,
                            g.center.add(g.normal),
                            (int) Math.min(FORM_TICKS, g.until - now(p)),
                            g.radius));
        var aura = auras.get(p);
        if (aura != null)
            send(viewer, packet(p, aura.move, "aura", p.position(), p.position(), (int) (aura.until - now(p)), 1));
    }

    private static void send(ServerPlayer p, ModNetwork.Effect fx) {
        if (p.connection != null && NetworkManager.canPlayerReceive(p,ModNetwork.Effect.TYPE))
            NetworkManager.sendToPlayer(p, fx);
    }

    private static ModNetwork.Effect packet(
            ServerPlayer p, Move m, String phase, Vec3 a, Vec3 b, int ticks, double size) {
        var t = new CompoundTag();
        t.putString("move", m.id);
        t.putString("phase", phase);
        t.putInt("owner", p.getId());
        t.putLong("stamp", now(p));
        t.putInt("ticks", ticks);
        t.putDouble("size", size);
        t.putDouble("x", a.x);
        t.putDouble("y", a.y);
        t.putDouble("z", a.z);
        t.putDouble("u", b.x);
        t.putDouble("v", b.y);
        t.putDouble("w", b.z);
        return new ModNetwork.Effect(t);
    }

    private static void fx(
            ServerPlayer p, Move m, String phase, Vec3 a, Vec3 b, int ticks, double size) {
        var fx = packet(p, m, phase, a, b, ticks, size);
        for (var viewer : p.serverLevel().players())
            if (viewer.distanceToSqr(p) <= 64 * 64) send(viewer, fx);
    }
}
