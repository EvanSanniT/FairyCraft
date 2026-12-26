package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.CrateRules;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * An opening as it plays (docs/crates/DESIGN.md): the key turns, a magic circle opens, the lid lifts, prizes drift past
 * and one grows. The prize is already the player's; this only shows it. {@link CrateRenderer} draws the crate itself.
 */
final class CrateFx {
    private CrateFx() {}

    /** Ticks into an opening at which each part of it starts. */
    static final int TURN = 10, LID = 16, REEL = 24, PRIZE = 58, SHUT = 76, END = CrateRules.OPEN_TICKS;
    /** Prizes that drift past before the one that was won. */
    static final int PASSING = 20;
    private static final double IDLE_RANGE = 20;

    static final class Opening {
        final CrateKind kind;
        final boolean mine;
        final CompoundTag won;
        final List<CompoundTag> reel = new ArrayList<>();
        int start;
        private int passed = -1;
        private boolean told;

        Opening(CrateKind kind, CompoundTag t, int start) {
            this.kind = kind;
            this.start = start;
            mine = t.getBoolean("mine");
            won = t.getCompound("won");
            var others = t.getList("reel", Tag.TAG_COMPOUND);
            var random = new java.util.Random();
            for (int i = 0; i < PASSING && !others.isEmpty(); i++) reel.add(others.getCompound(random.nextInt(others.size())));
            reel.add(won);
        }

        float age(float partial) {
            return ticks - start + partial;
        }

        /** How far the lid is open, 0 to 1. */
        float lid(float partial) {
            float a = age(partial);
            return ease((a - LID) / 14) * (1 - ease((a - SHUT) / (END - SHUT)));
        }

        /** Which prize is in the middle: whole numbers are prizes, slowing down to the one that was won. */
        float place(float partial) {
            float u = Math.clamp((age(partial) - REEL) / (PRIZE - REEL), 0, 1);
            return (reel.size() - 1) * (1 - (1 - u) * (1 - u) * (1 - u));
        }
    }

    private static final Map<BlockPos, Opening> PLAYING = new HashMap<>();
    /** Crates drawn lately, and when: only those sparkle. */
    private static final Map<BlockPos, CrateKind> SEEN = new HashMap<>();
    private static int ticks;
    private static boolean sneaking;

    /** When the prize that was won shows: with reduced motion nothing drifts past first. */
    static int reveal() {
        return LedgerEffects.low() ? REEL : PRIZE;
    }

    static float ease(float u) {
        u = Math.clamp(u, 0, 1);
        return u * u * (3 - 2 * u);
    }

    static Opening at(BlockPos pos) {
        return PLAYING.get(pos);
    }

    /** Time for idle movement, in ticks. */
    static float clock(float partial) {
        return ticks + partial;
    }

    static void seen(BlockPos pos, CrateKind kind) {
        SEEN.put(pos, kind);
    }

    static void receive(CompoundTag t) {
        var kind = CrateKind.of(t.getString("crate"));
        if (kind == null) return;
        var pos = BlockPos.of(t.getLong("pos"));
        var old = PLAYING.get(pos);
        // your own opening always wins over somebody else's at the same crate
        if (old != null && old.mine && !t.getBoolean("mine") && old.age(0) < END) return;
        if (old != null) tell(old);
        PLAYING.put(pos, new Opening(kind, t, ticks));
        sound(pos, "crate.key", .8f, 1);
    }

    static void clear() {
        PLAYING.values().forEach(CrateFx::tell);
        PLAYING.clear();
        SEEN.clear();
    }

    /** What was won, in chat, once the player has seen it (or can't any more). */
    private static void tell(Opening o) {
        if (!o.mine || o.told) return;
        o.told = true;
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.translatable(o.won.contains("look") ? "crate.arcaneguilds.won_look" : "crate.arcaneguilds.won", PrizeArt.name(o.won).copy().withColor(PrizeArt.colour(o.won)),
                Component.translatable("block.arcaneguilds.crate_" + o.kind.id())).withColor(0xE8B84A), false);
    }

    static void tick(Minecraft mc) {
        ticks++;
        boolean sneak = mc.options.keyShift.isDown(), pressed = sneak && !sneaking;
        sneaking = sneak;
        boolean low = LedgerEffects.low();
        for (var it = PLAYING.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            var o = e.getValue();
            var pos = e.getKey();
            int age = ticks - o.start;
            if (o.mine && pressed && age < SHUT) {
                if (age < reveal()) o.start = ticks - (age = PRIZE);
                else o.start = ticks - (age = SHUT);
                ClientPayloads.intent("crate", "skip");
            }
            if (age == TURN) sparkle(pos, o.kind, Sprite.GLINT, 8, .6, -.6, .5, o.mine, glow(o.kind));
            if (age == LID) sound(pos, "crate.open", .9f, 1);
            if (age == LID + 6) burst(pos, o.kind, o.mine);
            if (age > LID + 6 && age < SHUT && age % 3 == 0) sparkle(pos, o.kind, mote(o.kind), 1, top(o.kind) - .3, 0, .5, o.mine, glow(o.kind));
            if (o.mine && !low && age >= REEL && age < PRIZE) {
                int now = Math.round(o.place(0));
                if (now != o.passed && now < o.reel.size() - 1) sound(pos, "crate.pass", .35f, .9f + now * .02f);
                o.passed = now;
            }
            if (o.mine && age >= reveal() && !o.told) {
                tell(o);
                int rarity = o.won.getInt("rarity");
                sound(pos, rarity >= CrateRules.EPIC ? "crate.win_big" : "crate.win", .9f, 1);
                sparkle(pos, o.kind, Sprite.STAR, 8 + rarity * 4, top(o.kind) + .3, 0, 1, true, PrizeArt.colour(o.won));
            }
            if (age == SHUT) sound(pos, "crate.shut", .7f, 1);
            if (age >= END) it.remove();
        }
        if (!low && ticks % 16 == 0 && mc.level != null) {
            for (var e : SEEN.entrySet())
                if (!PLAYING.containsKey(e.getKey()) && e.getKey().distToCenterSqr(mc.gameRenderer.getMainCamera().getPosition()) < IDLE_RANGE * IDLE_RANGE)
                    sparkle(e.getKey(), e.getValue(), mote(e.getValue()), 1, .2 + mc.level.random.nextFloat() * top(e.getValue()) * .8, 0, .15, false, glow(e.getValue()));
            SEEN.clear();
        }
    }

    // ---- looks ----

    static int glow(CrateKind k) {
        return switch (k) {
            case VOTE -> 0x7FE6D8;
            case HARVEST, LEGENDARY -> 0xFFB45C;
            case RARE -> 0xA8DCFF;
            case EPIC -> 0xD9A2FF;
            case COSMETIC -> 0xFFD0E4;
        };
    }

    /** How high a prize floats, in blocks over the ground. */
    static double top(CrateKind k) {
        return switch (k) {
            case VOTE -> 2.4;
            case EPIC -> 2.25;
            case HARVEST, LEGENDARY -> 1.9;
            case RARE -> 2.05;
            case COSMETIC -> 2.65;
        };
    }

    private static Sprite mote(CrateKind k) {
        return switch (k) {
            case VOTE -> Sprite.GLINT;
            case HARVEST, LEGENDARY -> Sprite.EMBER;
            case RARE, EPIC, COSMETIC -> Sprite.STAR;
        };
    }

    private static SchoolFx seal(CrateKind k) {
        return switch (k) {
            case VOTE -> SchoolFx.SEITH_MAGIC;
            case HARVEST -> SchoolFx.FIRE;
            case RARE -> SchoolFx.ICE_MAKE;
            case EPIC -> SchoolFx.SCRIPT_MAGIC;
            case LEGENDARY -> SchoolFx.CELESTIAL_SPIRIT;
            case COSMETIC -> SchoolFx.ANIMAL_SOUL;
        };
    }

    private static final Map<Sprite, FxParticles.Style> DRIFT = new HashMap<>();
    private static final FxParticles.Style CONFETTI = new FxParticles.Style(SchoolFx.CARD_MAGIC, .16, .55, .9, .012f, .94f, .07f, 26, 44, Sprite.CHIP, 0xFFFFFF);
    private static final int[] PAPER = {0xF0C040, 0xFFF8E6, 0x1F8F86, 0xE86EA0};

    /** A few slow lights, {@code up} blocks over the ground and {@code out} blocks round the middle. */
    private static void sparkle(BlockPos pos, CrateKind kind, Sprite sprite, int count, double up, double front, double speed, boolean mine, int rgb) {
        if (LedgerEffects.low()) return;
        var style = DRIFT.computeIfAbsent(sprite, s -> new FxParticles.Style(SchoolFx.CELESTIAL_SPIRIT, .05, .8, .5, -.0008f, .94f, .09f, 18, 34, s, 0xFFFFFF));
        var random = Minecraft.getInstance().level.random;
        for (int i = 0; i < count; i++) {
            double x = pos.getX() + .5 + (random.nextDouble() - .5) * (1.3 - speed * .6), z = pos.getZ() + .5 + (random.nextDouble() - .5) * (1.3 - speed * .6), y = pos.getY() + up;
            add(style, 1, pos, x, y, z, speed > .8, mine, rgb);
        }
    }

    private static void burst(BlockPos pos, CrateKind kind, boolean mine) {
        if (LedgerEffects.low()) return;
        double y = pos.getY() + (kind == CrateKind.COSMETIC ? 1.5 : .8);
        if (kind == CrateKind.VOTE) for (int rgb : PAPER) add(CONFETTI, 5, pos, pos.getX() + .5, y, pos.getZ() + .5, true, mine, rgb);
        else sparkle(pos, kind, mote(kind), 14, y - pos.getY(), 0, 1, mine, glow(kind));
    }

    private static void add(FxParticles.Style style, int count, BlockPos pos, double x, double y, double z, boolean fast, boolean mine, int rgb) {
        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(x, y, z));
        MagicFx.PARTICLES.burst(style, count, x, y, z, 0, fast ? 2 : .6, 0, far, pos.hashCode(), pos.asLong(), mine, false, rgb);
    }

    private static void sound(BlockPos pos, String id, float volume, float pitch) {
        var level = Minecraft.getInstance().level;
        if (level != null) level.playLocalSound(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5,
                SoundEvent.createVariableRangeEvent(ArcaneGuilds.id(id)), SoundSource.BLOCKS, volume, pitch, false);
    }

    private static final double[] FLAT = {0, 1, 0}, NORTH = {0, 0, -1};

    /** The circle on the ground, the light from the open crate, and the glow behind the prize. */
    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (PLAYING.isEmpty()) return;
        boolean low = LedgerEffects.low();
        for (var e : PLAYING.entrySet()) {
            var o = e.getValue();
            var pos = e.getKey();
            float age = o.age(partial), open = o.lid(partial);
            double x = pos.getX() + .5 - camera.x, y = pos.getY() - camera.y, z = pos.getZ() + .5 - camera.z;
            if (age >= END) continue;
            if (age >= TURN) Seals.draw(seal(o.kind), x, y + .03, z, FLAT, NORTH, 1.45, age < SHUT ? low ? 6 : age - TURN : age - SHUT,
                    age < SHUT ? Seals.Mode.CAST : Seals.Mode.FIZZLE, canvas.seal(), canvas.sealGlow());
            double far = Math.max(.01, Math.hypot(x, z)), rx = -z / far, rz = x / far;
            if (open > .02f) {
                double from = o.kind == CrateKind.COSMETIC ? 1.45 : .75, to = from + 1.7 * open;
                shaft(canvas.glow(), x, y, z, rx, rz, from, to, .32, .62, Materials.argb(.42f * open, glow(o.kind)));
                shaft(canvas.glow(), x, y, z, rx, rz, from, to * .92, .16, .34, Materials.argb(.4f * open, 0xFFFFFF));
            }
            if (!o.mine || age < reveal()) continue;
            // behind the prize, away from the eye
            double h = y + top(o.kind), d = Math.sqrt(x * x + h * h + z * z), back = 1 + .35 / Math.max(.5, d);
            float grown = ease((age - reveal()) / 8) * (1 - ease((age - SHUT) / 8));
            flare(canvas.glow(), x * back, h * back, z * back, rx, rz, (.7 + .12 * o.won.getInt("rarity")) * grown,
                    Materials.argb(.75f * grown, PrizeArt.colour(o.won) & 0xFFFFFF));
        }
    }

    /** An upright sheet of light that turns to the eye and fades out towards the top. */
    private static void shaft(MeshFx.Sink out, double x, double y, double z, double rx, double rz, double from, double to, double low, double high, int argb) {
        float u = Materials.Tile.WHITE.u(.5f), v = Materials.Tile.WHITE.v(.5f);
        int none = argb & 0xFFFFFF;
        // two halves, each brightest in the middle, so it has no hard edge
        for (int side = -1; side <= 1; side += 2) {
            out.vertex((float) x, (float) (y + from), (float) z, argb, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + rx * low * side), (float) (y + from), (float) (z + rz * low * side), none, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + rx * high * side), (float) (y + to), (float) (z + rz * high * side), none, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) x, (float) (y + to), (float) z, none, u, v, MeshFx.FULL_BRIGHT);
        }
    }

    private static void flare(MeshFx.Sink out, double x, double y, double z, double rx, double rz, double r, int argb) {
        var t = Materials.Tile.WHITE;
        int none = argb & 0xFFFFFF, sides = 12;
        float u = t.u(.5f), v = t.v(.5f);
        for (int i = 0; i < sides; i++) {
            double a = Math.PI * 2 * i / sides, b = Math.PI * 2 * (i + 1) / sides;
            out.vertex((float) x, (float) y, (float) z, argb, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + rx * Math.cos(a) * r), (float) (y + Math.sin(a) * r), (float) (z + rz * Math.cos(a) * r), none, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) (x + rx * Math.cos(b) * r), (float) (y + Math.sin(b) * r), (float) (z + rz * Math.cos(b) * r), none, u, v, MeshFx.FULL_BRIGHT);
            out.vertex((float) x, (float) y, (float) z, argb, u, v, MeshFx.FULL_BRIGHT);
        }
    }
}
