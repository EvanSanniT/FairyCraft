package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.FxParticles.Style;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Grand entrances: what appears where a mage arrives (docs/magic/grand-entrances.md). */
final class EntranceFx {
    private EntranceFx() {}

    static final int LENGTH = 56;
    /** When the star hits the ground, and when the egg breaks. */
    private static final int STAR = 9, CRACK = 16;
    private static final double[] UP = {0, 1, 0}, NORTH = {0, 0, 1};

    private record Show(int owner, SpellStyles.Style style, Vec3 at, float yaw, int born) {}

    private static final List<Show> SHOWS = new ArrayList<>();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Level world;
    private static int ticks;

    static void receive(CompoundTag t) {
        play(t.getInt("owner"), t.getString("entrance"), new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), t.getFloat("yaw"));
    }

    static void play(int owner, String id, Vec3 at, float yaw) {
        var mc = Minecraft.getInstance();
        var style = SpellStyles.get(id);
        if (style == null || mc.level == null || !StyleFx.others() && (mc.player == null || mc.player.getId() != owner)) return;
        SHOWS.removeIf(s -> s.owner == owner);
        if (SHOWS.size() < 24) SHOWS.add(new Show(owner, style, at, yaw, ticks));
    }

    static boolean idle() {
        return SHOWS.isEmpty();
    }

    // ------------------------------------------------------------------ what flies about

    private static Style style(Sprite sprite, double speed, double spread, double up, float gravity, float drag, float size, int least, int most) {
        return new Style(SchoolFx.HEAVENLY_BODY, speed, spread, up, gravity, drag, size, least, most, sprite, 0xFFFFFF);
    }

    private static final Style SPARKS = style(Sprite.SPARK, .26, 1, .2, .008f, .88f, .3f, 14, 24), BOLTS = style(Sprite.BOLT, .12, 1, .2, 0, .9f, .6f, 8, 14),
            GLINTS = style(Sprite.GLINT, .05, .5, 1, -.002f, .95f, .24f, 18, 30), STARS = style(Sprite.STAR, .22, .9, .5, .01f, .92f, .34f, 22, 36),
            PETALS = style(Sprite.PETAL, .15, .3, .3, -.001f, .94f, .36f, 26, 42), COINS = style(Sprite.COIN, .06, .8, -1, .02f, .98f, .34f, 26, 40),
            SHARDS = style(Sprite.SHARD, .26, 1, .5, .016f, .9f, .42f, 16, 28), FLAKES = style(Sprite.FLAKE, .1, 1, .3, .002f, .93f, .32f, 24, 40),
            FEATHERS = style(Sprite.FEATHER, .2, 1, .6, .004f, .89f, .42f, 34, 54), DUST = style(Sprite.CLOUD, .12, 1, .1, 0, .9f, .4f, 12, 22);

    private static void burst(Show s, Style style, int count, Vec3 at, Vec3 way, int rgb) {
        var mc = Minecraft.getInstance();
        if (LedgerEffects.low()) count = Math.max(1, count / 3);
        MagicFx.PARTICLES.burst(style, count, at.x, at.y, at.z, way.x, way.y, way.z, mc.gameRenderer.getMainCamera().getPosition().distanceTo(at), s.owner, s.born * 31L + ticks,
                mc.player != null && mc.player.getId() == s.owner, false, rgb);
    }

    private static void sound(Show s, SoundEvent what, float volume, float pitch) {
        world.playLocalSound(s.at.x, s.at.y + 1, s.at.z, what, SoundSource.PLAYERS, volume, pitch, false);
    }

    private static int colour(Show s) {
        var paint = StyleFx.paint(s.owner);
        return paint == null ? s.style.mid() : paint.mid();
    }

    static void tick(Minecraft mc) {
        ticks++;
        if (mc.level != world) {
            world = mc.level;
            SHOWS.removeIf(s -> ticks - s.born > 1);
        }
        SHOWS.removeIf(s -> ticks - s.born > LENGTH);
        if (world != null) for (var s : SHOWS) beat(s, ticks - s.born - 1);
    }

    private static void beat(Show s, int t) {
        Vec3 at = s.at, body = at.add(0, 1, 0), up = new Vec3(0, 1, 0);
        int rgb = colour(s);
        switch (s.style.shape()) {
            case "lightning" -> {
                if (t == 0 || t == 6 || t == 11) {
                    burst(s, BOLTS, 8, body, Vec3.ZERO, rgb);
                    burst(s, SPARKS, 16, at.add(0, .2, 0), up, t == 6 ? 0xFFFFFF : rgb);
                    ImpactFx.ring(at.add(0, .1, 0), 2 + t * .2, rgb);
                }
                if (t == 0) sound(s, SoundEvents.LIGHTNING_BOLT_IMPACT, .5f, 1.1f);
                if (t == 4) sound(s, SoundEvents.LIGHTNING_BOLT_THUNDER, .25f, 1.3f);
            }
            case "circle" -> {
                if (t == 0) sound(s, SoundEvents.BEACON_ACTIVATE, .7f, 1.5f);
                if (t < 34 && t % 2 == 0) {
                    double a = t * .9;
                    burst(s, GLINTS, 2, at.add(Math.cos(a) * 1.4, Math.min(2.1, t * .08), Math.sin(a) * 1.4), up, t % 4 == 0 ? 0xFFFFFF : rgb);
                }
                if (t == 34) {
                    burst(s, SPARKS, 22, at.add(0, 2, 0), Vec3.ZERO, rgb);
                    sound(s, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4f);
                }
            }
            case "star" -> {
                if (t == 0) sound(s, SoundEvents.FIREWORK_ROCKET_LAUNCH, .8f, .6f);
                if (t < STAR) burst(s, STARS, 2, fall(at, t), up, 0xFFF3C0);
                if (t == STAR) {
                    for (int i = 0; i < 3; i++) ImpactFx.ring(at.add(0, .1, 0), 1.8 + i * 1.4, i == 1 ? 0xFFFFFF : rgb);
                    burst(s, STARS, 30, at.add(0, .3, 0), up, rgb);
                    burst(s, SPARKS, 34, at.add(0, .3, 0), up, 0xFFFFFF);
                    burst(s, DUST, 14, at.add(0, .2, 0), Vec3.ZERO, 0xE8E0D0);
                    sound(s, SoundEvents.GENERIC_EXPLODE.value(), .45f, 1.3f);
                    sound(s, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2f);
                }
                if (t > STAR && t < 44 && t % 3 == 0) burst(s, GLINTS, 2, at.add(Math.cos(t * 2.4) * 1.6, .1, Math.sin(t * 2.4) * 1.6), up, rgb);
            }
            case "blossom" -> {
                if (t < 24 && t % 2 == 0) for (int arm = 0; arm < 4; arm++) {
                    double a = arm * Math.PI / 2 + t * .32, far = 1.5 - t * .02;
                    burst(s, PETALS, 3, at.add(Math.cos(a) * far, .1 + t * .09, Math.sin(a) * far), new Vec3(-Math.sin(a), .4, Math.cos(a)), arm % 2 == 0 ? rgb : 0xFFE4EF);
                }
                if (t % 8 == 0 && t < 24) sound(s, SoundEvents.CHERRY_LEAVES_BREAK, 1, .7f + t * .02f);
                if (t == 24) burst(s, PETALS, 30, at.add(0, 2.2, 0), up, rgb);
            }
            case "riches" -> {
                if (t < 30 && t % 2 == 0) {
                    double a = t * 2.4, far = .3 + t % 7 * .2;
                    burst(s, COINS, 4, at.add(Math.cos(a) * far, 4.4, Math.sin(a) * far), new Vec3(0, -1, 0), t % 4 == 0 ? 0xFFE98A : rgb);
                }
                if (t < 34 && t % 5 == 2) sound(s, SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, .8f + t * .02f);
                if (t == 32) {
                    burst(s, GLINTS, 14, body, up, 0xFFFFFF);
                    sound(s, SoundEvents.PLAYER_LEVELUP, .5f, 1.4f);
                }
            }
            case "glacier" -> {
                if (t == 0) sound(s, SoundEvents.PLAYER_HURT_FREEZE, .8f, .8f);
                if (t < 24 && t % 3 == 0) burst(s, FLAKES, 4, body, up, 0xE8F8FF);
                if (t == 26) {
                    burst(s, SHARDS, 40, body, Vec3.ZERO, rgb);
                    burst(s, FLAKES, 24, body, up, 0xFFFFFF);
                    ImpactFx.ring(at.add(0, .1, 0), 3, rgb);
                    sound(s, SoundEvents.GLASS_BREAK, .9f, .9f);
                }
            }
            case "front_door" -> {
                if (t == 0) {
                    burst(s, DUST, 16, at.add(0, .2, 0), Vec3.ZERO, 0xE8E0D0);
                    sound(s, SoundEvents.WOOD_PLACE, 1, .6f);
                }
                if (t == 8) sound(s, SoundEvents.WOODEN_DOOR_OPEN, 1, .8f);
                if (t == 38) sound(s, SoundEvents.WOODEN_DOOR_CLOSE, 1, .8f);
                if (t == 48) burst(s, DUST, 18, body, Vec3.ZERO, 0xFFF6E0);
            }
            case "hatchling" -> {
                if (t == 4 || t == 10) sound(s, SoundEvents.TURTLE_EGG_CRACK, 1, .8f);
                if (t == CRACK) {
                    burst(s, FEATHERS, 34, body, up, 0xFFF8EC);
                    burst(s, FEATHERS, 10, body, up, 0xFFD23C);
                    ImpactFx.ring(at.add(0, .1, 0), 2.6, 0xFFE9A0);
                    sound(s, SoundEvents.TURTLE_EGG_HATCH, 1, .7f);
                    sound(s, SoundEvents.CHICKEN_AMBIENT, .8f, 1.2f);
                }
            }
            default -> {}
        }
    }

    /** The star on its way down, from high up and a little behind. */
    private static Vec3 fall(Vec3 at, double t) {
        double left = 1 - Math.min(1, t / STAR);
        return at.add(left * 11, left * 34 + .4, left * 7);
    }

    // ------------------------------------------------------------------ what stands and shines

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (SHOWS.isEmpty() || world == null) return;
        var mc = Minecraft.getInstance();
        for (var s : SHOWS) {
            Vec3 p = s.at.subtract(camera);
            if (!FxBudget.inRange(p.length())) continue;
            double t = ticks - s.born - 1 + partial;
            // through one's own eyes a light this close would hide the whole screen
            double soft = mc.player != null && mc.player.getId() == s.owner && mc.options.getCameraType().isFirstPerson() ? .3 : 1;
            int rgb = colour(s);
            canvas.light(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
            switch (s.style.shape()) {
                case "lightning" -> lightning(canvas, p, t, rgb, soft, s.born);
                case "circle" -> circle(canvas, s, p, t, rgb, soft);
                case "star" -> star(canvas, s.at, camera, t, rgb, soft);
                case "riches" -> shaft(canvas, p, 7, .9, argb(.5 * fade(t, 4, 30, 12) * soft, rgb));
                case "glacier" -> model(canvas, s, camera, "ice", t < 26.5 ? CrateFx.ease((float) Math.min(1, Math.max(0, t) / 7)) * 1.5f : 0, 0, t);
                case "front_door" -> model(canvas, s, camera, "door", (float) (Math.clamp(t / 5, 0, 1) * Math.clamp((49 - t) / 4, 0, 1)) * 2.1f, 1, t);
                case "hatchling" -> model(canvas, s, camera, "egg", CrateFx.ease((float) Math.clamp(t / 4, 0, 1)) * (float) Math.clamp((46 - t) / 6, 0, 1) * 2.1f, 0, t);
                default -> {}
            }
        }
    }

    private static int argb(double alpha, int rgb) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Up in {@code in} ticks, there until {@code until}, gone {@code out} later. */
    private static double fade(double t, double in, double until, double out) {
        return Math.clamp(Math.min(t / in, (until + out - t) / out), 0, 1);
    }

    private static void quad(FxCanvas canvas, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int near, int far) {
        quad(canvas, a, b, c, d, near, near, far);
    }

    private static void quad(FxCanvas canvas, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int first, int second, int far) {
        float u = Materials.Tile.WHITE.u(.5f), v = Materials.Tile.WHITE.v(.5f);
        var out = canvas.glow();
        out.vertex((float) a.x, (float) a.y, (float) a.z, first, u, v, canvas.light());
        out.vertex((float) b.x, (float) b.y, (float) b.z, second, u, v, canvas.light());
        out.vertex((float) c.x, (float) c.y, (float) c.z, far, u, v, canvas.light());
        out.vertex((float) d.x, (float) d.y, (float) d.z, far, u, v, canvas.light());
    }

    /** A band of light that faces the camera, brightest along its middle. Both ends are seen from the camera. */
    private static void beam(FxCanvas canvas, Vec3 a, Vec3 b, double wide, int argb) {
        if (argb >>> 24 == 0) return;
        Vec3 side = b.subtract(a).cross(a.add(b).scale(.5)).normalize().scale(wide);
        int none = argb & 0xFFFFFF;
        quad(canvas, a, b, b.add(side), a.add(side), argb, none);
        quad(canvas, b, a, a.subtract(side), b.subtract(side), argb, none);
    }

    /** Light from above that fades out into the sky. */
    private static void shaft(FxCanvas canvas, Vec3 p, double high, double wide, int argb) {
        if (argb >>> 24 == 0) return;
        Vec3 top = p.add(0, high, 0), side = new Vec3(0, 1, 0).cross(p.add(0, high / 2, 0)).normalize().scale(wide);
        int none = argb & 0xFFFFFF;
        quad(canvas, p, top, top.add(side), p.add(side), argb, none, none);
        quad(canvas, top, p, p.subtract(side), top.subtract(side), none, argb, none);
    }

    private static void lightning(FxCanvas canvas, Vec3 p, double t, int rgb, double soft, int seed) {
        for (int strike = 0; strike < 3; strike++) {
            double age = t - strike * 5.5;
            if (age < 0 || age > 6) continue;
            double light = (1 - age / 6) * soft, a = seed * 1.7 + strike * 2.1;
            Vec3 from = p;
            for (int k = 1; k <= 26; k++) {
                // each strike has its own crooked way down
                double h = k * 1.15, off = Math.min(1, k / 3.0) * .75;
                Vec3 to = p.add(Math.sin(a * 3 + k * 2.6 + strike) * off + Math.cos(a) * h * .12, h, Math.cos(a * 5 + k * 1.9) * off + Math.sin(a) * h * .12);
                beam(canvas, from, to, .42, argb(light * .6, rgb));
                beam(canvas, from, to, .11, argb(light, 0xFFFFFF));
                if (k % 5 == 3) {
                    Vec3 twig = to.add(Math.sin(a + k) * .9, -.9, Math.cos(a + k) * .9);
                    beam(canvas, to, twig, .1, argb(light, 0xFFFFFF));
                    beam(canvas, twig, twig.add(Math.sin(a + k + 1) * .8, -1.1, Math.cos(a + k + 1) * .8), .08, argb(light * .8, rgb));
                }
                from = to;
            }
        }
        ground(canvas, p, 2.6, .5 * fade(t, 1, 12, 10) * soft, rgb, 7);
    }

    private static void circle(FxCanvas canvas, Show s, Vec3 p, double t, int rgb, double soft) {
        int row = StyleFx.circle(StyleFx.picks(s.owner));
        if (row < 0) row = Seals.STYLES;
        double light = fade(t, 4, 34, 8);
        shaft(canvas, p, 4.2, 1.4, argb(.5 * light * soft, rgb));
        // one circle stays on the ground, the other climbs over the mage and draws them in
        Seals.plain(row, rgb, 0xFFFFFF, p.x, p.y + .04, p.z, UP, NORTH, 1.9, t, 0, Seals.Mode.CAST, canvas.plainSeal(), canvas.plainSealGlow());
        double high = Math.clamp((t - 6) / 28, 0, 1) * 2.15;
        if (t < 36) Seals.plain(row, rgb, 0xFFFFFF, p.x, p.y + .06 + high, p.z, UP, NORTH, 1.25, t, 0, Seals.Mode.CAST, canvas.plainSeal(), canvas.plainSealGlow());
    }

    private static void star(FxCanvas canvas, Vec3 at, Vec3 camera, double t, int rgb, double soft) {
        Vec3 p = at.subtract(camera);
        if (t < STAR + 3) {
            Vec3 head = fall(at, t).subtract(camera), tail = fall(at, Math.max(0, t - 5)).subtract(camera);
            double light = t < STAR ? 1 : 1 - (t - STAR) / 3;
            if (head.distanceToSqr(tail) > .01) {
                beam(canvas, head, tail, 1.3, argb(.6 * light, rgb));
                beam(canvas, head, tail, .45, argb(light, 0xFFFFFF));
            }
        }
        if (t < STAR) return;
        double age = t - STAR;
        shaft(canvas, p, 14, 1.7 + age * .05, argb(.95 * fade(age, .5, 1, 9) * soft, 0xFFF6D8));
        ground(canvas, p, 3.4, .95 * fade(age, 1, 20, 24), rgb, 11);
        ground(canvas, p, 1.7, .8 * fade(age, 1, 12, 20), 0xFFFFFF, 8);
    }

    /** Light on the ground: a pool and uneven rays, like cracks that glow. */
    private static void ground(FxCanvas canvas, Vec3 p, double radius, double light, int rgb, int rays) {
        if (light <= 0) return;
        Vec3 mid = p.add(0, .045, 0);
        int in = argb(light, rgb), none = rgb & 0xFFFFFF, pool = 20;
        for (int i = 0; i < pool; i++) {
            Vec3 a = flat(mid, i * Math.PI * 2 / pool, radius * .62), b = flat(mid, (i + 1) * Math.PI * 2 / pool, radius * .62);
            quad(canvas, mid, mid, b, a, argb(light * .6, rgb), none);
        }
        for (int i = 0; i < rays; i++) {
            double a = i * Math.PI * 2 / rays + Math.sin(i * 7.3) * .25, far = radius * (.75 + .35 * Math.abs(Math.sin(i * 3.1)));
            quad(canvas, flat(mid, a + Math.PI / 2, .16), flat(mid, a - Math.PI / 2, .16), flat(mid, a - .02, far), flat(mid, a + .02, far), in, none);
        }
    }

    private static Vec3 flat(Vec3 mid, double a, double far) {
        return mid.add(Math.cos(a) * far, 0, Math.sin(a) * far);
    }

    /** A thing that stands where the mage arrives; {@code back} blocks behind them. */
    private static void model(FxCanvas canvas, Show s, Vec3 camera, String name, float size, double back, double t) {
        var model = VoxelModel.get("entrance", name);
        if (model == null || size < .02f) return;
        double yaw = Math.toRadians(s.yaw);
        Vec3 at = s.at.add(Math.sin(yaw) * back, 0, -Math.cos(yaw) * back), p = at.subtract(camera);
        model.reset();
        if (name.equals("door")) {
            double open = CrateFx.ease((float) Math.clamp((t - 8) / 7, 0, 1)) * (1 - Math.clamp((t - 34) / 5, 0, 1)) * 1.9;
            model.turn("left", 0, -open, 0);
            model.turn("right", 0, open, 0);
        } else if (name.equals("egg")) {
            double fly = Math.max(0, t - CRACK);
            if (fly == 0) model.turn("top", Math.sin(t * 2.2) * .05, 0, Math.cos(t * 2.6) * .05);
            else {
                model.move("top", 0, -(fly * 2.2 - fly * fly * .055), fly * .9);
                model.turn("top", fly * .16, 0, fly * .05);
            }
        }
        var stack = new PoseStack();
        canvas.copyPose(stack);
        stack.last().pose().invert(VIEW);
        stack.translate(p.x, p.y, p.z);
        stack.mulPose(Axis.YP.rotationDegrees(180 - s.yaw));
        stack.scale(-size, -size, size);
        stack.translate(0, -1.5, 0);
        SpiritFx.draw(model, stack, LevelRenderer.getLightColor(world, BlockPos.containing(at.add(0, 1, 0))), 0xFFFFFF, 1, false);
        if (p.length() < 32 && com.arcaneguilds.magic.client.fx.Warmth.inked()) model.ink(stack, VIEW, canvas, .016f);
    }
}
