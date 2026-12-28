package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.FxParticles.Style;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.SpellPaint;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.cosmetic.SpellStyles.Mood;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws every mage's spell styles: the colours of their spells, their circle, their trail and their finishing burst. */
final class StyleFx {
    private StyleFx() {}

    // ------------------------------------------------------------------ whose styles

    private static Boolean others;
    private static final Map<Integer, SpellPaint> PAINTS = new HashMap<>();
    private static long painted = Long.MIN_VALUE;

    private static Path settings() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-only-my-spell-style");
    }

    /** Whether other players' styles are drawn on this screen. */
    static boolean others() {
        if (others == null) others = !Files.exists(settings());
        return others;
    }

    static void setOthers(boolean show) {
        others = show;
        painted = Long.MIN_VALUE;
        try {
            if (show) Files.deleteIfExists(settings());
            else {
                Files.createDirectories(settings().getParent());
                Files.writeString(settings(), "hidden");
            }
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("FairyCraft: could not save the spell style setting", e);
        }
    }

    static SpellStyles.Picks picks(int owner) {
        var me = Minecraft.getInstance().player;
        if (!others() && (me == null || me.getId() != owner)) return SpellStyles.Picks.NONE;
        return WardrobeClient.look(owner).style();
    }

    /** The colours of this mage's spells right now, or null for their school's own. */
    static SpellPaint paint(int owner) {
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        if (now != painted) {
            PAINTS.clear();
            painted = now;
        }
        if (PAINTS.containsKey(owner)) return PAINTS.get(owner);
        var style = SpellStyles.get(picks(owner).colour());
        SpellPaint paint = null;
        if (style != null) {
            float health = mc.level != null && mc.level.getEntity(owner) instanceof LivingEntity e ? e.getHealth() / Math.max(1, e.getMaxHealth()) : 1;
            paint = paint(style, health, night(mc), now);
        }
        PAINTS.put(owner, paint);
        return paint;
    }

    private static boolean night(Minecraft mc) {
        if (mc.level == null) return false;
        long time = mc.level.getDayTime() % 24000;
        return time > 13000 && time < 23000;
    }

    private static final SpellPaint WARM = new SpellPaint(0xFFF2C4, 0xFF9A2E, 0x8A2E0A), HOT = new SpellPaint(0xFFFFFF, 0xFF4A28, 0xA80C1C),
            STARRY = new SpellPaint(0xF4F8FF, 0x3E5CF0, 0x141A5E);

    /** A colour as it is with this much health left (0 to 1), at this time. */
    static SpellPaint paint(SpellStyles.Style style, float health, boolean night, long now) {
        var still = new SpellPaint(style.light(), style.mid(), style.dark());
        return switch (style.mood()) {
            case STILL -> still;
            case HEALTH -> health > .5f ? SpellPaint.mix(WARM, still, (health - .5) * 2) : SpellPaint.mix(HOT, WARM, health * 2);
            case NIGHT -> night ? STARRY : still;
            case RAINBOW -> {
                float hue = now % 160 / 160f;
                yield new SpellPaint(java.awt.Color.HSBtoRGB(hue, .12f, 1) & 0xFFFFFF, java.awt.Color.HSBtoRGB(hue, .72f, 1) & 0xFFFFFF,
                        java.awt.Color.HSBtoRGB((hue + .12f) % 1, .8f, .5f) & 0xFFFFFF);
            }
        };
    }

    // ------------------------------------------------------------------ the circle

    /** A mage's magic circle for {@code move}, in their own style if they have one. */
    static void seal(FxCanvas canvas, int owner, MoveDef move, double x, double y, double z, double[] normal, double[] up,
                     double radius, double age, int windup, Seals.Mode mode) {
        int row = MagicFx.seal(move), circle = circle(picks(owner));
        var paint = paint(owner);
        if (circle < 0 && paint == null) {
            Seals.draw(row, x, y, z, normal, up, radius, age, windup, mode, canvas.seal(), canvas.sealGlow());
            return;
        }
        SchoolFx school = MagicFx.school(move);
        var before = canvas.paint();
        canvas.paint(null);
        Seals.plain(circle < 0 ? row : circle, paint == null ? MagicFx.tint(move, (long) age) : paint.mid(), paint == null ? school.core : paint.light(),
                x, y, z, normal, up, radius, age, windup, mode, canvas.plainSeal(), canvas.plainSealGlow());
        canvas.paint(before);
    }

    /** The row of a circle on the colourless sheet, or -1 for the school's own. */
    static int circle(SpellStyles.Picks picks) {
        var style = SpellStyles.get(picks.circle());
        return style == null ? -1 : Seals.STYLES + SpellStyles.CIRCLES.indexOf(style.shape());
    }

    // ------------------------------------------------------------------ the trail

    private static Style sprites(Sprite sprite, double speed, double spread, double up, float gravity, float drag, float size, int least, int most) {
        return new Style(SchoolFx.HEAVENLY_BODY, speed, spread, up, gravity, drag, size, least, most, sprite, 0xFFFFFF);
    }

    /** What floats behind a spell. Things that fall fall, things that rise rise. */
    static Sprite sprite(String shape) {
        return switch (shape) {
            case "petals", "petal_storm" -> Sprite.PETAL;
            case "snow", "ice_bloom" -> Sprite.FLAKE;
            case "bubbles" -> Sprite.BUBBLE;
            case "notes" -> Sprite.NOTE;
            case "moonlets" -> Sprite.MOON;
            case "hearts" -> Sprite.HEART;
            case "butterflies", "night_moths" -> Sprite.BUTTERFLY;
            case "coins", "jackpot" -> Sprite.COIN;
            case "confetti" -> Sprite.CONFETTI;
            case "feathers" -> Sprite.FEATHER;
            case "blades" -> Sprite.BLADE;
            case "clouds" -> Sprite.CLOUD;
            case "thunderclap" -> Sprite.BOLT;
            case "fireworks" -> Sprite.SPARK;
            default -> Sprite.STAR;
        };
    }

    private static final Map<String, Style> TRAILS = new HashMap<>();

    private static Style trail(String shape) {
        return TRAILS.computeIfAbsent(shape, s -> {
            boolean rises = s.equals("bubbles") || s.equals("notes") || s.equals("hearts") || s.equals("butterflies");
            return sprites(sprite(s), .035, 1, rises ? .5 : 0, rises ? -.0012f : s.equals("coins") || s.equals("blades") ? .012f : .0025f, .93f, .3f, 18, 30);
        });
    }

    /** One tick of a spell on its way from {@code a} to {@code b}. */
    static void trail(int owner, long cast, Vec3 a, Vec3 b, double progress, long now) {
        var picks = picks(owner);
        var trail = SpellStyles.get(picks.trail());
        var colour = SpellStyles.get(picks.colour());
        boolean stars = colour != null && colour.mood() == Mood.NIGHT && night(Minecraft.getInstance());
        if (trail == null && !stars) return;
        Vec3 way = b.subtract(a), at = a.add(way.scale(progress));
        if (trail != null) burst(trail(trail.shape()), 2, at, way.scale(-1), owner, cast, tint(owner, trail, (int) now));
        if (stars) burst(TWINKLE, 1, at, Vec3.ZERO, owner, cast, 0xEAF0FF);
    }

    private static final Style TWINKLE = sprites(Sprite.GLINT, .03, 1, 0, 0, .95f, .26f, 14, 26),
            EMBERS = sprites(Sprite.EMBER, .05, .5, 1, -.002f, .94f, .18f, 10, 18);

    /** Last Stand: a mage who is nearly down sheds embers while they cast. */
    static void embers(LivingEntity mage, long now) {
        var colour = SpellStyles.get(picks(mage.getId()).colour());
        float health = mage.getHealth() / Math.max(1, mage.getMaxHealth());
        if (colour == null || colour.mood() != Mood.HEALTH || health > .4f) return;
        double a = now * 2.39996;
        burst(EMBERS, 2, mage.position().add(Math.cos(a) * .4, .2 + now * .618 % 1 * 1.4, Math.sin(a) * .4), new Vec3(0, 1, 0), mage.getId(), now,
                0xFFB04A);
    }

    /** The thing's own colour, or a shade of the mage's colour if they picked one. */
    private static int tint(int owner, SpellStyles.Style style, int k) {
        var paint = paint(owner);
        if (paint != null) return Math.floorMod(k, 3) == 0 ? paint.light() : paint.mid();
        return Math.floorMod(k, 3) == 0 && party(style, 0) == party(style, 1) ? com.arcaneguilds.magic.client.fx.Materials.lighten(style.mid(), .4f) : party(style, k);
    }

    /** The {@code k}-th piece of a burst in its own colours. */
    static int party(SpellStyles.Style burst, int k) {
        return burst.shape().equals("confetti") || burst.shape().equals("fireworks") ? PARTY[Math.floorMod(k, PARTY.length)] : burst.mid();
    }

    private static final int[] PARTY = {0xFF5C6E, 0xFFC94A, 0x5CE08A, 0x5AB8FF, 0xC47BFF};

    private static void burst(Style style, int count, Vec3 at, Vec3 way, int owner, long cast, int rgb) {
        var mc = Minecraft.getInstance();
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        MagicFx.PARTICLES.burst(style, count, at.x, at.y, at.z, way.x, way.y, way.z, eye.distanceTo(at), owner, cast,
                mc.player != null && mc.player.getId() == owner, false, rgb);
    }

    // ------------------------------------------------------------------ the finishing burst

    private record Later(int owner, String shape, Vec3 at, long tick, int beat) {}

    private static final List<Later> LATER = new ArrayList<>();

    /** {@code owner}'s spell finished somebody at {@code at}. */
    static void finish(int owner, Vec3 at) {
        var style = SpellStyles.get(picks(owner).burst());
        var mc = Minecraft.getInstance();
        if (style == null || mc.level == null || LATER.size() > 64) return;
        long now = mc.level.getGameTime();
        int beats = switch (style.shape()) {
            case "fireworks" -> 4;
            case "petal_storm", "night_moths" -> 5;
            case "jackpot" -> 3;
            default -> 1;
        };
        for (int i = 0; i < beats; i++) LATER.add(new Later(owner, style.id(), at, now + i * (style.shape().equals("fireworks") ? 6 : 3), i));
    }

    static void tick(Minecraft mc) {
        if (LATER.isEmpty() || mc.level == null) return;
        long now = mc.level.getGameTime();
        var due = new ArrayList<Later>();
        LATER.removeIf(l -> {
            if (l.tick > now) return false;
            if (now - l.tick < 40) due.add(l);
            return true;
        });
        due.forEach(l -> pop(mc, l));
    }

    private static void sound(Minecraft mc, Vec3 at, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    private static void pop(Minecraft mc, Later l) {
        var style = SpellStyles.get(l.shape);
        var sprite = sprite(style.shape());
        int k = l.beat;
        long cast = l.tick * 31 + k;
        Vec3 up = new Vec3(0, 1, 0), at = l.at;
        switch (style.shape()) {
            case "confetti" -> {
                for (int c = 0; c < 5; c++) burst(CONFETTI, 9, at, up, l.owner, cast + c, tint(l.owner, style, c));
                sound(mc, at, SoundEvents.FIREWORK_ROCKET_BLAST, .5f, 1.5f);
            }
            case "fireworks" -> {
                double a = k * 2.4;
                Vec3 high = at.add(Math.cos(a) * 1.3, 1.6 + k * .55, Math.sin(a) * 1.3);
                burst(ROCKET, 34, high, Vec3.ZERO, l.owner, cast, tint(l.owner, style, k));
                burst(TWINKLE, 8, high, Vec3.ZERO, l.owner, cast, 0xFFFFFF);
                sound(mc, high, k % 2 == 0 ? SoundEvents.FIREWORK_ROCKET_BLAST : SoundEvents.FIREWORK_ROCKET_TWINKLE, .7f, .9f + k * .1f);
            }
            case "petal_storm", "night_moths" -> {
                // round and up, one arm of the whirl each beat
                for (int arm = 0; arm < 4; arm++) {
                    double a = arm * Math.PI / 2 + k * .7;
                    Vec3 rim = at.add(Math.cos(a) * 1.1, -.7 + k * .45, Math.sin(a) * 1.1);
                    burst(WHIRL.computeIfAbsent(sprite, s -> sprites(s, .16, .25, .25, -.001f, .93f, .36f, 22, 36)), 5, rim,
                            new Vec3(-Math.sin(a), .35, Math.cos(a)), l.owner, cast + arm, tint(l.owner, style, arm + k));
                }
                if (k == 0) sound(mc, at, SoundEvents.CHERRY_LEAVES_BREAK, 1, .8f);
            }
            case "feathers" -> {
                burst(FEATHERS, 34, at, up, l.owner, cast, tint(l.owner, style, 1));
                sound(mc, at, SoundEvents.WOOL_BREAK, 1, .7f);
                sound(mc, at, SoundEvents.CHICKEN_AMBIENT, .5f, 1.3f);
            }
            case "ice_bloom" -> {
                burst(BLOOM, 26, at, Vec3.ZERO, l.owner, cast, tint(l.owner, style, 0));
                burst(SHARDS, 16, at, Vec3.ZERO, l.owner, cast + 1, tint(l.owner, style, 1));
                ImpactFx.ring(at, 2.6, tint(l.owner, style, 1));
                sound(mc, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.4f);
            }
            case "jupiter" -> {
                ImpactFx.ring(at, 4.2, tint(l.owner, style, 1));
                ImpactFx.ring(at, 2.4, 0xFFFFFF);
                burst(ROCKET, 46, at, Vec3.ZERO, l.owner, cast, tint(l.owner, style, 1));
                burst(COLUMN, 26, at, up, l.owner, cast + 1, tint(l.owner, style, 0));
                sound(mc, at, SoundEvents.WARDEN_SONIC_BOOM, .35f, 1.7f);
            }
            case "thunderclap" -> {
                for (int i = 0; i < 3; i++) burst(BOLTS, 5, at.add(0, 2.2 - i * .9, 0), new Vec3(0, -1, 0), l.owner, cast + i, tint(l.owner, style, i));
                burst(ROCKET, 18, at, Vec3.ZERO, l.owner, cast + 4, tint(l.owner, style, 0));
                ImpactFx.ring(at, 3.2, tint(l.owner, style, 1));
                sound(mc, at, SoundEvents.LIGHTNING_BOLT_IMPACT, .35f, 1.5f);
            }
            case "jackpot" -> {
                burst(COINS, 16, at, up, l.owner, cast, tint(l.owner, style, k));
                sound(mc, at, SoundEvents.EXPERIENCE_ORB_PICKUP, .7f, .9f + k * .25f);
            }
            default -> burst(CONFETTI, 20, at, up, l.owner, cast, tint(l.owner, style, 1));
        }
    }

    private static final Map<Sprite, Style> WHIRL = new java.util.EnumMap<>(Sprite.class);
    private static final Style CONFETTI = sprites(Sprite.CONFETTI, .2, .8, .5, .012f, .92f, .22f, 24, 40),
            ROCKET = sprites(Sprite.SPARK, .24, 1, 0, .003f, .88f, .3f, 14, 24),
            FEATHERS = sprites(Sprite.FEATHER, .17, .9, .4, .004f, .88f, .42f, 34, 54),
            BLOOM = sprites(Sprite.FLAKE, .2, 1, .1, .002f, .86f, .34f, 20, 34),
            SHARDS = sprites(Sprite.SHARD, .24, 1, .3, .014f, .9f, .4f, 16, 26),
            COLUMN = sprites(Sprite.STREAK, .32, .15, .6, 0, .92f, .5f, 12, 20),
            BOLTS = sprites(Sprite.BOLT, .1, .9, 0, 0, .9f, .7f, 8, 14),
            COINS = sprites(Sprite.COIN, .22, .5, .8, .022f, .97f, .34f, 26, 40);

    static void clear() {
        LATER.clear();
    }
}
