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
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.KitShapes;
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
            long start,
            PlayerFormLayer.Attachment attachment) {
        Track(Move move, String phase, int owner, long stamp, Vec3 a, Vec3 b, int duration, double size, long start) {
            this(move, phase, owner, stamp, a, b, duration, size, start,
                    phase.equals("form") ? new PlayerFormLayer.Attachment(move) : null);
        }
    }

    static PlayerFormLayer.Attachment attachment(int owner) {
        for (int i = tracks.size() - 1; i >= 0; i--) {
            Track track = tracks.get(i);
            if (track.owner == owner && track.attachment != null) return track.attachment;
        }
        return null;
    }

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
                || m == Move.WATER_SLICER || m == Move.STORM_SHRED || m == Move.ICE_MAKE_LANCE
                || m == Move.EXPLOSION_CARDS;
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
                else if (g.owner == owner && g.move == Move.IRON_ROCK_WALL && g.phase.equals("guard"))
                    ImpactFx.hit(Move.IRON_ROCK_WALL, g.a, true); // it crumbles into rubble and dust
            guardHits.remove(owner);
        } else if (phase.equals("end")
                && tracks.stream().anyMatch(t -> t.owner == owner && t.move == m && t.phase.equals("aura")))
            SoundStacks.play(m, SoundStacks.Beat.END, at);
        if (phase.equals("end") || phase.equals("form") || phase.equals("guard") || phase.equals("aura"))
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
                        // Forms and the ice wall hold until the server ends them (as long as Ethernano lasts).
                        Math.clamp(n.getInt("ticks"), 1, phase.equals("form") || phase.equals("guard") ? 24000 : 150),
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
        if (phase.equals("guard") || phase.equals("form") || phase.equals("aura")) {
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
        Material base = switch (m) {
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
            case ICE_MAKE_LANCE -> Materials.ICE;
            case WATER_LOCK -> Materials.WATER;
            case PURPLE_NET -> Materials.PURPLE_FLAME;
            case STORM_MAIL -> Materials.WIND;
            case THUNDER_PALACE -> Materials.LIGHTNING;
            case IRON_ROCK_WALL -> Materials.EARTH;
            case BLACK_WING_MOON_FLASH -> Materials.STEEL;
            case EXPLOSION_CARDS -> Materials.CARD;
            case BEAST_SOUL_LIZARDMAN -> Materials.LIZARD;
            case OPEN_GATE_LEO -> Materials.CELESTIAL;
            case OPEN_GATE_AQUARIUS -> Materials.WATER;
            case SOLID_SCRIPT_FIRE, SOLID_SCRIPT_GUARD -> Materials.SCRIPT_BLUE;
            case DARK_ECRITURE_PAIN, DARK_ECRITURE_REFLECTION -> Materials.RUNE;
            case ANIMAL_SOUL_CAT -> Materials.ANIMAL;
            case ANIMAL_SOUL_PENGUIN -> Materials.PENGUIN;
            case LINE_FORMATION, X_FORMATION -> Materials.SEITH;
            case GROUND_SHATTERING_WAVE, FIVE_LAYERED_SACRED_SONG -> Materials.EDOLAS;
            case ICE_MAKE_EAGLE, ICE_MAKE_SNOW_DRAGON -> Materials.LYON_ICE;
            case UNDRAWN_SLICE_KATA, GRAVITY_CHANGE -> Materials.GRAVITY;
            case ALTAIRIS, GRAND_CHARIOT -> Materials.STAR;
        };
        var fx = m.fx();
        if (!fx.hasTint()) return base;
        var level = Minecraft.getInstance().level;
        long tick = level == null ? 0 : level.getGameTime();
        int schoolPrimary = MagicFx.school(m).primary;
        int tint = fx.resolvedTint(tick, schoolPrimary);
        if (!fx.rainbow() && tint == schoolPrimary) return base;
        return base.tinted(0xFF000000 | tint);
    }

    private static int netFlameTint(Move move, long tick) {
        var fx = move.fx();
        int schoolPrimary = MagicFx.school(move).primary;
        if (!fx.hasTint()) return Materials.PURPLE_FLAME.lit();
        int tint = fx.resolvedTint(tick, Materials.PURPLE_FLAME.lit());
        return !fx.rainbow() && Objects.equals(fx.tint(), schoolPrimary) ? Materials.PURPLE_FLAME.lit() : tint;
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

    // Bench: CPU time spent on magic in the world pass, and on the form meshes inside it.
    private static long costFrames, worldNanos, worldMax, formNanos, formMax, formDraws, frameForm;
    static long layerNanos;

    static void resetFormCost() {
        costFrames = worldNanos = worldMax = formNanos = formMax = formDraws = layerNanos = 0;
    }

    static String formCostReport() {
        double n = Math.max(1, costFrames);
        return String.format(java.util.Locale.ROOT,
                "frames=%d formDrawsPerFrame=%.1f avgFormMs=%.3f maxFormMs=%.3f avgLayerMs=%.3f avgMagicWorldMs=%.3f maxMagicWorldMs=%.3f",
                costFrames, formDraws / n, formNanos / n / 1e6, formMax / 1e6, layerNanos / n / 1e6,
                worldNanos / n / 1e6, worldMax / 1e6);
    }

    public static void world(PoseStack pose, Vec3 camera, float partial) {
        if (!LookBench.active()) {
            drawWorld(pose, camera, partial);
            return;
        }
        long t0 = System.nanoTime();
        frameForm = 0;
        drawWorld(pose, camera, partial);
        long spent = System.nanoTime() - t0;
        costFrames++;
        worldNanos += spent;
        worldMax = Math.max(worldMax, spent);
        formNanos += frameForm;
        formMax = Math.max(formMax, frameForm);
    }

    private static void drawWorld(PoseStack pose, Vec3 camera, float partial) {
        if (tracks.isEmpty() && !LookBench.active() && MagicFx.PARTICLES.live() == 0 && ImpactFx.idle() && CastFx.idle()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var canvas = FxCanvas.begin(pose.last());
        drawCamera = camera;
        int shapes = 0;
        for (var t : tracks) {
            Entity owner = level.getEntity(t.owner);
            Vec3 a = t.a, dir = t.b.subtract(a);
            boolean seal = t.phase.equals("tell") || t.phase.equals("fizzle");
            if (t.phase.equals("aura")) {
                // Storm Mail wraps the mage wherever they go.
                if (owner == null) continue;
                a = owner.getPosition(partial);
                Vec3 look = owner.getLookAngle();
                dir = new Vec3(look.x, 0, look.z).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : new Vec3(look.x, 0, look.z);
            }
            if (t.phase.equals("form") || seal) {
                if (owner == null) continue;
                Vec3 feet = owner.getPosition(partial);
                if (t.phase.equals("form")) {
                    if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
                    a = feet;
                    if (!t.attachment.visibleThisFrame()) continue;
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
            if (t.attachment != null) {
                long f0 = System.nanoTime();
                t.attachment.draw(canvas, age);
                frameForm += System.nanoTime() - f0;
                formDraws++;
                canvas.pose(pose.last());
                continue;
            }
            if (seal) {
                drawSeals(canvas, t, owner, a, dir, camera, age);
                if (t.phase.equals("fizzle")) continue;
            }
            var mesh =
                    basis(
                            canvas,
                            a.subtract(camera),
                            (t.move == Move.IRON_ROCK_SPIKES || t.move == Move.THUNDER_PALACE
                                            || t.move == Move.FIVE_LAYERED_SACRED_SONG || t.move == Move.GRAND_CHARIOT
                                            || t.move == Move.DARK_ECRITURE_PAIN || t.move == Move.GROUND_SHATTERING_WAVE)
                                    && t.phase.equals("strike")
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
            if (t.phase.equals("tell")
                    && (t.move == Move.IRON_ROCK_WALL || t.move == Move.SOLID_SCRIPT_GUARD)
                    && owner instanceof net.minecraft.world.entity.player.Player player) {
                // Aim preview: the footprint where the wall will rise, as the server places it.
                Vec3 front = Vec3.directionFromRotation(0, player.getYRot());
                Vec3 base = player.getPosition(partial).add(front.scale(com.arcaneguilds.magic.Casting.ROCK_REACH));
                mesh = basis(canvas, base.subtract(camera), front, t.move);
                com.arcaneguilds.magic.client.fx.KitShapes.wallFootprint(canvas, frame(mesh, 0, 0, 0),
                        rockHalfWidth(), Math.min(1, age / Math.max(1, t.duration)),
                        t.move == Move.IRON_ROCK_WALL ? 0xFFC861 : 0x5DADE2);
                continue;
            }
            if (t.phase.equals("tell") && (t.move == Move.IRON_ROCK_SPIKES
                    || t.move == Move.FIVE_LAYERED_SACRED_SONG || t.move == Move.GRAND_CHARIOT)) {
                mesh = basis(canvas, t.b.subtract(camera), new Vec3(0, 0, 1), t.move);
            }
            draw(mesh, t, progress, dir.length());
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

    /** Iron Rock Wall's half width: the move's radius as the server sends it, 2.5 blocks by default. */
    private static double rockHalfWidth() {
        return 2.5;
    }

    /** Moves that also draw their seal on the ground: AoE, defensive and transformation casts. */
    private static boolean groundSeal(Move m) {
        return switch (m) {
            case ICE_MAKE_SHIELD, PURPLE_RAIN, STORM_SHRED, HEAVENS_WHEEL_BLUMENBLATT, SATAN_SOUL,
                    BEAST_ARM_IRON_BULL, THUNDERBOLTS_FATE, PURPLE_NET, STORM_MAIL, THUNDER_PALACE, IRON_ROCK_WALL,
                    BEAST_SOUL_LIZARDMAN, OPEN_GATE_AQUARIUS, SOLID_SCRIPT_GUARD, ANIMAL_SOUL_PENGUIN,
                    X_FORMATION, GROUND_SHATTERING_WAVE, FIVE_LAYERED_SACRED_SONG, ICE_MAKE_SNOW_DRAGON,
                    GRAVITY_CHANGE, GRAND_CHARIOT -> true;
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
        double range = move == Move.ICE_MAKE_LANCE || move == Move.EXPLOSION_CARDS
                || move == Move.OPEN_GATE_LEO || move == Move.SOLID_SCRIPT_FIRE
                || move == Move.LINE_FORMATION || move == Move.ICE_MAKE_EAGLE
                || move == Move.ALTAIRIS ? 10 : move.range;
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
        if (tell && (move == Move.IRON_ROCK_WALL || move == Move.SOLID_SCRIPT_GUARD)) {
            var mesh = basis(canvas, feet.add(0, 0, com.arcaneguilds.magic.Casting.ROCK_REACH).subtract(camera),
                    forward, move);
            com.arcaneguilds.magic.client.fx.KitShapes.wallFootprint(canvas, frame(mesh, 0, 0, 0), rockHalfWidth(),
                    Math.min(1, (elapsed + 1.0) / Math.max(1, duration)),
                    move == Move.IRON_ROCK_WALL ? 0xFFC861 : 0x5DADE2);
            return;
        }
        if (tell && move == Move.FIVE_LAYERED_SACRED_SONG) {
            com.arcaneguilds.magic.client.fx.Step14Shapes.sacredSong(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0),
                    4.0, true, elapsed / (double) Math.max(1, duration), elapsed, canvas.light());
            return;
        }
        if (tell && move == Move.GRAND_CHARIOT) {
            com.arcaneguilds.magic.client.fx.Step14Shapes.grandChariot(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0),
                    4.5, elapsed, 99, canvas.light());
            return;
        }
        if (tell && move == Move.GROUND_SHATTERING_WAVE) {
            com.arcaneguilds.magic.client.fx.Step14Shapes.groundWave(canvas,
                    frame(basis(canvas, feet.add(0, 0, 3).subtract(camera), forward, move), 0, 0, 0),
                    true, elapsed / (double) Math.max(1, duration), elapsed, duration, canvas.light());
            return;
        }
        if (!tell && move == Move.SOUL_EXTINCTOR) {
            Vec3 end = eye.add(0, 0, range).subtract(camera);
            HeroShapes.dome(canvas, end.x, end.y, end.z, 2.6, elapsed, canvas.light());
        }
        if (!tell && (move == Move.SATAN_SOUL || move == Move.BEAST_ARM_IRON_BULL
                || move == Move.BEAST_SOUL_LIZARDMAN)) {
            form(basis(canvas, feet.subtract(camera), forward, move), move, false);
            return;
        }
        if (!tell && benchKit(canvas, camera, move, feet, eye, elapsed, duration)) return;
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
            int flight = move == Move.TORNADO_SHOT ? com.arcaneguilds.magic.SpellGeometry.TORNADO_TICKS
                    : com.arcaneguilds.magic.SpellGeometry.HOMING_TICKS;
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

    /** Step 1.3 moves on the bench: drawn where a real cast would put them, in front of the stand-in. */
    private static boolean benchKit(FxCanvas canvas, Vec3 camera, Move move, Vec3 feet, Vec3 eye, int elapsed,
                                    int duration) {
        Vec3 forward = new Vec3(0, 0, 1);
        int light = canvas.light();
        switch (move) {
            case STORM_MAIL -> KitShapes.stormMail(canvas, frame(basis(canvas, feet.subtract(camera), forward, move), 0, 0, 0),
                    elapsed, duration, light);
            case PURPLE_NET -> {
                var fx = move.fx();
                KitShapes.purpleNet(canvas, frame(basis(canvas, feet.subtract(camera), forward, move), 0, 0, 0),
                        4, elapsed, duration, light, netFlameTint(move, elapsed), fx.resolvedRingTint(0xFF5522));
            }
            case IRON_ROCK_WALL -> KitShapes.rockWall(canvas,
                    frame(basis(canvas, feet.add(0, 0, com.arcaneguilds.magic.Casting.ROCK_REACH).subtract(camera), forward,
                            move), 0, 0, 0),
                    rockHalfWidth(), 2 * com.arcaneguilds.magic.Casting.ROCK_HALF_HEIGHT, elapsed, duration, 7, light);
            case THUNDER_PALACE -> KitShapes.thunderPalace(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0), 4, elapsed,
                    com.arcaneguilds.magic.Casting.PALACE_DELAY, 3, light);
            case WATER_LOCK -> {
                Vec3 hand = eye.add(0, -.18, .7).subtract(camera), foe = feet.add(0, .9, 3).subtract(camera);
                vec(hand, P1);
                vec(foe, P2);
                KitShapes.waterWhip(canvas, P1, P2, elapsed, light);
                KitShapes.waterSphere(canvas, P2[0], P2[1], P2[2], 1.0, elapsed, duration, light);
            }
            case BLACK_WING_MOON_FLASH -> {
                vec(eye.add(0, -.45, 0).subtract(camera), P1);
                vec(eye.add(0, -.45, 4).subtract(camera), P2);
                KitShapes.moonFlash(canvas, P1, P2, elapsed, light);
            }
            case OPEN_GATE_LEO -> {
                vec(eye.add(0, -.25, .6).subtract(camera), P1);
                vec(feet.add(0, 1.0, 10).subtract(camera), P2);
                com.arcaneguilds.magic.client.fx.Step14Shapes.celestialGate(canvas,
                        frame(basis(canvas, feet.subtract(camera), forward, move), 0, 0, 0), 1, elapsed, 0xF4D03F, light);
                com.arcaneguilds.magic.client.fx.Step14Shapes.leoStrike(canvas, P1, P2,
                        elapsed / (double) Math.max(1, duration), elapsed, light);
            }
            case OPEN_GATE_AQUARIUS -> com.arcaneguilds.magic.client.fx.Step14Shapes.aquariusWave(canvas,
                    frame(basis(canvas, feet.add(0, 0, 1.8).subtract(camera), forward, move), 0, 0, 0), 4.5, elapsed,
                    duration, light);
            case SOLID_SCRIPT_GUARD -> com.arcaneguilds.magic.client.fx.Step14Shapes.scriptGuard(canvas,
                    frame(basis(canvas, feet.add(0, 0, com.arcaneguilds.magic.Casting.ROCK_REACH).subtract(camera),
                            forward, move), 0, 0, 0),
                    rockHalfWidth() * .9, 2.8, elapsed, duration, light);
            case DARK_ECRITURE_PAIN -> com.arcaneguilds.magic.client.fx.Step14Shapes.ecriturePain(canvas,
                    frame(basis(canvas, feet.add(0, 0, 3).subtract(camera), forward, move), 0, 0, 0), false,
                    elapsed, duration, light);
            case DARK_ECRITURE_REFLECTION -> com.arcaneguilds.magic.client.fx.Step14Shapes.ecritureReflection(canvas,
                    frame(basis(canvas, eye.add(0, -.2, 1.8).subtract(camera), forward, move), 0, 0, 0), 1.6, elapsed,
                    duration, light);
            case ANIMAL_SOUL_CAT -> {
                com.arcaneguilds.magic.client.fx.Step14Shapes.catBody(canvas,
                        frame(basis(canvas, feet.subtract(camera), forward, move), 0, 0, 0), elapsed, light);
                vec(eye.add(0, -.3, .5).subtract(camera), P1);
                vec(feet.add(0, 1.0, 3).subtract(camera), P2);
                com.arcaneguilds.magic.client.fx.Step14Shapes.catSlash(canvas, P1, P2, elapsed, light);
            }
            case ANIMAL_SOUL_PENGUIN -> com.arcaneguilds.magic.client.fx.Step14Shapes.penguinSlam(canvas,
                    frame(basis(canvas, feet.subtract(camera), forward, move), 0, 0, 0), 3.0,
                    com.arcaneguilds.magic.Casting.PENGUIN_DELAY, elapsed, duration, light);
            case X_FORMATION -> com.arcaneguilds.magic.client.fx.Step14Shapes.xFormation(canvas,
                    frame(basis(canvas, eye.add(0, -.2, 1.8).subtract(camera), forward, move), 0, 0, 0), 1.6, elapsed,
                    duration, light);
            case GROUND_SHATTERING_WAVE -> com.arcaneguilds.magic.client.fx.Step14Shapes.groundWave(canvas,
                    frame(basis(canvas, feet.add(0, 0, 3).subtract(camera), forward, move), 0, 0, 0), false,
                    elapsed / (double) Math.max(1, duration), elapsed, duration, light);
            case FIVE_LAYERED_SACRED_SONG -> com.arcaneguilds.magic.client.fx.Step14Shapes.sacredSong(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0), 4.0, false, 1,
                    elapsed, light);
            case ICE_MAKE_EAGLE -> {
                vec(eye.subtract(camera), P1);
                vec(feet.add(0, 1.0, 10).subtract(camera), P2);
                com.arcaneguilds.magic.client.fx.Step14Shapes.iceEagles(canvas, P1, P2, false,
                        elapsed / (double) Math.max(1, duration), elapsed, light);
            }
            case ICE_MAKE_SNOW_DRAGON -> com.arcaneguilds.magic.client.fx.Step14Shapes.snowDragon(canvas,
                    frame(basis(canvas, eye.add(0, -.3, 0).subtract(camera), forward, move), 0, 0, 0),
                    14 * elapsed / (double) Math.max(1, duration), elapsed, light);
            case UNDRAWN_SLICE_KATA -> {
                vec(eye.add(0, -.3, 0).subtract(camera), P1);
                vec(feet.add(0, 1.0, 3).subtract(camera), P2);
                com.arcaneguilds.magic.client.fx.Step14Shapes.sliceKata(canvas, P1, P2, false, elapsed, light);
            }
            case GRAVITY_CHANGE -> com.arcaneguilds.magic.client.fx.Step14Shapes.gravityChange(canvas,
                    frame(basis(canvas, feet.subtract(camera), forward, move), 0, 0, 0), 4.5, elapsed, duration,
                    light);
            case GRAND_CHARIOT -> com.arcaneguilds.magic.client.fx.Step14Shapes.grandChariot(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0), 4.5, elapsed,
                    com.arcaneguilds.magic.Casting.CHARIOT_DELAY, light);
            default -> {
                return false;
            }
        }
        return true;
    }

    public static void hands(
            InteractionHand hand,
            PoseStack pose,
            net.minecraft.client.renderer.MultiBufferSource buffer) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || hand != InteractionHand.MAIN_HAND) return;
        FxCanvas canvas = null;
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

    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    /** The camera position for this frame's draw, for shapes placed at world points (the homing reticle). */
    private static Vec3 drawCamera = Vec3.ZERO;

    private static void vec(Vec3 v, double[] out) {
        out[0] = v.x;
        out[1] = v.y;
        out[2] = v.z;
    }
    private static final double[] P1 = new double[3], P2 = new double[3], P3 = new double[3];

    // The mesh's basis as a MoveShapes frame, origin shifted by local (x, y, z).
    private static MoveShapes.Frame frame(Mesh m, double x, double y, double z) {
        Vec3 o = m.at(x, y, z);
        set(HR, m.right());
        set(HU, m.up());
        set(HF, m.forward());
        return FR.set(o.x, o.y, o.z, HR, HU, HF);
    }

    private static double formAge() {
        var mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() % 100000;
    }

    /**
     * A transformation's visible parts. {@code first}: the first-person hand (frame at the hand,
     * forward into the screen); otherwise the body (frame at the feet, forward = facing).
     */
    private static void form(Mesh m, Move move, boolean first) {
        var out = m.canvas();
        int light = out.light();
        double age = formAge();
        if (move == Move.ANIMAL_SOUL_CAT) {
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
                com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(out, P1, P2, P3, age, light);
            } else {
                com.arcaneguilds.magic.client.fx.Step14Shapes.catBody(out, fr, age, light);
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
                com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(out, P1, P2, P3, age, light);
            }
            return;
        }
        if (move == Move.ANIMAL_SOUL_PENGUIN) {
            if (!first) com.arcaneguilds.magic.client.fx.Step14Shapes.penguinBody(out, frame(m, 0, 0, 0), age, light);
            return;
        }
        if (move == Move.BEAST_SOUL_LIZARDMAN) {
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
                com.arcaneguilds.magic.client.fx.KitShapes.lizardArm(out, P1, P2, P3, age, light);
            } else {
                com.arcaneguilds.magic.client.fx.KitShapes.lizardBody(out, fr, age, light);
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
                com.arcaneguilds.magic.client.fx.KitShapes.lizardArm(out, P1, P2, P3, age, light);
            }
            return;
        }
        if (move == Move.BEAST_ARM_IRON_BULL) {
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
            } else {
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
            }
            MoveShapes.ironGauntlet(out, P1, P2, P3, age, light);
            return;
        }
        if (first) {
            MoveShapes.demonClaw(out, frame(m, 0, 0, 0), age, light);
            return;
        }
        MoveShapes.satanSoul(out, frame(m, 0, 0, 0), age, light);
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
                if (tell) MoveShapes.laneMarker(m.canvas(), frame(m, 0, 0, 0), 1.45, .8, Move.WATER_SLICER.range,
                        -1.5, SchoolFx.WATER.primary, (float) (.3 + .5 * u));
                else MoveShapes.waterSlicer(m.canvas(), frame(m, 0, 0, 0), z, u * t.duration, m.canvas().light());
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
                            u * t.duration, seed, m.canvas().light(),
                            t.move.fx().resolvedTint(Math.round(t.stamp + u * t.duration), 0xB04BFF));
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
            case STORM_SHRED -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.WIND, 0xE0FFAF,
                        u * t.duration, m.canvas().light());
                else MoveShapes.stormShred(m.canvas(), frame(m, 0, 0, 0), z, u * t.duration, 1, m.canvas().light());
            }
            case TORNADO_SHOT -> {
                if (tell)
                    for (int s : new int[] {-1, 1})
                        m.with(Materials.GUN).rod(s * .4, -.16, -.3, s * .15, 0, .22, .12, .035, 0xffb6c5c7);
                else MoveShapes.tornadoShot(m.canvas(), frame(m, 0, 0, 0), z, u * t.duration, m.canvas().light());
            }
            case YURI_LIGHTNING_MAGIC -> {
                long step = t.stamp * 31 + (long) (u * t.duration);
                if (tell) MoveShapes.handSparks(m.canvas(), frame(m, 0, 0, 0), u * t.duration, step, m.canvas().light());
                else {
                    // Instant and re-rolled every tick, hand to target, yellow with a violet edge.
                    vec(m.at(.2, -.3, .4), P1);
                    vec(m.at(0, 0, len), P2);
                    MoveShapes.bolt(m.canvas(), P1, P2, .07, step, 0xFFE680, 0xBCA0FF, m.canvas().light());
                }
            }
            case THUNDERBOLTS_FATE -> {
                if (tell) MoveShapes.fateCards(m.canvas(), frame(m, 0, 0, 0), u, u * t.duration, m.canvas().light());
                else {
                    // The cards call it down: a violet-gold bolt from the sky onto the target.
                    long step = t.stamp * 17 + (long) (u * t.duration);
                    vec(m.at(0, 0, len), P2);
                    P1[0] = P2[0] + (MoveShapes.hash(t.stamp, 3) - .5) * 1.5;
                    P1[1] = P2[1] + 7;
                    P1[2] = P2[2] + (MoveShapes.hash(t.stamp, 4) - .5) * 1.5;
                    MoveShapes.bolt(m.canvas(), P1, P2, .1, step, 0xD8B5FF, 0xFFE680, m.canvas().light());
                }
            }
            case IRON_ROCK_SPIKES -> {
                if (tell) MoveShapes.groundCracks(m.canvas(), frame(m, 0, 0, 0), u, t.stamp, 0xFFC861);
                else MoveShapes.rockSpikes(m.canvas(), frame(m, 0, 0, 0), u * t.duration, t.duration,
                        m.canvas().light());
            }
            case HEAVENS_WHEEL_BLUMENBLATT -> {
                if (tell) MoveShapes.swordWheel(m.canvas(), frame(m, 0, .1, -.5), u, u * t.duration,
                        m.canvas().light());
                else MoveShapes.swordFan(m.canvas(), frame(m, 0, 0, 0), z, m.canvas().light());
            }
            case HOMING_SHOT -> {
                if (tell) {
                    // The lock-on ring sits on the locked foe.
                    Vec3 o = m.origin(), target = t.b.subtract(drawCamera);
                    Vec3 d = target.subtract(o);
                    double reach = d.length();
                    var fr = frame(m, 0, 0, 0);
                    if (reach > .5) {
                        set(HF, d.scale(1 / reach));
                        fr = FR.set(o.x, o.y, o.z, HR, HU, HF);
                    }
                    MoveShapes.reticle(m.canvas(), fr, Math.max(.4, reach), u * t.duration * 4, .45,
                            m.canvas().light());
                } else MoveShapes.homingShot(m.canvas(), frame(m, 0, 0, 0), z, m.canvas().light());
            }
            case BEAST_ARM_IRON_BULL, SATAN_SOUL, BEAST_SOUL_LIZARDMAN -> form(m, t.move, true);
            case ICE_MAKE_LANCE -> {
                if (tell) KitShapes.lanceTell(m.canvas(), frame(m, 0, 0, 0), u, u * t.duration, m.canvas().light());
                else KitShapes.lances(m.canvas(), frame(m, 0, 0, 0), len, u, m.canvas().light());
            }
            case WATER_LOCK -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.WATER, 0xAAFCF0,
                        u * t.duration, m.canvas().light());
                else {
                    vec(m.origin(), P1);
                    vec(m.at(0, 0, len), P2);
                    double age = u * t.duration;
                    KitShapes.waterWhip(m.canvas(), P1, P2, age, m.canvas().light());
                    if (t.size > 0)
                        KitShapes.waterSphere(m.canvas(), P2[0], P2[1], P2[2], Math.max(.6, t.size), age, t.duration,
                                m.canvas().light());
                }
            }
            case PURPLE_NET -> {
                var fx = t.move.fx();
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.PURPLE_FLAME, 0xFFDD92,
                        u * t.duration, m.canvas().light());
                else {
                    long tick = Math.round(t.stamp + u * t.duration);
                    KitShapes.purpleNet(m.canvas(), frame(m, 0, -.3, 0), t.size, u * t.duration, t.duration,
                            m.canvas().light(), netFlameTint(t.move, tick), fx.resolvedRingTint(0xFF5522));
                }
            }
            case STORM_MAIL -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.WIND, 0xE0FFAF,
                        u * t.duration, m.canvas().light());
                else KitShapes.stormMail(m.canvas(), frame(m, 0, 0, 0), u * t.duration, t.duration, m.canvas().light());
            }
            case THUNDER_PALACE -> {
                long step = t.stamp * 31 + (long) (u * t.duration);
                if (tell) MoveShapes.handSparks(m.canvas(), frame(m, 0, 0, 0), u * t.duration, step, m.canvas().light());
                else KitShapes.thunderPalace(m.canvas(), frame(m, 0, 0, 0), t.size, u * t.duration,
                        com.arcaneguilds.magic.Casting.PALACE_DELAY, t.stamp, m.canvas().light());
            }
            case IRON_ROCK_WALL -> {
                if (!tell) KitShapes.rockWall(m.canvas(), frame(m, 0, -com.arcaneguilds.magic.Casting.ROCK_HALF_HEIGHT, 0),
                        t.size, 2 * com.arcaneguilds.magic.Casting.ROCK_HALF_HEIGHT, u * t.duration, t.duration, t.stamp,
                        m.canvas().light());
            }
            case BLACK_WING_MOON_FLASH -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.DEMON, 0xFF4A5A,
                        u * t.duration, m.canvas().light());
                else {
                    vec(m.origin(), P1);
                    vec(m.at(0, 0, len), P2);
                    KitShapes.moonFlash(m.canvas(), P1, P2, u * t.duration, m.canvas().light());
                }
            }
            case EXPLOSION_CARDS -> {
                if (tell) KitShapes.cardFan(m.canvas(), frame(m, 0, 0, 0), u, u * t.duration, m.canvas().light());
                else KitShapes.cardBlast(m.canvas(), frame(m, 0, 0, 0), z, u * t.duration, t.stamp, m.canvas().light());
            }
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
            case OPEN_GATE_LEO -> {
                if (tell) com.arcaneguilds.magic.client.fx.Step14Shapes.celestialGate(m.canvas(), frame(m, 0, -1.4, 0),
                        u, u * t.duration, 0xF4D03F, m.canvas().light());
                else {
                    vec(m.origin(), P1);
                    vec(m.at(0, 0, len), P2);
                    com.arcaneguilds.magic.client.fx.Step14Shapes.leoStrike(m.canvas(), P1, P2, u, u * t.duration,
                            m.canvas().light());
                }
            }
            case OPEN_GATE_AQUARIUS -> {
                if (tell) com.arcaneguilds.magic.client.fx.Step14Shapes.celestialGate(m.canvas(), frame(m, 0, -1.4, 0),
                        u, u * t.duration, 0x3FAAFF, m.canvas().light());
                else com.arcaneguilds.magic.client.fx.Step14Shapes.aquariusWave(m.canvas(), frame(m, 0, 0, 0),
                        Math.max(2, t.size), u * t.duration, t.duration, m.canvas().light());
            }
            case SOLID_SCRIPT_FIRE -> com.arcaneguilds.magic.client.fx.Step14Shapes.scriptFire(m.canvas(),
                    frame(m, 0, 0, 0), tell, z, u, u * t.duration, m.canvas().light());
            case SOLID_SCRIPT_GUARD -> {
                if (!tell) com.arcaneguilds.magic.client.fx.Step14Shapes.scriptGuard(m.canvas(),
                        frame(m, 0, -1.4, 0), t.size, 2.8, u * t.duration, t.duration, m.canvas().light());
            }
            case DARK_ECRITURE_PAIN -> com.arcaneguilds.magic.client.fx.Step14Shapes.ecriturePain(m.canvas(),
                    frame(m, 0, tell ? 0 : -.8, 0), tell, u * t.duration, t.duration, m.canvas().light());
            case DARK_ECRITURE_REFLECTION -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.RUNE, 0xE8D7FF,
                        u * t.duration, m.canvas().light());
                else com.arcaneguilds.magic.client.fx.Step14Shapes.ecritureReflection(m.canvas(), frame(m, 0, 0, 0),
                        Math.max(1.2, t.size), u * t.duration, t.duration, m.canvas().light());
            }
            case ANIMAL_SOUL_CAT -> {
                if (tell) form(m, t.move, true);
                else {
                    vec(m.origin(), P1);
                    vec(m.at(0, 0, len), P2);
                    com.arcaneguilds.magic.client.fx.Step14Shapes.catSlash(m.canvas(), P1, P2, u * t.duration,
                            m.canvas().light());
                }
            }
            case ANIMAL_SOUL_PENGUIN -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.ANIMAL, 0xFFFFFF,
                        u * t.duration, m.canvas().light());
                else com.arcaneguilds.magic.client.fx.Step14Shapes.penguinSlam(m.canvas(), frame(m, 0, -.3, 0),
                        Math.max(2, t.size), com.arcaneguilds.magic.Casting.PENGUIN_DELAY, u * t.duration, t.duration,
                        m.canvas().light());
            }
            case LINE_FORMATION -> com.arcaneguilds.magic.client.fx.Step14Shapes.lineFormation(m.canvas(),
                    frame(m, 0, 0, 0), tell, z, u, u * t.duration, m.canvas().light());
            case X_FORMATION -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.SEITH, 0xD4FFE9,
                        u * t.duration, m.canvas().light());
                else com.arcaneguilds.magic.client.fx.Step14Shapes.xFormation(m.canvas(), frame(m, 0, 0, 0),
                        Math.max(1.2, t.size), u * t.duration, t.duration, m.canvas().light());
            }
            case GROUND_SHATTERING_WAVE -> com.arcaneguilds.magic.client.fx.Step14Shapes.groundWave(m.canvas(),
                    frame(m, 0, tell ? -1.4 : 0, 0), tell, u, u * t.duration, t.duration, m.canvas().light());
            case FIVE_LAYERED_SACRED_SONG -> com.arcaneguilds.magic.client.fx.Step14Shapes.sacredSong(m.canvas(),
                    frame(m, 0, tell ? -1.4 : 0, 0), Math.max(2, t.size), tell, u, u * t.duration,
                    m.canvas().light());
            case ICE_MAKE_EAGLE -> {
                vec(m.origin(), P1);
                vec(m.at(0, 0, tell ? 2 : len), P2);
                com.arcaneguilds.magic.client.fx.Step14Shapes.iceEagles(m.canvas(), P1, P2, tell, u, u * t.duration,
                        m.canvas().light());
            }
            case ICE_MAKE_SNOW_DRAGON -> {
                if (tell) MoveShapes.laneMarker(m.canvas(), frame(m, 0, 0, 0), 1.6, .8, Move.ICE_MAKE_SNOW_DRAGON.range,
                        -1.5, SchoolFx.DYNAMIC_ICE_MAKE.primary, (float) (.3 + .5 * u));
                else com.arcaneguilds.magic.client.fx.Step14Shapes.snowDragon(m.canvas(), frame(m, 0, 0, 0), z,
                        u * t.duration, m.canvas().light());
            }
            case UNDRAWN_SLICE_KATA -> {
                vec(m.origin(), P1);
                vec(m.at(0, 0, len), P2);
                com.arcaneguilds.magic.client.fx.Step14Shapes.sliceKata(m.canvas(), P1, P2, tell, u * t.duration,
                        m.canvas().light());
            }
            case GRAVITY_CHANGE -> {
                if (tell) MoveShapes.handCrescent(m.canvas(), frame(m, 0, 0, 0), Materials.GRAVITY, 0xF5EEF8,
                        u * t.duration, m.canvas().light());
                else com.arcaneguilds.magic.client.fx.Step14Shapes.gravityChange(m.canvas(), frame(m, 0, -.3, 0),
                        Math.max(2, t.size), u * t.duration, t.duration, m.canvas().light());
            }
            case ALTAIRIS -> com.arcaneguilds.magic.client.fx.Step14Shapes.altairis(m.canvas(), frame(m, 0, 0, 0),
                    tell, z, u * t.duration, m.canvas().light());
            case GRAND_CHARIOT -> com.arcaneguilds.magic.client.fx.Step14Shapes.grandChariot(m.canvas(),
                    frame(m, 0, tell ? -1.4 : 0, 0), Math.max(2, t.size), tell ? u * 10 : u * t.duration,
                    com.arcaneguilds.magic.Casting.CHARIOT_DELAY, m.canvas().light());
        }
    }
}
