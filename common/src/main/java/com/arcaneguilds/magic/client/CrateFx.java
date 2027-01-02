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
 * An opening as it plays (docs/crates/DESIGN.md): the key turns, a magic circle opens, the crate rattles, the lid lifts,
 * prizes drift past and one grows, in a pillar of light of its rarity. Three at once drift in three rows, which stop one
 * after the other. The prize is already the player's; this only shows it. {@link CrateRenderer} draws the crate itself.
 */
final class CrateFx {
    private CrateFx() {}

    /** Ticks into an opening at which each part of it starts. */
    static final int TURN = 10, LID = 16, REEL = 24, PRIZE = 58, SHUT = 76, END = CrateRules.OPEN_TICKS;
    /** Ticks between two rows coming to rest. */
    static final int APART = 9;
    /** Prizes that drift past before the one that was won. */
    static final int PASSING = 20;
    private static final double IDLE_RANGE = 20;

    static final class Opening {
        final CrateKind kind;
        final boolean mine;
        /** What was won, and for each what drifts past before it. */
        final List<CompoundTag> won = new ArrayList<>();
        final List<List<CompoundTag>> reels = new ArrayList<>();
        /** When it closes and ends: later than {@link #SHUT} and {@link #END} with several prizes to read. */
        final int shut, end;
        int start;
        private final int[] passed;
        private final boolean[] shown;
        private boolean told;

        Opening(CrateKind kind, CompoundTag t, int start) {
            this.kind = kind;
            this.start = start;
            mine = t.getBoolean("mine");
            var others = t.getList("reel", Tag.TAG_COMPOUND);
            var random = new java.util.Random();
            for (var w : t.getList("won", Tag.TAG_COMPOUND)) {
                won.add((CompoundTag) w);
                var reel = new ArrayList<CompoundTag>();
                for (int i = 0; i < PASSING && !others.isEmpty(); i++) reel.add(others.getCompound(random.nextInt(others.size())));
                reel.add((CompoundTag) w);
                reels.add(reel);
            }
            int longer = CrateRules.ticks(Math.max(1, t.getInt("times"))) - CrateRules.OPEN_TICKS;
            shut = SHUT + longer;
            end = END + longer;
            passed = new int[won.size()];
            shown = new boolean[won.size()];
        }

        /** When row {@code i} stands still and its prize shows. With reduced motion nothing drifts past first. */
        int stops(int i) {
            return (LedgerEffects.low() ? REEL : PRIZE) + i * APART;
        }

        /** The best prize on show, for the light it gives; -1 while there is none. */
        int best(float age) {
            int best = -1;
            for (int i = 0; i < won.size(); i++) if (age >= stops(i) && (best < 0 || won.get(i).getInt("rarity") > won.get(best).getInt("rarity"))) best = i;
            return best;
        }

        /** How high row {@code i} floats over the place of a single prize: the first on top. */
        double row(int i) {
            return (won.size() - 1 - i) * .52;
        }

        float age(float partial) {
            return ticks - start + partial;
        }

        /** How far the lid is open, 0 to 1. */
        float lid(float partial) {
            float a = age(partial);
            return ease((a - LID) / 14) * (1 - ease((a - shut) / (end - shut)));
        }

        /** How hard it shakes: from the turn of the key until the lid flies up, and a last jump as it does. 0 to 1. */
        float shake(float partial) {
            float a = age(partial);
            if (LedgerEffects.low() || a < TURN || a > LID + 6) return 0;
            return a < LID ? (a - TURN) / (LID - TURN) * .7f : 1 - (a - LID) / 6;
        }

        /** Which prize is in the middle of row {@code i}: whole numbers are prizes, slowing down to the one that was won. */
        float place(int i, float partial) {
            float u = Math.clamp((age(partial) - REEL) / (stops(i) - REEL), 0, 1);
            return (reels.get(i).size() - 1) * (1 - (1 - u) * (1 - u) * (1 - u));
        }
    }

    private static final Map<BlockPos, Opening> PLAYING = new HashMap<>();
    /** Crates drawn lately, and when: only those sparkle. */
    private static final Map<BlockPos, CrateKind> SEEN = new HashMap<>();
    private static int ticks;
    private static boolean sneaking;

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
        if (old != null && old.mine && !t.getBoolean("mine") && old.age(0) < old.end) return;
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
        if (p != null) for (var won : o.won) p.displayClientMessage(Component.translatable(won.contains("look") ? "crate.arcaneguilds.won_look" : "crate.arcaneguilds.won", PrizeArt.name(won).copy().withColor(PrizeArt.colour(won)),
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
            if (o.mine && pressed && age < o.shut) {
                int all = o.stops(o.won.size() - 1);
                o.start = ticks - (age = age < all ? all : o.shut);
                ClientPayloads.intent("crate", "skip");
            }
            if (age == TURN) sparkle(pos, o.kind, Sprite.GLINT, 8, .6, -.6, .5, o.mine, glow(o.kind));
            if (age == LID) sound(pos, "crate.open", .9f, 1);
            if (age == LID + 6) burst(pos, o.kind, o.mine);
            if (age > LID + 6 && age < o.shut && age % 3 == 0) sparkle(pos, o.kind, mote(o.kind), 1, top(o.kind) - .3, 0, .5, o.mine, glow(o.kind));
            if (o.mine) for (int i = 0; i < o.won.size(); i++) {
                if (!low && age >= REEL && age < o.stops(i)) {
                    int now = Math.round(o.place(i, 0));
                    // only the row that stops last ticks once the others rest, so three rows don't rattle
                    if (now != o.passed[i] && now < o.reels.get(i).size() - 1 && (i == o.won.size() - 1)) sound(pos, "crate.pass", .35f, .9f + now * .02f);
                    o.passed[i] = now;
                }
                if (age < o.stops(i) || o.shown[i]) continue;
                o.shown[i] = true;
                if (i == o.won.size() - 1) tell(o);
                var won = o.won.get(i);
                int rarity = won.getInt("rarity");
                sound(pos, rarity >= CrateRules.EPIC ? "crate.win_big" : "crate.win", .9f, 1 + i * .12f);
                sparkle(pos, o.kind, Sprite.STAR, 8 + rarity * 4, top(o.kind) + .3 + o.row(i), 0, 1, true, PrizeArt.colour(won));
                if (rarity >= CrateRules.RARE) ring(pos, rarity, PrizeArt.colour(won));
            }
            // a rare prize keeps raining its colour while it is on show
            int best = o.mine ? o.best(age) : -1;
            if (best >= 0 && age < o.shut && age % 4 == 0 && o.won.get(best).getInt("rarity") >= CrateRules.EPIC)
                sparkle(pos, o.kind, Sprite.STAR, 2, top(o.kind) + 1.1 + o.row(0), 0, .1, true, PrizeArt.colour(o.won.get(best)));
            if (age == o.shut) sound(pos, "crate.shut", .7f, 1);
            if (age >= o.end) it.remove();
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

    /** A ring of stars that stands round the crate when something rare shows; wider the rarer it is. */
    private static void ring(BlockPos pos, int rarity, int rgb) {
        if (LedgerEffects.low()) return;
        var style = DRIFT.get(Sprite.STAR);
        int n = 8 + rarity * 4;
        double r = .7 + rarity * .15;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            add(style, 1, pos, pos.getX() + .5 + Math.cos(a) * r, pos.getY() + .25, pos.getZ() + .5 + Math.sin(a) * r, false, true, rgb);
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
            if (age >= o.end) continue;
            if (age >= TURN) Seals.draw(seal(o.kind), x, y + .03, z, FLAT, NORTH, 1.45, age < o.shut ? low ? 6 : age - TURN : age - o.shut,
                    age < o.shut ? Seals.Mode.CAST : Seals.Mode.FIZZLE, canvas.seal(), canvas.sealGlow());
            double far = Math.max(.01, Math.hypot(x, z)), rx = -z / far, rz = x / far;
            if (open > .02f) {
                double from = o.kind == CrateKind.COSMETIC ? 1.45 : .75, to = from + 1.7 * open;
                shaft(canvas.glow(), x, y, z, rx, rz, from, to, .32, .62, Materials.argb(.42f * open, glow(o.kind)));
                shaft(canvas.glow(), x, y, z, rx, rz, from, to * .92, .16, .34, Materials.argb(.4f * open, 0xFFFFFF));
            }
            int best = o.mine ? o.best(age) : -1;
            if (best < 0) continue;
            // the prize's own pillar: taller and brighter the rarer it is
            var top = o.won.get(best);
            int rarity = top.getInt("rarity"), rgb = PrizeArt.colour(top) & 0xFFFFFF;
            float lit = ease((age - o.stops(best)) / 6) * (1 - ease((age - o.shut) / 8));
            if (rarity >= CrateRules.RARE) {
                double from = o.kind == CrateKind.COSMETIC ? 1.45 : .75, to = from + (1.6 + rarity) * lit;
                shaft(canvas.glow(), x, y, z, rx, rz, from, to, .4, .5, Materials.argb((.2f + .08f * rarity) * lit, rgb));
            }
            for (int i = 0; i < o.won.size(); i++) {
                if (age < o.stops(i)) continue;
                var won = o.won.get(i);
                // behind the prize, away from the eye
                double side = o.won.size() > 1 ? CrateRenderer.SIDE * ease((age - o.stops(i)) / 8) : 0;
                double px = x + rx * side, pz = z + rz * side, h = y + top(o.kind) + o.row(i), d = Math.sqrt(px * px + h * h + pz * pz), back = 1 + .35 / Math.max(.5, d);
                float grown = ease((age - o.stops(i)) / 8) * (1 - ease((age - o.shut) / 8));
                // it flashes as it lands, then settles
                float flash = low ? 0 : Math.max(0, 1 - (age - o.stops(i)) / 10);
                double size = (.7 + .12 * won.getInt("rarity")) * (o.won.size() > 1 ? .55 : 1) + flash * .35;
                flare(canvas.glow(), px * back, h * back, pz * back, rx, rz, size * grown, Materials.argb(Math.min(1, .75f + flash * .25f) * grown, PrizeArt.colour(won) & 0xFFFFFF));
            }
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
