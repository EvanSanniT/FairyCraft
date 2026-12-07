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

    private static final class Guard {
        final Vec3 center, normal;
        final double radius;
        final long until;
        int hits = 2;

        Guard(Vec3 center, Vec3 normal, double radius, long until) {
            this.center = center;
            this.normal = normal;
            this.radius = radius;
            this.until = until;
        }
    }

    private static final Map<ServerPlayer, Tell> pending = new WeakHashMap<>();
    private static final Map<ServerPlayer, Form> forms = new WeakHashMap<>();
    private static final Map<ServerPlayer, Guard> guards = new WeakHashMap<>();

    private record Flight(
            Move move, Vec3 origin, Vec3 direction, LivingEntity target, long start) {}

    private static final Map<ServerPlayer, Flight> flights = new WeakHashMap<>();

    private record Pin(Vec3 anchor, long until) {}

    private static final Map<LivingEntity, Pin> pins = new WeakHashMap<>();

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    private static void hint(ServerPlayer p, String msg) {
        p.displayClientMessage(Component.literal(msg), true);
    }

    private static final Map<ServerPlayer, Long> fizzled = new WeakHashMap<>();

    /** A cast that cannot start (no Ethernano, cooling down) visibly sputters out; at most twice a second. */
    private static void fizzle(ServerPlayer p, Move m) {
        long time = now(p);
        Long last = fizzled.get(p);
        if (last != null && time - last < 10) return;
        fizzled.put(p, time);
        Vec3 eye = p.getEyePosition();
        fx(p, m, "nomana", eye, eye.add(p.getLookAngle()), 20, 1);
    }

    /**
     * Who a cast can hurt: any mob, hostile, neutral or passive (Evan, 2026-12-06), and players
     * with PvP on. Never the caster, their own pets or allies, villagers and other NPCs (Bellwake
     * quest actors are villagers), armor stands, invulnerable mobs, or anything in spawn protection.
     */
    public static boolean enemy(ServerPlayer p, LivingEntity e) {
        if (!e.isAlive()
                || e == p
                || e.isAlliedTo(p)
                || p.server.isUnderSpawnProtection(p.serverLevel(), e.blockPosition(), p))
            return false;
        if (e instanceof ServerPlayer mage)
            return !mage.isCreative()
                    && !mage.isSpectator()
                    && p.server.isPvpAllowed()
                    && p.canHarmPlayer(mage)
                    && !GuildData.get(p.server).sameGuild(p.getUUID(), mage.getUUID());
        return !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                && !(e instanceof net.minecraft.world.entity.npc.Npc)
                && !e.isInvulnerable();
    }

    /** The foes a cast may hit: at most the move's max_targets, the nearest to the caster first. */
    private static List<LivingEntity> nearest(ServerPlayer p, Move m, Collection<? extends LivingEntity> found) {
        var list = new ArrayList<LivingEntity>(found);
        int max = m.maxTargets();
        if (list.size() <= max) return list;
        list.sort(Comparator.comparingDouble(p::distanceToSqr));
        return new ArrayList<>(list.subList(0, max));
    }

    private static Vec3 clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level()
                .clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p))
                .getLocation();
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
        LivingEntity e = lock(p, 8);
        Vec3 a = e == null ? p.getEyePosition() : e.position().add(0, 0.65, 0);
        Vec3 b = e == null ? a.add(p.getLookAngle().scale(8)) : a.add(0, -2, 0);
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

    public static void input(ServerPlayer p, String action) {
        if (!p.isAlive() || p.isSpectator()) return;
        var d = PlayerStore.INSTANCE.magic(p);
        var hold = pending.get(p);
        var f = forms.get(p);
        if (action.equals("cancel")) {
            pending.remove(p);
            return;
        }
        if (action.equals("exit")) {
            if (f != null && f.move == Move.SATAN_SOUL) clear(p);
            return;
        }
        if (action.startsWith("release")) {
            if (hold != null && hold.move == Move.ICE_MAKE_SHIELD) commit(p, hold);
            return;
        }
        if (!action.startsWith("start") || hold != null || !d.hasChosen()) return;
        int slot = action.equals("start2") ? 2 : 1;
        Move m = slotMove(d, slot);
        if (m == null) {
            hint(p, MagicKits.catalog().isEnabled(d.school.id) || MagicKits.catalog().schools().isEmpty()
                    ? "Nothing is bound to that slot yet."
                    : "This magic is turned off on this server.");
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
            hint(p, "Hold your bound focus. Use /ledger claim for pending equipment.");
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
        var d = PlayerStore.INSTANCE.magic(p);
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
                && (p.getEyePosition().distanceTo(t.floor) > 9
                        || clip(p, p.getEyePosition(), t.floor).distanceTo(t.floor) > 0.1
                        || p.level()
                                .getBlockState(BlockPos.containing(t.floor.add(0, -0.03, 0)))
                                .isAir())) return;
        Vec3 a = p.getEyePosition(),
                dir = p.getLookAngle(),
                end = clip(p, a, a.add(dir.scale(m.range())));
        if (m == Move.ICE_MAKE_SHIELD) {
            var surface = IceGuard.aim(p, time - t.start >= 9);
            if (surface == null) {
                hint(p, "Make room in front of the shield.");
                return;
            }
            var center = surface.center();
            var front = surface.normal();
            double radius = surface.radius();
            guards.put(p, new Guard(center, front, radius, time + 45));
            fx(p, m, "guard", center, center.add(front), 45, radius);
        } else if (m == Move.BEAST_ARM_IRON_BULL || m == Move.SATAN_SOUL) {
            int ticks = m == Move.SATAN_SOUL ? 140 : 120;
            forms.put(p, new Form(m, time + ticks));
            fx(p, m, "form", a, a.add(dir), ticks, 1);
        } else if (m == Move.IRON_ROCK_SPIKES) {
            fx(p, m, "strike", t.floor, t.floor.add(0, 1, 0), 16, 1);
            for (var e :
                    nearest(p, m, p.level()
                            .getEntitiesOfClass(
                                    LivingEntity.class,
                                    new AABB(t.floor, t.floor).inflate(1.25, 1.8, 1.25),
                                    e -> enemy(p, e) && p.hasLineOfSight(e)))) {
                if (hit(p, m, e, m.damage()) && !(e instanceof ServerPlayer))
                    pins.put(e, new Pin(e.position(), time + 16));
            }
        } else if (m == Move.HEAVENS_WHEEL_BLUMENBLATT) {
            Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize(), from = p.position(), to = from;
            for (int i = 1; i <= 12; i++) {
                Vec3 step = flat.scale(i * 0.25);
                if (!p.level().noCollision(p, p.getBoundingBox().move(step))
                        || !p.level()
                                .getWorldBorder()
                                .isWithinBounds(BlockPos.containing(from.add(step)))) break;
                to = from.add(step);
            }
            p.teleportTo(to.x, to.y, to.z);
            Vec3 h = p.getEyePosition().add(0, -0.45, 0);
            strike(p, m, h, clip(p, h, h.add(flat.scale(2.2))), 0.9, m.damage());
        } else if (m == Move.PURPLE_RAIN) {
            var contacts = new HashMap<LivingEntity, Integer>();
            for (int i = -2; i <= 2; i++) {
                Vec3 b = clip(p, a, a.add(dir.yRot(i * 0.105f).scale(m.range())));
                fx(p, m, "strike", a, b, 9, 1);
                for (var e : targets(p, a, b, 0.23)) contacts.merge(e, 1, Integer::sum);
            }
            for (var e : nearest(p, m, contacts.keySet()))
                hit(p, m, e, Math.min(contacts.get(e), 3) * m.damage());
        } else if (m == Move.TORNADO_SHOT || m == Move.HOMING_SHOT || m == Move.STORM_SHRED) {
            flights.put(p, new Flight(m, a, dir, t.target, time));
            if (m == Move.STORM_SHRED) strike(p, m, a, end, 0.35, m.damage());
        } else {
            strike(
                    p,
                    m,
                    a,
                    end,
                    m == Move.WATER_SLICER ? 1.45 : m == Move.THUNDERBOLTS_FATE ? 1.1 : 0.45,
                    m.damage());
        }
        d.commit(m, time);
        ModNetwork.sync(p);
    }

    private static boolean hit(ServerPlayer p, Move m, LivingEntity e, float damage) {
        boolean accepted =
                e.hurt(
                        p.damageSources().indirectMagic(p, p),
                        PlayerStore.INSTANCE.magic(p).mageLevel().spellDamage(damage));
        // Players nearby draw our own impact burst; the server spawns no particles.
        if (accepted) fx(p, m, "hit", body(e), body(e), 1, damage >= 10 ? 1 : 0);
        return accepted;
    }

    private static void strike(ServerPlayer p, Move m, Vec3 a, Vec3 b, double width, float damage) {
        fx(p, m, "strike", a, b, 10, width);
        for (var e : nearest(p, m, targets(p, a, b, width)))
            if (hit(p, m, e, damage) && m == Move.TORNADO_SHOT) {
                Vec3 push = b.subtract(a).normalize().scale(0.45);
                e.push(push.x, 0.12, push.z);
            }
    }

    private static Vec3 flightPoint(Flight f, int step, int duration) {
        double u = step / (double) duration;
        if (f.target == null) return f.origin.add(f.direction.scale(f.move.range() * u));
        Vec3 side = new Vec3(-f.direction.z, 0, f.direction.x).scale(Math.sin(u * Math.PI) * 0.9);
        return f.origin.lerp(body(f.target), u).add(side);
    }

    private static void travel(ServerPlayer p, Flight f, long time) {
        int step = (int) (time - f.start);
        if (step <= 0) return;
        if (f.move == Move.STORM_SHRED) {
            // Space the smaller second pulse beyond vanilla damage immunity.
            if (step >= 11) {
                strike(
                        p,
                        f.move,
                        f.origin,
                        clip(p, f.origin, f.origin.add(f.direction.scale(f.move.range()))),
                        0.35,
                        2);
                flights.remove(p);
            }
            return;
        }
        if (f.target != null
                && (!enemy(p, f.target)
                        || !p.hasLineOfSight(f.target)
                        || f.origin.distanceTo(body(f.target)) > f.move.range() + 1)) {
            flights.remove(p);
            return;
        }
        int duration = f.move == Move.HOMING_SHOT ? 10 : 8;
        Vec3 a = flightPoint(f, step - 1, duration),
                next = flightPoint(f, step, duration),
                b = clip(p, a, next);
        fx(p, f.move, "strike", a, b, 4, 1);
        var contacts = targets(p, a, b, f.move == Move.HOMING_SHOT ? 0.22 : 0.6);
        if (f.target != null) contacts.removeIf(e -> e != f.target);
        contacts = nearest(p, f.move, contacts);
        for (var e : contacts)
            if (hit(p, f.move, e, f.move.damage()) && f.move == Move.TORNADO_SHOT)
                e.push(f.direction.x * 0.4, 0.14, f.direction.z * 0.4);
        if (!contacts.isEmpty() || step >= duration || b.distanceToSqr(next) > 0.001)
            flights.remove(p);
    }
    public static void tick(net.minecraft.server.MinecraftServer server) {
        for (var p : server.getPlayerList().getPlayers()) advance(p);
    }

    private static void advance(ServerPlayer p) {
        long time = now(p);
        if (!p.isAlive() || p.isSpectator()) {
            clear(p);
            return;
        }
        var f = forms.get(p);
        if (f != null && time >= f.until) endForm(p);
        var g = guards.get(p);
        if (g != null && time >= g.until) endGuard(p, g);
        var t = pending.get(p);
        if (t != null) {
            if (!ModNetwork.owns(p, t.move)) pending.remove(p);
            else if (time >= t.start + t.move.tell()) commit(p, t);
        }
        var flight = flights.get(p);
        if (flight != null) travel(p, flight, time);
    }
    public static void entityTick(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (entity instanceof LivingEntity living && pins.containsKey(living)) {
            if (level.getServer().overworld().getGameTime() >= pins.get(living).until)
                pins.remove(living);
            else {
                living.setDeltaMovement(0, living.getDeltaMovement().y, 0);
                if (living instanceof Mob mob) mob.getNavigation().stop();
            }
        }
        if (!(entity instanceof Projectile bolt)
                || bolt instanceof ThrownTrident
                || guards.isEmpty()) return;
        for (var entry : List.copyOf(guards.entrySet())) {
            var p = entry.getKey();
            Guard g = entry.getValue();
            if (p.level() != level || bolt.getOwner() == p) continue;
            Vec3 a = bolt.position().subtract(g.center), v = bolt.getDeltaMovement();
            double z = a.dot(g.normal), dz = v.dot(g.normal);
            if (z < 0 || dz >= 0 || z + dz > 0) continue;
            Vec3 contact = a.add(v.scale(-z / dz));
            if (!IceGuard.contains(
                    contact.dot(new Vec3(-g.normal.z, 0, g.normal.x)), contact.y, g.radius))
                continue;
            bolt.discard();
            Vec3 at = g.center.add(contact);
            fx(p, Move.ICE_MAKE_SHIELD, "clash", at, at.add(g.normal), 1, 1);
            if (--g.hits == 0) endGuard(p, g);
            break;
        }
    }
    public static void holdPinned(Entity entity) {
        if (entity instanceof LivingEntity mob && mob.isAlive()) {
            var pin = pins.get(mob);
            if (pin == null) return;
            mob.setPos(pin.anchor.x, mob.getY(), pin.anchor.z);
        }
    }
    public static float punch(LivingEntity entity, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof ServerPlayer p)
                || !source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK))
            return amount;
        var f = forms.get(p);
        if (f != null
                && f.move == Move.BEAST_ARM_IRON_BULL
                && now(p) < f.until
                && p.getMainHandItem().isEmpty()
                && enemy(p, entity)) {
            amount = PlayerStore.INSTANCE.magic(p).mageLevel().spellDamage(6);
            endForm(p);
        }
        return amount;
    }

    public static boolean finisherSpent(ServerPlayer p) {
        var form = forms.get(p);
        return form != null && form.spent;
    }

    private static void endGuard(ServerPlayer p, Guard g) {
        guards.remove(p);
        fx(p, Move.ICE_MAKE_SHIELD, "end", g.center, g.center.add(g.normal), 2, 1);
    }

    private static void endForm(ServerPlayer p) {
        var f = forms.remove(p);
        if (f != null) fx(p, f.move, "end", p.position(), p.position(), 2, 1);
    }

    public static void clear(ServerPlayer p) {
        pending.remove(p);
        flights.remove(p);
        endForm(p);
        var g = guards.get(p);
        if (g != null) endGuard(p, g);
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
                            (int) (f.until - now(p)),
                            1));
        if (g != null)
            send(
                    viewer,
                    packet(
                            p,
                            Move.ICE_MAKE_SHIELD,
                            "guard",
                            g.center,
                            g.center.add(g.normal),
                            (int) (g.until - now(p)),
                            g.radius));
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
