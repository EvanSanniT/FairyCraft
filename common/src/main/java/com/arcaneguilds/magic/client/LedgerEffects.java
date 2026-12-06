package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.Move;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.magic.client.fx.HeroShapes;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.nio.file.*;
import java.util.*;

public final class LedgerEffects {
    private record Track(
            Move move,
            String phase,
            int owner,
            long stamp,
            Vec3 a,
            Vec3 b,
            int duration,
            double size,
            long start) {}

    private static final List<Track> tracks = new ArrayList<>();
    private static Object world;

    private static Path settings() {
        return Minecraft.getInstance()
                .gameDirectory
                .toPath()
                .resolve("config/fairycraft-reduced-motion");
    }

    private static Boolean low;

    static boolean low() {
        if (low == null) low = Files.isRegularFile(settings());
        return low;
    }

    static void setLow(boolean value) {
        low = value;
        try {
            if (value) {
                Files.createDirectories(settings().getParent());
                Files.writeString(settings(), "reduced");
            } else Files.deleteIfExists(settings());
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger()
                    .warn("Unable to save FairyCraft motion preference", e);
        }
    }

    static void clear() {
        tracks.clear();
        world = null;
        MagicFx.clear();
        CastFx.clear();
        guardHits.clear();
    }

    static void tick() {
        var level = Minecraft.getInstance().level;
        if (level != world) {
            tracks.clear();
            MagicFx.clear();
            CastFx.clear();
            world = level;
        }
        if (level == null) return;
        long now = level.getGameTime();
        tracks.removeIf(t -> {
            boolean done = now - t.start >= t.duration;
            // A strike that ends without a hit message: a small puff where it stopped, and once per
            // cast a dull miss sound, so a hit and a miss sound different.
            if (done && t.phase.equals("strike") && !hitSince(t.owner, t.move, t.start)) {
                if (projectile(t.move)) MagicFx.impact(t.move, t.owner, t.stamp, t.b, false, true);
                if (missed.size() > 256) missed.clear();
                Long before = missed.put(key(t.owner, t.move), t.stamp);
                if (before == null || before != t.stamp) ImpactFx.miss(t.move, t.b);
            }
            return done;
        });
    }

    // Last hit per caster and move (client game time), and the last cast a miss sound played for.
    private static final Map<Long, Long> lastHit = new HashMap<>(), missed = new HashMap<>();

    private static long key(int owner, Move m) {
        return ((long) owner << 8) | m.ordinal();
    }

    private static boolean hitSince(int owner, Move m, long start) {
        Long at = lastHit.get(key(owner, m));
        return at != null && at >= start;
    }

    private static final double[] RAIN_POS = new double[3], RAIN_DIR = new double[3];

    // Purple Rain: a fixed seed per bolt (its target), the lag that staggers it, and its arc variation.
    private static long rainSeed(Track t) {
        return Double.hashCode(t.b.x * 7 + t.b.z);
    }

    private static double rainLag(long seed) {
        return Math.floorMod(seed, 4) * .06;
    }

    private static double rainVary(long seed) {
        return Math.floorMod(seed >> 3, 7) / 7.0;
    }

    private static double rainSide(long seed) {
        return Math.floorMod(seed * 0x9E3779B97F4A7C15L >>> 40, 1000) / 1000.0;
    }

    /** Moves whose strike travels, so they get trail particles and a miss puff. */
    private static boolean projectile(Move m) {
        return m == Move.PURPLE_RAIN || m == Move.TORNADO_SHOT || m == Move.HOMING_SHOT
                || m == Move.WATER_SLICER || m == Move.STORM_SHRED;
    }

    /** One client tick of visuals: particles, plus trail sparkle behind travelling strikes. */
    static void tickParticles(Minecraft mc) {
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        for (var t : tracks) {
            if (t.phase.equals("tell") && t.move == Move.SOUL_EXTINCTOR) {
                Entity owner = mc.level.getEntity(t.owner);
                if (owner != null)
                    MagicFx.inward(owner.position().add(0, owner.getEyeHeight() - .18, 0)
                            .add(owner.getLookAngle().scale(.7)), t.owner, t.stamp);
                continue;
            }
            if (!t.phase.equals("strike") || !projectile(t.move)) continue;
            double u = Math.min(1, (now - t.start + 1) / (double) t.duration);
            Vec3 dir = t.b.subtract(t.a);
            if (t.move == Move.PURPLE_RAIN) {
                // Embers follow the bolt's arc, not the straight line.
                long seed = rainSeed(t);
                double s = HeroShapes.rainProgress(u, rainLag(seed));
                if (s <= 0) continue;
                HeroShapes.rainArc(t.a.x, t.a.y, t.a.z, t.b.x, t.b.y, t.b.z,
                        HeroShapes.rainLift(dir.length(), rainVary(seed)),
                        HeroShapes.rainSplay(dir.length(), rainSide(seed)), s, RAIN_POS, RAIN_DIR);
                MagicFx.travel(t.move, t.owner, t.stamp, new Vec3(RAIN_POS[0], RAIN_POS[1], RAIN_POS[2]),
                        new Vec3(RAIN_DIR[0], RAIN_DIR[1], RAIN_DIR[2]));
                continue;
            }
            MagicFx.travel(t.move, t.owner, t.stamp, t.a.add(dir.scale(u)), dir);
        }
        MagicFx.tick(mc);
        CastFx.tick();
    }

    static boolean hasForm(int owner, Move m) {
        return tracks.stream()
                .anyMatch(t -> t.owner == owner && t.phase.equals("form") && t.move == m);
    }

    // Bench only: how many ticks ago the message being received "arrived".
    private static int aged;

    /** Bench only: receives an fx message as if it had arrived {@code ticksAgo} ticks earlier. */
    static void benchReceive(CompoundTag n, int ticksAgo) {
        aged = ticksAgo;
        try {
            receive(n);
        } finally {
            aged = 0;
        }
    }

    static void receive(CompoundTag n) {
        tick();
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Move m =
                Arrays.stream(Move.values())
                        .filter(k -> k.id.equals(n.getString("move")))
                        .findFirst()
                        .orElse(null);
        if (m == null) return;
        String phase = n.getString("phase");
        int owner = n.getInt("owner");
        long stamp = n.getLong("stamp");
        Vec3 at = new Vec3(n.getDouble("x"), n.getDouble("y"), n.getDouble("z"));
        if (phase.equals("hit")) {
            // Our own impact burst replaces the server's vanilla CRIT particles.
            boolean heavy = n.getDouble("size") > 0;
            MagicFx.impact(m, owner, stamp, at, heavy, false);
            ImpactFx.hit(m, at, heavy);
            if (lastHit.size() > 256) lastHit.clear();
            lastHit.put(key(owner, m), level.getGameTime());
            return;
        }
        if (phase.equals("clash")) {
            ImpactFx.clash(m, at);
            if (m == Move.ICE_MAKE_SHIELD) guardHits.merge(owner, 1, Integer::sum);
            return;
        }
        if (phase.equals("nomana")) {
            // Out of Ethernano (or still cooling down): the seal sputters out with grey smoke.
            tracks.removeIf(t -> t.owner == owner && t.phase.equals("fizzle"));
            tracks.add(new Track(m, "fizzle", owner, stamp, Vec3.ZERO, Vec3.ZERO, Seals.FIZZLE, 1, level.getGameTime() - aged));
            Vec3 look = new Vec3(n.getDouble("u"), n.getDouble("v"), n.getDouble("w")).subtract(at);
            CastFx.noMana(owner, m, at.add(look.scale(.6)).add(0, -.3, 0));
            if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == owner) SpellHud.fail();
            return;
        }
        if (phase.equals("end")
                && tracks.stream().anyMatch(t -> t.owner == owner && t.move == m && t.phase.equals("tell"))) {
            // A cast that ends during its tell fizzles: the seal sputters out.
            tracks.add(new Track(m, "fizzle", owner, stamp, Vec3.ZERO, Vec3.ZERO, Seals.FIZZLE, 1, level.getGameTime()));
            SoundStacks.play(SoundStacks.FIZZLE, at);
            CastFx.cancel(owner);
        } else if (phase.equals("end")
                && tracks.stream().anyMatch(t -> t.owner == owner && t.move == m
                        && (t.phase.equals("guard") || t.phase.equals("form")))) {
            SoundStacks.play(m, SoundStacks.Beat.END, at);
            // The shield never just vanishes: it shatters into shards with a frost puff.
            for (var g : tracks)
                if (g.owner == owner && g.move == Move.ICE_MAKE_SHIELD && g.phase.equals("guard"))
                    ImpactFx.shatter(g.a, g.b.subtract(g.a), g.size);
            guardHits.remove(owner);
        }
        if (phase.equals("end") || phase.equals("form") || phase.equals("guard"))
            tracks.removeIf(t -> t.owner == owner && t.move == m && !t.phase.equals("fizzle"));
        if (phase.equals("end")) return;
        Vec3 a = new Vec3(n.getDouble("x"), n.getDouble("y"), n.getDouble("z"));
        Vec3 b = new Vec3(n.getDouble("u"), n.getDouble("v"), n.getDouble("w"));
        var t =
                new Track(
                        m,
                        phase,
                        owner,
                        n.getLong("stamp"),
                        a,
                        b,
                        Math.clamp(n.getInt("ticks"), 1, 150),
                        n.getDouble("size"),
                        level.getGameTime() - aged);
        if (tracks.stream()
                .anyMatch(
                        v ->
                                v.owner == owner
                                        && v.stamp == t.stamp
                                        && v.phase.equals(phase)
                                        && v.move == m
                                        && v.b.equals(b))) return;
        if (phase.equals("strike")
                && tracks.stream().noneMatch(v -> v.owner == owner && v.stamp == t.stamp && v.move == m
                        && v.phase.equals("strike"))) {
            MagicFx.release(m, owner, t.stamp, a, b.subtract(a));
            SoundStacks.play(m, SoundStacks.Beat.RELEASE, a);
            CastFx.release(owner, m, aged);
        }
        if (phase.equals("tell")) {
            SoundStacks.play(m, SoundStacks.Beat.WINDUP, a);
            CastFx.tell(owner, m, aged);
        }
        if (phase.equals("guard") || phase.equals("form")) {
            SoundStacks.play(m, SoundStacks.Beat.RELEASE, a);
            CastFx.release(owner, m, aged);
            if (phase.equals("guard")) guardHits.remove(owner);
        }
        if (phase.equals("strike") && m == Move.SOUL_EXTINCTOR) ImpactFx.dome(m, b, aged);
        if (tracks.size() >= 256) tracks.remove(0);
        tracks.add(t);
    }

    // A local basis in blocks. Each legacy rod is now a tapered MeshFx prism: cel-shaded in two
    // tones of its part colour, with the move's material texture and an ink outline.
    private record Mesh(
            FxCanvas canvas, Vec3 origin, Vec3 right, Vec3 up, Vec3 forward, Material material) {
        private static final FxPose POSE = new FxPose();
        private static final FxMesh.Plate PLATE = new FxMesh.Plate();
        private static final double[] R = new double[3], U = new double[3], F = new double[3];

        Mesh with(Material m) {
            return new Mesh(canvas, origin, right, up, forward, m);
        }

        Vec3 at(double x, double y, double z) {
            return origin.add(right.scale(x)).add(up.scale(y)).add(forward.scale(z));
        }

        private static int shade(int color) {
            return (color & 0xff000000) | Materials.darken(color & 0xffffff, 0.58f);
        }

        private void draw(FxMesh shape, int color, boolean glow) {
            if (glow) {
                MeshFx.glow(shape, POSE, color, canvas.glow());
                return;
            }
            boolean clear = (color >>> 24) < 0xff || material.translucent();
            int lit = clear ? Materials.argb(Math.min(material.alpha(), (color >>> 24) / 255f), color) : color;
            MeshFx.body(shape, POSE, material.tile(), lit, shade(lit), canvas.light(),
                    clear ? canvas.translucent() : canvas.solid());
            MeshFx.outline(shape, POSE, MeshFx.outlineWidth(material.outline() * 0.8f, POSE),
                    Materials.INK, canvas.ink());
        }

        // A flat four-cornered part, drawn as a thin outlined plate.
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            POSE.origin(0, 0, 0).axes(new double[] {1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1}).scale(1);
            draw(PLATE.set(xyz(a), xyz(b), xyz(c), xyz(d), 0.03), color, false);
        }

        private static double[] xyz(Vec3 v) {
            return new double[] {v.x, v.y, v.z};
        }

        void rod(
                double x,
                double y,
                double z,
                double u,
                double v,
                double w,
                double radius,
                double tip,
                int color) {
            rod(x, y, z, u, v, w, radius, tip, color, false);
        }

        /** A glowing rod: full-bright and additive, with no outline (core colours only). */
        void glowRod(double x, double y, double z, double u, double v, double w, double radius, double tip, int color) {
            rod(x, y, z, u, v, w, radius, tip, color, true);
        }

        private void rod(
                double x, double y, double z, double u, double v, double w,
                double radius, double tip, int color, boolean glow) {
            Vec3 a = at(x, y, z), b = at(u, v, w), delta = b.subtract(a);
            double length = delta.length();
            if (length < 1e-4) return;
            Vec3 axis = delta.scale(1 / length);
            Vec3 side =
                    axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0))
                            .normalize(),
                    other = axis.cross(side);
            double r = Math.max(radius, 0.004);
            set(R, side);
            set(U, other);
            set(F, axis);
            POSE.origin(a.x, a.y, a.z).axes(R, U, F).scale(r, r, length);
            draw(Primitives.prism(4, Math.max(tip, 0.002) / r), color, glow);
        }

        private static void set(double[] out, Vec3 v) {
            out[0] = v.x;
            out[1] = v.y;
            out[2] = v.z;
        }

        private static final double[] TRAIL = new double[Trails.TRAIL_POINTS * 3];

        /** A tapering ribbon behind a head at local z, {@code back} blocks long. */
        void trail(double z, double back, double width, int rgb) {
            if (back <= 0.05) return;
            int n = Trails.TRAIL_POINTS;
            for (int i = 0; i < n; i++) {
                Vec3 p = at(0, 0, z - back * i / (n - 1));
                TRAIL[i * 3] = p.x;
                TRAIL[i * 3 + 1] = p.y;
                TRAIL[i * 3 + 2] = p.z;
            }
            Trails.ribbon(TRAIL, n, width, rgb, .85f, canvas.glow());
        }

        /** A layered beam along local z; jagged ones re-roll their zig-zag every step. */
        void beam(double z0, double z1, double width, int core, int glow, boolean jagged, long step) {
            Vec3 a = at(0, 0, z0), b = at(0, 0, z1);
            Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, width, core, glow, jagged, step,
                    Math.max(2, (int) Math.min(16, (z1 - z0) * 2)), canvas.glow());
        }
    }

    static Material material(Move m) {
        return switch (m) {
            case ICE_MAKE_SHIELD -> Materials.ICE_GLASS;
            case WATER_SLICER -> Materials.WATER;
            case PURPLE_RAIN -> Materials.PURPLE_FLAME;
            case STORM_SHRED, TORNADO_SHOT -> Materials.WIND;
            case YURI_LIGHTNING_MAGIC -> Materials.LIGHTNING;
            case THUNDERBOLTS_FATE -> Materials.CARD;
            case IRON_ROCK_SPIKES -> Materials.EARTH;
            case HEAVENS_WHEEL_BLUMENBLATT -> Materials.STEEL;
            case HOMING_SHOT -> Materials.GUN;
            case BEAST_ARM_IRON_BULL -> Materials.IRON;
            case SATAN_SOUL, SOUL_EXTINCTOR -> Materials.DEMON;
        };
    }

    private static Mesh basis(FxCanvas canvas, Vec3 a, Vec3 dir, Move move) {
        Vec3 f = dir.normalize();
        if (f.lengthSqr() < 0.5) f = new Vec3(0, 0, 1);
        Vec3 right = f.cross(new Vec3(0, 1, 0)).normalize();
        if (right.lengthSqr() < 0.1) right = new Vec3(1, 0, 0);
        return new Mesh(canvas, a, right, right.cross(f).normalize(), f, material(move));
    }

    private static int light(net.minecraft.world.level.Level level, Vec3 world) {
        return FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(
                level, net.minecraft.core.BlockPos.containing(world)));
    }

    public static void world(PoseStack pose, Vec3 camera, float partial) {
        if (tracks.isEmpty() && !LookBench.active() && MagicFx.PARTICLES.live() == 0 && ImpactFx.idle() && CastFx.idle()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var canvas = FxCanvas.begin(pose.last());
        int shapes = 0;
        for (var t : tracks) {
            Entity owner = level.getEntity(t.owner);
            Vec3 a = t.a, dir = t.b.subtract(a);
            boolean seal = t.phase.equals("tell") || t.phase.equals("fizzle");
            if (t.phase.equals("form") || seal) {
                if (owner == null) continue;
                Vec3 feet = owner.getPosition(partial);
                if (t.phase.equals("form")) {
                    if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
                    a = feet;
                    dir = Vec3.directionFromRotation(0, owner.getYRot());
                } else {
                    a =
                            feet.add(0, owner.getEyeHeight() - 0.18, 0)
                                    .add(owner.getLookAngle().scale(0.7));
                    dir = owner.getLookAngle();
                }
            }
            // Budget: nothing past 64 blocks, at most 40 shapes (your own always draw).
            double distance = a.distanceTo(camera);
            boolean mine = mc.player != null && t.owner == mc.player.getId();
            if (!FxBudget.inRange(distance) || (++shapes > FxBudget.SHAPES && !mine)) continue;
            canvas.light(light(level, a));
            double age = Math.max(0, level.getGameTime() - t.start + partial),
                    progress = Math.min(1, age / t.duration);
            if (seal) {
                drawSeals(canvas, t, owner, a, dir, camera, age);
                if (t.phase.equals("fizzle")) continue;
            }
            var mesh =
                    basis(
                            canvas,
                            a.subtract(camera),
                            t.move == Move.IRON_ROCK_SPIKES && t.phase.equals("strike")
                                    ? new Vec3(0, 0, 1)
                                    : dir,
                            t.move);
            if (t.phase.equals("tell")
                    && t.move == Move.ICE_MAKE_SHIELD
                    && owner instanceof net.minecraft.world.entity.player.Player player) {
                var surface = IceGuard.aim(player, age >= 9);
                if (surface == null) continue;
                mesh = basis(canvas, surface.center().subtract(camera), surface.normal(), t.move);
                drawGuard(mesh, surface.radius(), true);
                continue;
            }
            if (t.phase.equals("tell") && t.move == Move.IRON_ROCK_SPIKES) {
                mesh = basis(canvas, t.b.subtract(camera), new Vec3(0, 0, 1), t.move);
            }
            if (t.phase.equals("form")) form(mesh, t.move, false);
            else draw(mesh, t, progress, dir.length());
        }
        ImpactFx.render(canvas, camera, partial);
        CastFx.render(canvas, camera, partial);
        MagicFx.render(canvas, camera, partial);
        if (LookBench.active()) {
            canvas.light(light(level, LookBench.origin().add(0, 1, 0)));
            if (LookBench.scene() != null) LookScenes.draw(canvas, LookBench.scene(), LookBench.origin().subtract(camera), LookBench.age());
            else preview(canvas, camera);
            LookBench.rendered();
        }
        canvas.end();
        CastFx.renderCallouts(pose, camera, partial);
    }

    /** Seal radius in the caster's hand and on the ground, in blocks. */
    static final double HAND_SEAL = .6, GROUND_SEAL = 1.3;
    private static final double[] N = new double[3], UPV = new double[3];

    /** Moves that also draw their seal on the ground: AoE, defensive and transformation casts. */
    private static boolean groundSeal(Move m) {
        return switch (m) {
            case ICE_MAKE_SHIELD, PURPLE_RAIN, STORM_SHRED, HEAVENS_WHEEL_BLUMENBLATT, SATAN_SOUL,
                    BEAST_ARM_IRON_BULL, THUNDERBOLTS_FATE -> true;
            default -> false;
        };
    }

    private static void set(double[] out, Vec3 v) {
        out[0] = v.x;
        out[1] = v.y;
        out[2] = v.z;
    }

    // Seals for a tell (or a fizzle): one facing the aim in front of the hand, and for some
    // moves one on the ground under the caster (or under the target for Iron Rock Spikes).
    private static void drawSeals(FxCanvas canvas, Track t, Entity owner, Vec3 hand, Vec3 dir, Vec3 camera, double age) {
        SchoolFx school = MagicFx.school(t.move);
        Seals.Mode mode = t.phase.equals("fizzle") ? Seals.Mode.FIZZLE : Seals.Mode.CAST;
        Vec3 aim = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 c = hand.add(aim.scale(0.15)).subtract(camera);
        set(N, aim);
        set(UPV, new Vec3(0, 1, 0));
        Seals.draw(school, c.x, c.y, c.z, N, UPV, HAND_SEAL, age, mode, canvas.seal(), canvas.sealGlow());
        if (mode == Seals.Mode.FIZZLE || !groundSeal(t.move) && t.move != Move.IRON_ROCK_SPIKES) return;
        Vec3 ground = t.move == Move.IRON_ROCK_SPIKES ? t.b : owner.position();
        Vec3 g = ground.add(0, 0.04, 0).subtract(camera);
        set(N, new Vec3(0, 1, 0));
        set(UPV, new Vec3(aim.x, 0, aim.z).lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : new Vec3(aim.x, 0, aim.z).normalize());
        Seals.draw(school, g.x, g.y, g.z, N, UPV, GROUND_SEAL, age, mode, canvas.seal(), canvas.sealGlow());
    }

    // Sample the legacy meshes with an independent clock and a stationary test caster.
    private static void preview(FxCanvas canvas, Vec3 camera) {
        Move move = LookBench.move();
        int age = LookBench.age();
        Vec3 forward = new Vec3(0, 0, 1);
        Vec3 feet = LookBench.origin();
        Vec3 eye = feet.add(0, 1.62, 0);
        boolean tell = age < move.tell;
        String phase = tell ? "tell" : "strike";
        int elapsed = tell ? age : age - move.tell;
        int duration = tell ? move.tell : BenchTimeline.duration(move);
        if (elapsed >= duration) return;
        Vec3 origin = tell ? eye.add(0, -.18, .7) : eye;
        if (tell) { // seals, as drawSeals would for a real cast
            SchoolFx school = MagicFx.school(move);
            set(N, new Vec3(0, 0, 1));
            set(UPV, new Vec3(0, 1, 0));
            Vec3 c = eye.add(0, -.18, .85).subtract(camera);
            Seals.draw(school, c.x, c.y, c.z, N, UPV, HAND_SEAL, elapsed, Seals.Mode.CAST, canvas.seal(), canvas.sealGlow());
            if (groundSeal(move) || move == Move.IRON_ROCK_SPIKES) {
                Vec3 g = (move == Move.IRON_ROCK_SPIKES ? feet.add(0, 0, 3) : feet).add(0, .04, 0).subtract(camera);
                set(N, new Vec3(0, 1, 0));
                set(UPV, new Vec3(0, 0, 1));
                Seals.draw(school, g.x, g.y, g.z, N, UPV, GROUND_SEAL, elapsed, Seals.Mode.CAST, canvas.seal(), canvas.sealGlow());
            }
        }
        double range = move.range;
        if (move == Move.ICE_MAKE_SHIELD) {
            var mesh = basis(canvas, feet.add(0, IceGuard.LIFT, IceGuard.REACH).subtract(camera), forward, move);
            if (tell) drawGuard(mesh, age >= 9 ? IceGuard.WIDE : IceGuard.NARROW, true);
            else {
                Vec3 o = mesh.origin();
                set(HR, mesh.right());
                set(HU, mesh.up());
                set(HF, mesh.forward());
                HeroShapes.iceWall(canvas, o.x, o.y, o.z, HR, HU, HF, IceGuard.WIDE, IceGuard.HEIGHT, elapsed,
                        elapsed > duration / 2 ? 1 : 0, canvas.light());
            }
            return;
        }
        if (!tell && move == Move.SOUL_EXTINCTOR) {
            Vec3 end = eye.add(0, 0, range).subtract(camera);
            HeroShapes.dome(canvas, end.x, end.y, end.z, 2.6, elapsed, canvas.light());
        }
        if (!tell && (move == Move.SATAN_SOUL || move == Move.BEAST_ARM_IRON_BULL)) {
            form(basis(canvas, feet.subtract(camera), forward, move), move, false);
            return;
        }
        if (move == Move.IRON_ROCK_SPIKES) origin = feet.add(0, .04, 3);
        if (!tell && move == Move.HEAVENS_WHEEL_BLUMENBLATT) {
            origin = eye.add(0, -.45, 3);
            range = 2.2;
        }
        if (move == Move.STORM_SHRED && !tell) {
            if (elapsed == 10) return;
            if (elapsed >= 11) elapsed -= 11;
            duration = 10;
        }
        if (!tell && (move == Move.TORNADO_SHOT || move == Move.HOMING_SHOT)) {
            int flight = move == Move.TORNADO_SHOT ? 8 : 10;
            for (int step = Math.max(1, elapsed - 2);
                    step <= Math.min(flight, elapsed + 1);
                    step++) {
                double a = (step - 1.0) / flight, b = step / (double) flight;
                Vec3 start = eye.add(0, 0, range * a), end = eye.add(0, 0, range * b);
                if (move == Move.HOMING_SHOT) {
                    start = eye.add(-.9 * Math.sin(a * Math.PI), -.6 * a, 10 * a);
                    end = eye.add(-.9 * Math.sin(b * Math.PI), -.6 * b, 10 * b);
                }
                Vec3 delta = end.subtract(start);
                var track = new Track(move, phase, 0, 0, start, end, 4, 1, 0);
                draw(
                        basis(canvas, start.subtract(camera), delta, move),
                        track,
                        (elapsed - step + 1) / 4.0,
                        delta.length());
            }
            return;
        }
        int spread = !tell && move == Move.PURPLE_RAIN ? 2 : 0;
        for (int i = -spread; i <= spread; i++) {
            Vec3 direction = forward.yRot(i * .105f);
            var track = new Track(move, phase, 0, 0, origin, origin.add(direction), duration, 1, 0);
            draw(
                    basis(canvas, origin.subtract(camera), direction, move),
                    track,
                    elapsed / (double) duration,
                    range);
        }
    }

    public static void hands(
            InteractionHand hand,
            PoseStack pose,
            net.minecraft.client.renderer.MultiBufferSource buffer) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || hand != InteractionHand.MAIN_HAND) return;
        FxCanvas canvas = null;
        for (var t : tracks)
            if (t.owner == mc.player.getId() && t.phase.equals("form")) {
                if (canvas == null)
                    canvas = FxCanvas.begin(pose.last()).light(light(mc.player.level(), mc.player.getEyePosition()));
                var mesh =
                        basis(
                                canvas,
                                new Vec3(
                                        mc.player.getMainArm()
                                                        == net.minecraft.world.entity.HumanoidArm
                                                                .RIGHT
                                                ? 0.29
                                                : -0.29,
                                        -0.31,
                                        -0.54),
                                new Vec3(0, 0, -1),
                                t.move);
                form(mesh, t.move, true);
            }
        // First-person hand seal: your own tell shows a small seal spinning in front of your hand.
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        for (var t : tracks)
            if (t.owner == mc.player.getId() && (t.phase.equals("tell") || t.phase.equals("fizzle"))) {
                if (canvas == null)
                    canvas = FxCanvas.begin(pose.last()).light(light(mc.player.level(), mc.player.getEyePosition()));
                double side = mc.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? .26 : -.26;
                FP_N[0] = 0;
                FP_N[1] = 0;
                FP_N[2] = 1;
                Seals.draw(MagicFx.school(t.move), side, -.2, -.62, FP_N, FP_UP, .16, now - t.start,
                        t.phase.equals("fizzle") ? Seals.Mode.FIZZLE : Seals.Mode.CAST, canvas.seal(), canvas.sealGlow());
            }
        if (canvas != null) canvas.end();
    }

    private static final double[] FP_N = new double[3], FP_UP = {0, 1, 0};
    private static final double[] HR = new double[3], HU = new double[3], HF = new double[3];
    // Hits each caster's shield has taken since it opened (cracks show after the first).
    private static final Map<Integer, Integer> guardHits = new HashMap<>();

    private static void form(Mesh m, Move move, boolean first) {
        if (move == Move.BEAST_ARM_IRON_BULL || first) {
            double x = first ? 0 : 0.39, y = first ? 0 : 1.43, z = first ? 0 : 0.03;
            int plate = move == Move.BEAST_ARM_IRON_BULL ? 0xff838491 : 0xff914984;
            if (move != Move.BEAST_ARM_IRON_BULL) m = m.with(Materials.DEMON);
            m.rod(x, y, z, x + 0.04, y - 0.41, z + 0.14, 0.25, 0.23, plate);
            for (int i = -1; i <= 1; i++)
                m.rod(
                        x + i * 0.08,
                        y - 0.34,
                        z + 0.19,
                        x + i * 0.08,
                        y - 0.48,
                        z + 0.34,
                        0.052,
                        0.008,
                        0xffded5aa);
            return;
        }
        for (int sign : new int[] {-1, 1}) {
            var a = m.at(sign * 0.22, 1.35, -0.15);
            var b = m.at(sign * 0.79, 1.88, -0.26);
            var c = m.at(sign * 1.08, 1.18, -0.4);
            var d = m.at(sign * 0.48, 1.02, -0.34);
            m.quad(a, b, c, d, 0xff72375f);
            m.rod(sign * .22, 1.35, -.15, sign * .79, 1.88, -.26, .08, .04, 0xff382139);
            m.rod(sign * .15, 1.73, 0, sign * .29, 2.03, -.07, .09, .01, 0xffd3bdba);
        }
        m.rod(0, .91, -.13, .21, .52, -.55, .08, .065, 0xff794369);
        m.rod(.21, .52, -.55, .37, .67, -.85, .07, .017, 0xffae6f96);
    }

    /** Aim preview: a faint outline of the wall's pane where it will form. */
    private static void drawGuard(Mesh m, double r, boolean tell) {
        double h = IceGuard.HEIGHT;
        m.quad(m.at(-r, -h, 0), m.at(r, -h, 0), m.at(r, h, 0), m.at(-r, h, 0), tell ? 0x5076bedb : 0xcc9ae8f7);
        int edge = 0xb0bff1ff;
        double e = .05;
        m.quad(m.at(-r, h - e, .01), m.at(r, h - e, .01), m.at(r, h, .01), m.at(-r, h, .01), edge);
        m.quad(m.at(-r, -h, .01), m.at(r, -h, .01), m.at(r, -h + e, .01), m.at(-r, -h + e, .01), edge);
        m.quad(m.at(-r, -h, .01), m.at(-r + e, -h, .01), m.at(-r + e, h, .01), m.at(-r, h, .01), edge);
        m.quad(m.at(r - e, -h, .01), m.at(r, -h, .01), m.at(r, h, .01), m.at(r - e, h, .01), edge);
    }

    private static void draw(Mesh m, Track t, double u, double len) {
        boolean tell = t.phase.equals("tell");
        boolean lowFx = low();
        double z = tell ? 0 : len * u;
        switch (t.move) {
            case ICE_MAKE_SHIELD -> {
                if (tell) drawGuard(m, t.size, true);
                else {
                    // Hero slice: the floating ice wall forms, bobs, shimmers, and cracks with each hit.
                    Vec3 o = m.origin();
                    set(HR, m.right());
                    set(HU, m.up());
                    set(HF, m.forward());
                    HeroShapes.iceWall(m.canvas(), o.x, o.y, o.z, HR, HU, HF, t.size, IceGuard.HEIGHT,
                            u * t.duration, guardHits.getOrDefault(t.owner, 0), m.canvas().light());
                }
            }
            case WATER_SLICER -> {
                if (!tell) m.trail(z, Math.min(z, 1.2), .22, SchoolFx.WATER.primary);
                for (int k = -1; k <= 1; k++) {
                    for (int i = -3; i < 3; i++) {
                        double q = i * .20, r = q + .20;
                        m.rod(
                                k * .90 + q,
                                q * q * .75,
                                z - q * q,
                                k * .90 + r,
                                r * r * .75,
                                z - r * r,
                                .078,
                                .065,
                                0xff89e1f2);
                    }
                }
            }
            case PURPLE_RAIN -> {
                if (!tell) {
                    // Hero slice. The volley rains down: each bolt climbs and dives onto its target, a little
                    // behind or ahead of the others so the five read as separate fireballs.
                    long seed = rainSeed(t);
                    double s = HeroShapes.rainProgress(u, rainLag(seed));
                    Vec3 o = m.origin(), end = m.at(0, 0, len);
                    HeroShapes.rainBolt(m.canvas(), o.x, o.y, o.z, end.x, end.y, end.z,
                            HeroShapes.rainLift(len, rainVary(seed)), HeroShapes.rainSplay(len, rainSide(seed)), s,
                            u * t.duration, seed, m.canvas().light());
                    break;
                }
                double d = .28;
                m.rod(0, 0, z - d, 0, 0, z, .045, .19, 0xff9a37c0);
                m.glowRod(0, 0, z - .12, 0, 0, z + .19, .12, .02, 0xffffd087);
                if (!tell && !lowFx) {
                    for (int i = 0; i < 3; i++) {
                        double spin = t.stamp * .7 + i * 2.1 + u * 5, behind = (i + 1) * d * .29;
                        double x = Math.cos(spin) * .14, y = Math.sin(spin) * .14 + behind * .08;
                        m.rod(
                                x,
                                y,
                                z - behind - .13,
                                x * .9,
                                y + .03,
                                z - behind,
                                .024,
                                .063,
                                0xffdc77f0);
                    }
                }
            }
            case STORM_SHRED, TORNADO_SHOT -> {
                if (!tell) m.trail(z, Math.min(1.4, z), .3, SchoolFx.WIND.primary);
                double rad = t.move == Move.TORNADO_SHOT ? .52 : .33;
                int n = lowFx ? 9 : 18;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n + u * 4, b = (i + 1) * Math.PI * 2 / n + u * 4;
                    m.rod(
                            Math.cos(a) * rad,
                            Math.sin(a) * rad,
                            z + i * .038,
                            Math.cos(b) * rad,
                            Math.sin(b) * rad,
                            z + (i + 1) * .038,
                            .05,
                            .034,
                            0xffc4ebcc);
                }
                if (tell && t.move == Move.TORNADO_SHOT)
                    for (int s : new int[] {-1, 1})
                        m.rod(s * .4, -.16, -.3, s * .15, 0, .22, .12, .035, 0xffb6c5c7);
            }
            case YURI_LIGHTNING_MAGIC, THUNDERBOLTS_FATE -> {
                if (tell && t.move == Move.THUNDERBOLTS_FATE) {
                    for (int i = 0; i < Math.min(3, 1 + (int) (u * 3)); i++) {
                        double x = (i - 1) * .27 * (1 - u);
                        m.quad(
                                m.at(x - .10, -.16, i * .02),
                                m.at(x + .10, -.16, i * .02),
                                m.at(x + .10, .16, i * .02),
                                m.at(x - .10, .16, i * .02),
                                new int[] {0xffd4b562, 0xffbe816d, 0xffa97998}[i]);
                        double plane = i * .02 + .014;
                        if (i == 0) {
                            m.rod(x + .03, .11, plane, x - .04, 0, plane, .018, .014, 0xff503a33);
                            m.rod(x - .04, 0, plane, x + .02, -.1, plane, .014, .008, 0xff503a33);
                        }
                        if (i == 1) {
                            m.rod(x, -.10, plane, x, .08, plane, .017, .050, 0xff533638);
                        }
                        if (i == 2)
                            for (int side : new int[] {-1, 1})
                                m.rod(
                                        x + side * .05,
                                        .05,
                                        plane,
                                        x,
                                        -.06,
                                        plane,
                                        .035,
                                        .012,
                                        0xff603949);
                    }
                } else {
                    m = m.with(Materials.LIGHTNING);
                    double d = tell ? .6 : len, px = 0, py = 0;
                    if (!tell) {
                        boolean fate = t.move == Move.THUNDERBOLTS_FATE;
                        m.beam(0, d, .06, SchoolFx.LIGHTNING.core, fate ? SchoolFx.LIGHTNING.edge : SchoolFx.LIGHTNING.primary,
                                true, t.stamp * 31 + (long) (u * 12));
                    }
                    for (int i = 1; i <= 7; i++) {
                        double x = Math.sin(i * 5.7) * .23, y = Math.cos(i * 3.8) * .26;
                        m.rod(
                                px,
                                py,
                                (i - 1) * d / 7,
                                x,
                                y,
                                i * d / 7,
                                .08,
                                .052,
                                t.move == Move.THUNDERBOLTS_FATE ? 0xffd8b5ff : 0xffffe281);
                        if (!lowFx && i % 3 == 0)
                            m.rod(
                                    x,
                                    y,
                                    i * d / 7,
                                    x + .38,
                                    y + .24,
                                    (i + .55) * d / 7,
                                    .052,
                                    .008,
                                    0xfff6e7a9);
                        px = x;
                        py = y;
                    }
                }
            }
            case IRON_ROCK_SPIKES -> {
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3, x = Math.cos(a), z1 = Math.sin(a);
                    if (!tell)
                        m.rod(
                                x * .96,
                                0,
                                z1 * .96,
                                x * .71,
                                .9 + (.3 * (i % 2)),
                                z1 * .71,
                                .22,
                                .018,
                                0xffa59172);
                    else
                        m.rod(
                                x * .96,
                                .03,
                                z1 * .96,
                                x * .80,
                                .18,
                                z1 * .80,
                                .065,
                                .012,
                                0xffad916b);
                }
            }
            case HEAVENS_WHEEL_BLUMENBLATT -> {
                if (tell)
                    for (int sign : new int[] {-1, 1}) {
                        m.rod(sign * .22, -.22, -.65, sign * .44, -.32, -.70, .17, .11, 0xffa6bfcd);
                        m.rod(sign * .31, -.32, -.36, sign * .51, .08, .13, .075, .012, 0xffe0e7ee);
                    }
                if (tell)
                    for (int i = 0; i < Math.min(7, 2 + (int) (u * 7)); i++) {
                        double a = (i - 3) * .35,
                                x = Math.sin(a),
                                y = Math.cos(a),
                                d = -.6 - (i % 3) * .29;
                        m.rod(
                                x * .65,
                                y * .45 - .12,
                                d,
                                x * 1.35,
                                y * 1.22,
                                d + .15,
                                .115,
                                .008,
                                0xffd5e6f1);
                        m.rod(
                                x * .65 - .12,
                                y * .45 - .12,
                                d,
                                x * .65 + .12,
                                y * .45 - .12,
                                d,
                                .045,
                                .045,
                                0xffa28245);
                    }
                else
                    for (int s : new int[] {-1, 1})
                        m.rod(s * .75, .56, .1, -s * .46, -.23, len, .11, .012, 0xffe0eaf5);
            }
            case HOMING_SHOT -> {
                if (tell) {
                    for (int i = 0; i < 4; i++) {
                        double a = i * Math.PI / 2;
                        m.rod(
                                Math.cos(a) * .32,
                                Math.sin(a) * .32,
                                .25,
                                Math.cos(a) * .20,
                                Math.sin(a) * .20,
                                .25,
                                .038,
                                .035,
                                0xffdc9979);
                    }
                } else {
                    m.rod(0, 0, 0, 0, 0, len, .12, .02, 0xfff0ba88);
                    m.trail(len, len, .12, SchoolFx.GUNS_MAGIC.primary);
                }
            }
            case BEAST_ARM_IRON_BULL, SATAN_SOUL -> form(m, t.move, true);
            case SOUL_EXTINCTOR -> {
                // Hero slice: a black orb with a violet rim grows, then fires a black-cored beam.
                double age = u * t.duration;
                Vec3 o = m.origin();
                if (tell) HeroShapes.demonOrb(m.canvas(), o.x, o.y, o.z, .12 + u * .25, age, m.canvas().light());
                else {
                    Vec3 end = m.at(0, 0, len);
                    HeroShapes.demonBeam(m.canvas(), o.x, o.y, o.z, end.x, end.y, end.z, age, t.duration,
                            m.canvas().light());
                    HeroShapes.demonOrb(m.canvas(), o.x, o.y, o.z, .37 * Math.max(0, 1 - age / 4), age,
                            m.canvas().light());
                }
            }
        }
    }
}
