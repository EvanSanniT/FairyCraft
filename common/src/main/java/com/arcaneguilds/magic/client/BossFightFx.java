package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.quest.BossParts;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * What a fight against a boss with {@link BossParts} shows: a small name and bar on each part, the Jupiter cannon over
 * the Phantom Lord summit with its lacrima cores, falling stars, and a slippery floor. The server says what is going on
 * twice a second; a fight it no longer talks about is gone.
 */
final class BossFightFx {
    private BossFightFx() {}

    private static final int FORGET = 60, SHOT = 30, VIOLET = 0xB77BFF, PALE = 0xF1E2FF, GOLD = 0xFFD24A;
    private static final FxPose POSE = new FxPose();
    private static final double[] N = new double[3], UP = {0, 1, 0};
    private static final FxParticles.Style SPARKS = new FxParticles.Style(SchoolFx.EARTH, .16, .9, .1, .012f, .92f, .13f, 12, 26, Sprite.GLINT, 0xFFFFFF);

    private record Star(Vec3 at, double born, int ticks) {}

    private static final List<Star> STARS = new ArrayList<>();
    private static CompoundTag fight, shot;
    private static double heard, shotAt;
    private static int ticks;
    private static Vec3 slide = Vec3.ZERO;

    static void receive(CompoundTag t) {
        switch (t.getString("phase")) {
            case "boss_fight" -> {
                fight = t;
                heard = ticks;
            }
            case "boss_star" -> STARS.add(new Star(new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), ticks, t.getInt("ticks")));
            case "boss_spark" -> spray(new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), 40, GOLD);
            default -> {
                shot = t;
                shotAt = ticks;
                var at = muzzle(t);
                spray(at, t.getBoolean("burst") ? 90 : 40, t.getBoolean("burst") ? 0xFFB45A : VIOLET);
            }
        }
    }

    static void clear() {
        fight = shot = null;
        STARS.clear();
        slide = Vec3.ZERO;
    }

    static boolean idle() {
        return fight == null && shot == null && STARS.isEmpty();
    }

    static void tick(Minecraft mc) {
        ticks++;
        if (fight != null && ticks - heard > FORGET) fight = null;
        if (shot != null && ticks - shotAt > SHOT) shot = null;
        STARS.removeIf(s -> {
            if (ticks - s.born < s.ticks) return false;
            spray(s.at.add(0, .3, 0), 30, GOLD);
            return ticks - s.born > s.ticks + 8;
        });
        slide(mc);
    }

    /** Frozen Floor: a mage keeps most of the way they were going, as on ice. Only their own game moves them. */
    private static void slide(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        Vec3 v = p.getDeltaMovement();
        if (fight != null && fight.getBoolean("ice") && p.onGround() && !p.getAbilities().flying && !p.isPassenger())
            p.setDeltaMovement(v.x * .25 + slide.x * .73, v.y, v.z * .25 + slide.z * .73);
        slide = p.getDeltaMovement();
    }

    private static void spray(Vec3 at, int count, int rgb) {
        var mc = Minecraft.getInstance();
        MagicFx.PARTICLES.burst(SPARKS, LedgerEffects.low() ? count / 3 : count, at.x, at.y, at.z, 0, .5, 0,
                mc.gameRenderer.getMainCamera().getPosition().distanceTo(at), at.hashCode(), at.hashCode(), true, true, rgb);
    }

    private static Vec3 muzzle(CompoundTag t) {
        return new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
    }

    // ------------------------------------------------------------------ names and bars

    static void labels(PoseStack pose, Vec3 camera, float partial) {
        if (!AdFilm.labels) return;
        var mc = Minecraft.getInstance();
        if (fight == null || mc.level == null || !(mc.level.getEntity(fight.getInt("foe")) instanceof LivingEntity foe)) return;
        var parts = fight.getList("parts", Tag.TAG_COMPOUND);
        var buffers = mc.renderBuffers().bufferSource();
        buffers.endBatch();                                     // the boss first, so its body doesn't cover the names
        float yaw = Mth.rotLerp(partial, foe.yBodyRotO, foe.yBodyRot);
        for (int i = 0; i < parts.size(); i++) {
            var t = parts.getCompound(i);
            if (t.getBoolean("broken")) continue;
            Vec3 at = place(t, foe, yaw, partial).subtract(camera);
            double far = at.length();
            if (far > 40 || far < 1) continue;
            float left = t.getFloat("left");
            int rgb = t.getBoolean("core") ? 0xD9A6FF : 0xFFDF8A;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            float s = (float) (.0032 * Math.max(4, far));
            pose.scale(s, -s, s);
            String name = t.getString("title");
            var m = pose.last().pose();
            float half = mc.font.width(name) / 2f;
            mc.font.drawInBatch(name, -half, -5, 0xFF000000 | rgb, false, m, buffers, Font.DisplayMode.SEE_THROUGH, 0x90150F1E, MeshFx.FULL_BRIGHT);
            int bars = 20, full = Math.max(1, Math.round(left * bars));
            float x = -mc.font.width("|".repeat(bars)) / 2f;
            mc.font.drawInBatch("|".repeat(full), x, 5, 0xFF000000 | rgb, false, m, buffers, Font.DisplayMode.SEE_THROUGH, 0, MeshFx.FULL_BRIGHT);
            mc.font.drawInBatch("|".repeat(bars - full), x + mc.font.width("|".repeat(full)), 5, 0xFF55485F, false, m, buffers,
                    Font.DisplayMode.SEE_THROUGH, 0, MeshFx.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static Vec3 place(CompoundTag t, LivingEntity foe, float yaw, float partial) {
        return new BossParts.Part("", "", t.getDouble("side"), t.getDouble("up"), t.getDouble("front"), 0, 0, null, false)
                .at(foe.getPosition(partial), foe.getBbWidth(), foe.getBbHeight(), yaw);
    }

    // ------------------------------------------------------------------ shapes

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        double now = ticks + partial;
        for (var s : STARS) star(canvas, s, camera, now);
        if (fight != null && fight.contains("cannon")) cannon(canvas, fight.getCompound("cannon"), camera, now, partial);
        if (shot != null) shot(canvas, camera, now);
    }

    private static void star(FxCanvas canvas, Star s, Vec3 camera, double now) {
        double u = (now - s.born) / s.ticks;
        Vec3 land = s.at.subtract(camera);
        if (u >= 1) {
            double out = Math.min(1, (u - 1) * s.ticks / 8);
            Impacts.ring(land.x, land.y + .15, land.z, .4 + 2.2 * out, .3, GOLD, (float) (.6 * (1 - out)), canvas.glow());
            return;
        }
        double high = 11 * (1 - u) + .4;
        Vec3 at = land.add(high * .35, high, high * .15), tail = at.add(1.4, 4, .6);
        POSE.origin(at.x, at.y, at.z).aim(-at.x, -at.y, -at.z).roll(now * .35).scale(.85, .85, .35);
        var mesh = Primitives.star(5, .45);
        MeshFx.body(mesh, POSE, Materials.Tile.WHITE, 0xFFFFE27A, 0xFFF0A93A, MeshFx.FULL_BRIGHT, canvas.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.03f, POSE), Materials.INK, canvas.ink());
        POSE.scale(1.15, 1.15, .5);
        MeshFx.glow(mesh, POSE, Materials.argb(.3f, GOLD), canvas.glow());
        Trails.beam(at.x, at.y, at.z, tail.x, tail.y, tail.z, .35, Materials.argb(.45f, GOLD), canvas.glow());
    }

    /** The way the gun looks: down over the middle of the summit. */
    private static final Vec3 DOWN = new Vec3(0, -4.5, 13).normalize();

    private static void cannon(FxCanvas canvas, CompoundTag c, Vec3 camera, double now, float partial) {
        Vec3 at = muzzle(c).subtract(camera);
        boolean charging = c.getBoolean("charging");
        double charge = charging ? Math.clamp((c.getInt("age") + now - heard) / c.getInt("full"), 0, 1) : 0;
        canvas.light(MeshFx.FULL_BRIGHT);
        tube(canvas, at, DOWN, 12, -12, 2.5, .9, BARREL);
        tube(canvas, at, DOWN, 1.6, -1.5, 3, 1.06, RIM);
        tube(canvas, at, DOWN, 1, -5.4, 2.85, 1, RIM);
        tube(canvas, at, DOWN, 1.4, -11.4, 3.2, 1, RIM);
        tube(canvas, at, DOWN, .1, .05, 2.3, 1, BORE);
        // it hangs between the two towers
        Vec3 side = new Vec3(1, 0, 0), mount = at.add(DOWN.scale(-6));
        tube(canvas, mount, side, 16, -8, .7, 1, BARREL);
        if (!charging) return;
        double beat = 1 + .08 * Math.sin(now * (.3 + charge * .7));
        LedgerEffects.set(N, DOWN);
        for (int i = 0; i < 3; i++) {
            Vec3 s = at.add(DOWN.scale(.4 + i * 1.1));
            if (charge > i * .3) Seals.draw(SchoolFx.SCRIPT_MAGIC, s.x, s.y, s.z, N, UP, (3 + i * .9) * beat, 20 + now % 1000 * .5, Seals.Mode.CAST, canvas.seal(), canvas.sealGlow());
        }
        Vec3 ball = at.add(DOWN.scale(1.2));
        POSE.origin(ball.x, ball.y, ball.z).aim(0, 0, 1).scale((.4 + charge * 2.2) * beat);
        MeshFx.glow(Primitives.sphere(1, 2), POSE, Materials.argb(.75f, PALE), canvas.glow());
        POSE.scale((.7 + charge * 3) * beat);
        MeshFx.glow(Primitives.sphere(1, 2), POSE, Materials.argb(.35f, VIOLET), canvas.glow());
        var level = Minecraft.getInstance().level;
        for (int id : c.getIntArray("cores")) {
            var e = level == null ? null : level.getEntity(id);
            if (!(e instanceof LivingEntity core)) continue;
            Vec3 mid = core.getPosition(partial).add(0, 1 + .1 * Math.sin(now * .12 + id), 0).subtract(camera);
            Trails.beam(mid.x, mid.y, mid.z, ball.x, ball.y, ball.z, .1 + .06 * Math.sin(now * .5 + id), Materials.argb(.5f, VIOLET), canvas.glow());
            float left = core.getHealth() / core.getMaxHealth();
            double shake = core.hurtTime > 0 ? .08 * Math.sin(now * 3) : 0;
            crystal(canvas, mid.add(shake, 0, shake), .55, 1.9, now * .05, left);
            Impacts.ring(mid.x, mid.y - .2, mid.z, .95, .12, VIOLET, .6f, canvas.glow());
        }
    }

    private static final Materials.Material BARREL = new Materials.Material("jupiter", Materials.Tile.IRON, 0x7D7A92, 0x3A3650, 0xB77BFF, 1f, .03f),
            RIM = new Materials.Material("jupiter_rim", Materials.Tile.IRON, 0xB59AE0, 0x5B3F8F, 0xB77BFF, 1f, .03f),
            BORE = new Materials.Material("jupiter_bore", Materials.Tile.WHITE, 0x1B1428, 0x0E0A16, 0xB77BFF, 1f, .03f);

    private static void tube(FxCanvas canvas, Vec3 muzzle, Vec3 way, double length, double from, double radius, double taper, Materials.Material m) {
        Vec3 o = muzzle.add(way.scale(from));
        POSE.origin(o.x, o.y, o.z).aim(way.x, way.y, way.z).scale(radius, radius, length);
        var mesh = Primitives.prism(12, taper);
        MeshFx.body(mesh, POSE, m, canvas.light(), canvas.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.03f, POSE), Materials.INK, canvas.ink());
    }

    /** A lacrima that goes darker and redder with every hit it took. */
    private static void crystal(FxCanvas canvas, Vec3 mid, double radius, double height, double turn, float left) {
        int lit = mix(0xFF7A8A, 0xD9B8FF, left), shade = mix(0x8A2348, 0x7A46C9, left);
        POSE.origin(mid.x, mid.y - height / 2, mid.z).axes(new double[] {Math.cos(turn), 0, Math.sin(turn)},
                new double[] {-Math.sin(turn), 0, Math.cos(turn)}, new double[] {0, 1, 0}).scale(1);
        var mesh = Primitives.crystal(height, radius, 6);
        MeshFx.body(mesh, POSE, Materials.Tile.ICE, 0xFF000000 | lit, 0xFF000000 | shade, MeshFx.FULL_BRIGHT, canvas.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.028f, POSE), Materials.INK, canvas.ink());
        POSE.scale(1.12);
        MeshFx.glow(mesh, POSE, Materials.argb(.22f, lit), canvas.glow());
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round(((a >> s) & 255) + (((b >> s) & 255) - ((a >> s) & 255)) * t) << s;
        return out;
    }

    private static void shot(FxCanvas canvas, Vec3 camera, double now) {
        double age = now - shotAt, fade = Math.clamp(1 - age / SHOT, 0, 1);
        Vec3 at = muzzle(shot).subtract(camera);
        if (shot.getBoolean("burst")) {
            for (int i = 0; i < 3; i++) Impacts.ring(at.x, at.y - i * .8, at.z, 1 + age * (.35 + i * .1), 1, 0xFFB45A, (float) fade * .8f, canvas.glow());
            POSE.origin(at.x, at.y, at.z).aim(0, 0, 1).scale(1.5 + age * .15);
            MeshFx.glow(Primitives.sphere(1, 2), POSE, Materials.argb((float) fade * .5f, 0xFFD9A0), canvas.glow());
            return;
        }
        Vec3 end = at.add(DOWN.scale(26));
        Trails.layeredBeam(at.x, at.y, at.z, end.x, end.y, end.z, 3 * fade, PALE, VIOLET, false, (long) (age / 2), 10, canvas.glow());
    }
}
