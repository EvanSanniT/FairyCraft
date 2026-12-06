package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.Move;
import com.mojang.blaze3d.vertex.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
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
    }

    static void tick() {
        var level = Minecraft.getInstance().level;
        if (level != world) {
            tracks.clear();
            world = level;
        }
        if (level != null) tracks.removeIf(t -> level.getGameTime() - t.start >= t.duration);
    }

    static boolean hasForm(int owner, Move m) {
        return tracks.stream()
                .anyMatch(t -> t.owner == owner && t.phase.equals("form") && t.move == m);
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
        if (phase.equals("end") || phase.equals("form") || phase.equals("guard"))
            tracks.removeIf(t -> t.owner == owner && t.move == m);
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
                        level.getGameTime());
        if (tracks.stream()
                .anyMatch(
                        v ->
                                v.owner == owner
                                        && v.stamp == t.stamp
                                        && v.phase.equals(phase)
                                        && v.move == m
                                        && v.b.equals(b))) return;
        if (tracks.size() >= 256) tracks.remove(0);
        tracks.add(t);
    }

    // A local basis in metres. Each rod is a tapered four-sided solid with a lit face and two
    // shaded faces.
    private record Mesh(
            VertexConsumer out,
            PoseStack.Pose pose,
            Vec3 origin,
            Vec3 right,
            Vec3 up,
            Vec3 forward) {
        Vec3 at(double x, double y, double z) {
            return origin.add(right.scale(x)).add(up.scale(y)).add(forward.scale(z));
        }

        void vertex(Vec3 v, int color) {
            out.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(color);
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            vertex(a, color);
            vertex(b, color);
            vertex(c, color);
            vertex(d, color);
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
            Vec3 a = at(x, y, z), b = at(u, v, w), axis = b.subtract(a).normalize();
            Vec3
                    side =
                            axis.cross(
                                            Math.abs(axis.y) > 0.9
                                                    ? new Vec3(1, 0, 0)
                                                    : new Vec3(0, 1, 0))
                                    .normalize(),
                    other = axis.cross(side);
            Vec3[] sides = {side, other, side.scale(-1), other.scale(-1)};
            for (int i = 0; i < 4; i++) {
                var p = sides[i];
                var q = sides[(i + 1) % 4];
                int shade = i % 2 == 0 ? color : (color & 0xff000000) | ((color & 0x00fefefe) >> 1);
                quad(
                        a.add(p.scale(radius)),
                        a.add(q.scale(radius)),
                        b.add(q.scale(tip)),
                        b.add(p.scale(tip)),
                        shade);
            }
        }
    }

    private static Mesh basis(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 dir) {
        Vec3 f = dir.normalize();
        if (f.lengthSqr() < 0.5) f = new Vec3(0, 0, 1);
        Vec3 right = f.cross(new Vec3(0, 1, 0)).normalize();
        if (right.lengthSqr() < 0.1) right = new Vec3(1, 0, 0);
        return new Mesh(out, pose, a, right, right.cross(f).normalize(), f);
    }

    public static void world(PoseStack pose, Vec3 camera, float partial) {
        if (tracks.isEmpty() && !LookBench.active()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var buffer = mc.renderBuffers().bufferSource();
        var rt = RenderType.debugQuads();
        var out = buffer.getBuffer(rt);
        for (var t : tracks) {
            Entity owner = level.getEntity(t.owner);
            Vec3 a = t.a, dir = t.b.subtract(a);
            if (t.phase.equals("form") || t.phase.equals("tell")) {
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
            double age = Math.max(0, level.getGameTime() - t.start + partial),
                    progress = Math.min(1, age / t.duration);
            var mesh =
                    basis(
                            out,
                            pose.last(),
                            a.subtract(camera),
                            t.move == Move.IRON_ROCK_SPIKES && t.phase.equals("strike")
                                    ? new Vec3(0, 0, 1)
                                    : dir);
            if (t.phase.equals("tell")
                    && t.move == Move.ICE_MAKE_SHIELD
                    && owner instanceof net.minecraft.world.entity.player.Player player) {
                var surface = IceGuard.aim(player, age >= 9);
                if (surface == null) continue;
                mesh = basis(out, pose.last(), surface.center().subtract(camera), surface.normal());
                drawGuard(mesh, surface.radius(), true);
                continue;
            }
            if (t.phase.equals("tell") && t.move == Move.IRON_ROCK_SPIKES) {
                mesh = basis(out, pose.last(), t.b.subtract(camera), new Vec3(0, 0, 1));
            }
            if (t.phase.equals("form")) form(mesh, t.move, false);
            else draw(mesh, t, progress, dir.length());
        }
        if (LookBench.active()) {
            preview(out, pose.last(), camera);
            LookBench.rendered();
        }
        buffer.endBatch(rt);
    }

    // Sample the legacy meshes with an independent clock and a stationary test caster.
    private static void preview(VertexConsumer out, PoseStack.Pose pose, Vec3 camera) {
        Move move = LookBench.move();
        int age = LookBench.age();
        Vec3 forward = new Vec3(0, 0, 1);
        Vec3 feet = new Vec3(.5, 0, .5);
        Vec3 eye = feet.add(0, 1.62, 0);
        boolean tell = age < move.tell;
        String phase = tell ? "tell" : "strike";
        int elapsed = tell ? age : age - move.tell;
        int duration = tell ? move.tell : BenchTimeline.duration(move);
        if (elapsed >= duration) return;
        Vec3 origin = tell ? eye.add(0, -.18, .7) : eye;
        double range = move.range;
        if (move == Move.ICE_MAKE_SHIELD) {
            var mesh = basis(out, pose, feet.add(0, 1.05, 1.6).subtract(camera), forward);
            drawGuard(mesh, age >= 9 ? 1.3 : .8, tell);
            return;
        }
        if (!tell && (move == Move.SATAN_SOUL || move == Move.BEAST_ARM_IRON_BULL)) {
            form(basis(out, pose, feet.subtract(camera), forward), move, false);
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
                        basis(out, pose, start.subtract(camera), delta),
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
                    basis(out, pose, origin.subtract(camera), direction),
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
        for (var t : tracks)
            if (t.owner == mc.player.getId() && t.phase.equals("form")) {
                var mesh =
                        basis(
                                buffer.getBuffer(RenderType.debugQuads()),
                                pose.last(),
                                new Vec3(
                                        mc.player.getMainArm()
                                                        == net.minecraft.world.entity.HumanoidArm
                                                                .RIGHT
                                                ? 0.29
                                                : -0.29,
                                        -0.31,
                                        -0.54),
                                new Vec3(0, 0, -1));
                form(mesh, t.move, true);
            }
    }

    private static void form(Mesh m, Move move, boolean first) {
        if (move == Move.BEAST_ARM_IRON_BULL || first) {
            double x = first ? 0 : 0.39, y = first ? 0 : 1.43, z = first ? 0 : 0.03;
            int plate = move == Move.BEAST_ARM_IRON_BULL ? 0xff838491 : 0xff914984;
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

    private static void drawGuard(Mesh m, double r, boolean tell) {
        double h = IceGuard.HEIGHT;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, b = (i + 1) * Math.PI / 6, c = (a + b) / 2;
            var root = m.at(0, 0, 0);
            var left = m.at(Math.cos(a) * r * .87, Math.sin(a) * h * .87, 0);
            var tip = m.at(Math.cos(c) * r, Math.sin(c) * h, .09);
            var right = m.at(Math.cos(b) * r * .87, Math.sin(b) * h * .87, 0);
            m.quad(
                    root,
                    left,
                    tip,
                    right,
                    tell ? 0x9076bedb : i % 2 == 0 ? 0xcc9ae8f7 : 0xcc5fbbde);
        }
    }

    private static void draw(Mesh m, Track t, double u, double len) {
        boolean tell = t.phase.equals("tell");
        boolean lowFx = low();
        double z = tell ? 0 : len * u;
        switch (t.move) {
            case ICE_MAKE_SHIELD -> {
                drawGuard(m, t.size, tell);
            }
            case WATER_SLICER -> {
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
                double d = tell ? .28 : Math.min(1.5, z);
                m.rod(0, 0, z - d, 0, 0, z, .045, .19, 0xff9a37c0);
                m.rod(0, 0, z - .12, 0, 0, z + .19, .12, .02, 0xffffd087);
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
                    double d = tell ? .6 : len, px = 0, py = 0;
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
                } else m.rod(0, 0, 0, 0, 0, len, .12, .02, 0xfff0ba88);
            }
            case BEAST_ARM_IRON_BULL, SATAN_SOUL -> form(m, t.move, true);
            case SOUL_EXTINCTOR -> {
                double r = tell ? .12 + u * .25 : .34;
                m.rod(0, 0, z - r, 0, 0, z, .035, r, 0xff723963);
                m.rod(0, 0, z, 0, 0, z + r, r, .035, 0xffc582ae);
            }
        }
    }
}
