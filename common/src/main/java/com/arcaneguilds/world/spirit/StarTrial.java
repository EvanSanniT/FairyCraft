package com.arcaneguilds.world.spirit;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The keepers' trials as pure games, with no Minecraft types: each is fed where the player's feet are and says what to
 * show. {@link ZodiacIsles} runs them, and StarTrialTest plays each one with a simple bot to prove it can be won (and
 * that doing nothing loses).
 *
 * <p>Places are in blocks from the middle of the isle's lawn, y 0 being its floor. {@link #tick} is called every
 * {@link #STEP} ticks.
 */
public abstract class StarTrial {
    public static final int STEP = 2;
    /** A breath before anything happens. */
    static final int READY = 40;
    public static final int CHANCES = 3;

    public enum State { RUNNING, CLEAR, FAILED }

    /** What the lights are for; {@link ZodiacIsles} picks the particles. */
    public enum Light { STAR, SIGN, FAINT, WARN, WATER, BURST }

    public enum Cue { CHIME, WARN, HIT, MISS }

    /** The player: feet, whether they stand or sprint, and where they look (a unit vector from their eyes). */
    public record Mage(double x, double y, double z, boolean ground, boolean sprint, double lookX, double lookY, double lookZ) {
        static final double EYES = 1.62;
    }

    /** Where a trial draws and rings. */
    public interface Stage {
        void light(Light kind, double x, double y, double z);

        void cue(Cue cue, double x, double y, double z, float pitch);

        /** A push away from a blow; nothing is ever hurt here. */
        void shove(double x, double z);
    }

    protected final SplittableRandom rng;
    protected int t, lost;
    protected String why = "";

    protected StarTrial(long seed) {
        rng = new SplittableRandom(seed);
    }

    /** The game of a sign. {@code motes} are the isle's eight spots, from the lawn's middle; null for a climbing sign. */
    public static StarTrial of(ZodiacRules.Kind kind, double[][] motes, long seed) {
        return switch (kind) {
            case RUSH -> new Rush(seed, motes);
            case VIGIL -> new Vigil(seed);
            case TIDE -> new Tide(seed);
            case ECHO -> new Echo(seed);
            case SCALES -> new Scales(seed);
            case ARCHER -> new Archer(seed);
            case BEARER -> new Bearer(seed, motes);
            case FISHES -> new Fishes(seed);
            case CLIMB -> null;
        };
    }

    public final State tick(Mage m, Stage s) {
        t += STEP;
        if (onLawn() && (!ZodiacRules.onLawn(m.x, m.z) || Math.abs(m.y) > 4)) return fail("You left the lawn.");
        return t < READY ? State.RUNNING : step(m, s);
    }

    protected abstract State step(Mage m, Stage s);

    /** How it stands, for the line over the hotbar. */
    public abstract String progress();

    /** True if the trial holds the player to the lawn. */
    protected boolean onLawn() {
        return true;
    }

    public final String why() {
        return why;
    }

    public final int ticks() {
        return t;
    }

    protected final State fail(String why) {
        this.why = why;
        return State.FAILED;
    }

    protected final int left(ZodiacRules.Kind k) {
        return Math.max(0, k.ticks + READY - t);
    }

    private static String secs(int ticks) {
        return ZodiacRules.seconds(ticks) + " s";
    }

    protected final String chances() {
        return "misses " + lost + "/" + CHANCES;
    }

    protected static double far(double x, double z, double a, double b) {
        return Math.hypot(x - a, z - b);
    }

    // ---- Aries: charge from star to star, each gone sooner than the last ----

    static final class Rush extends StarTrial {
        static final int STARS = 12;
        final double[][] motes;
        int at = -1, caught;
        double until;

        Rush(long seed, double[][] motes) {
            super(seed);
            this.motes = motes;
        }

        @Override
        protected boolean onLawn() {
            return false;
        }

        @Override
        protected State step(Mage m, Stage s) {
            if (at >= 0 && t > until) {
                s.cue(Cue.MISS, motes[at][0], 1, motes[at][1], 1);
                at = -1;
                if (++lost >= CHANCES) return fail("Three stars burned out before you.");
            }
            if (at < 0) {
                List<Integer> away = new ArrayList<>();
                for (int i = 0; i < motes.length; i++) if (far(m.x, m.z, motes[i][0], motes[i][1]) > 6) away.add(i);
                at = away.isEmpty() ? rng.nextInt(motes.length) : away.get(rng.nextInt(away.size()));
                until = t + 26 + far(m.x, m.z, motes[at][0], motes[at][1]) * (6 - .18 * caught);
                s.cue(Cue.WARN, motes[at][0], 1, motes[at][1], 1.4f);
            }
            double x = motes[at][0], z = motes[at][1];
            if (far(m.x, m.z, x, z) < ZodiacRules.GATHER_RANGE && Math.abs(m.y) < 2) {
                s.light(Light.BURST, x, 1, z);
                s.cue(Cue.CHIME, x, 1, z, .8f + .07f * caught);
                at = -1;
                return ++caught >= STARS ? State.CLEAR : State.RUNNING;
            }
            for (int i = 0; i < 5; i++) s.light(Light.STAR, x, .6 + i * .7, z);           // a pillar, seen across the isle
            return State.RUNNING;
        }

        @Override
        public String progress() {
            return "stars " + caught + "/" + STARS + " · " + chances();
        }
    }

    // ---- Taurus: stand your ground while stars fall, faster and faster ----

    static final class Vigil extends StarTrial {
        double sx, sz;
        int lands = -1, next = READY;

        Vigil(long seed) {
            super(seed);
        }

        @Override
        protected State step(Mage m, Stage s) {
            if (left(ZodiacRules.Kind.VIGIL) <= 0) return State.CLEAR;
            if (lands < 0) {
                if (t < next) return State.RUNNING;
                double a = rng.nextDouble() * Math.PI * 2, d = rng.nextDouble() * 1.2, max = ZodiacRules.LAWN_RADIUS - 1;
                sx = m.x + Math.cos(a) * d;
                sz = m.z + Math.sin(a) * d;
                double r = Math.hypot(sx, sz);
                if (r > max) {
                    sx *= max / r;
                    sz *= max / r;
                }
                lands = t + ZodiacRules.STRIKE_DELAY;
                s.cue(Cue.WARN, sx, 0, sz, .6f);
            }
            if (t < lands) {
                if (t % 4 == 0) for (int i = 0; i < 16; i++)
                    s.light(Light.WARN, sx + Math.cos(i * Math.PI / 8) * ZodiacRules.STRIKE_RADIUS, .15, sz + Math.sin(i * Math.PI / 8) * ZodiacRules.STRIKE_RADIUS);
                s.light(Light.STAR, sx, (lands - t) * .6, sz);
                return State.RUNNING;
            }
            s.light(Light.BURST, sx, .3, sz);
            lands = -1;
            next = t + (int) (ZodiacRules.STRIKE_EVERY * (1 - .6 * t / ZodiacRules.Kind.VIGIL.ticks));
            boolean hit = ZodiacRules.struck(m.x - sx, m.z - sz);
            s.cue(hit ? Cue.HIT : Cue.CHIME, sx, 0, sz, hit ? 1 : .7f);
            if (!hit) return State.RUNNING;
            s.shove(m.x - sx, m.z - sz);
            return ++lost >= CHANCES ? fail("Struck three times.") : State.RUNNING;
        }

        @Override
        public String progress() {
            return "hits " + lost + "/" + CHANCES + " · " + secs(left(ZodiacRules.Kind.VIGIL));
        }
    }

    // ---- Cancer: leap every wave that crosses the lawn ----

    static final class Tide extends StarTrial {
        static final int WAVES = 14;
        double dx, dz, at, speed;
        boolean up;
        int past, next = READY;

        Tide(long seed) {
            super(seed);
        }

        @Override
        protected State step(Mage m, Stage s) {
            double edge = ZodiacRules.LAWN_RADIUS + 1;
            if (!up) {
                if (t < next) return State.RUNNING;
                double a = rng.nextInt(8) * Math.PI / 4;
                dx = Math.cos(a);
                dz = Math.sin(a);
                speed = .24 + .016 * past;
                at = -edge;
                up = true;
                s.cue(Cue.WARN, dx * at, 0, dz * at, 1);
            }
            double mine = m.x * dx + m.z * dz, was = at;
            at += speed * STEP;
            double half = Math.sqrt(Math.max(0, edge * edge - at * at));
            for (double w = -half; w <= half; w += .6) s.light(Light.WATER, dx * at - dz * w, .25, dz * at + dx * w);
            if (was <= mine && mine < at && m.y < .4) {
                s.cue(Cue.HIT, m.x, 0, m.z, 1);
                s.shove(dx, dz);
                if (++lost >= CHANCES) return fail("The tide took your feet three times.");
            }
            if (at < edge) return State.RUNNING;
            up = false;
            next = t + 16 - past;
            s.cue(Cue.CHIME, 0, 0, 0, .7f + .05f * past);
            return ++past >= WAVES ? State.CLEAR : State.RUNNING;
        }

        @Override
        public String progress() {
            return "waves " + past + "/" + WAVES + " · falls " + lost + "/" + CHANCES;
        }
    }

    // ---- Virgo: watch the stars sing, then walk the song back ----

    static final class Echo extends StarTrial {
        static final int STARS = 6, FIRST = 3, ROUNDS = 4, LIT = 14, BEAT = 20, HOLD = 8, PATIENCE = 30 * 20;
        static final double RING = 4.4, TOUCH = 1.1;
        final int[] song = new int[FIRST + ROUNDS - 1];
        int round, heard, from = READY + 10, on = -1, held;
        boolean answered;                                  // this star has been counted; step off before the next

        Echo(long seed) {
            super(seed);
            for (int i = 0; i < song.length; i++)
                do song[i] = rng.nextInt(STARS); while (i > 0 && song[i] == song[i - 1]);
        }

        static double x(int star) {
            return RING * Math.cos(star * Math.PI * 2 / STARS);
        }

        static double z(int star) {
            return RING * Math.sin(star * Math.PI * 2 / STARS);
        }

        int length() {
            return FIRST + round;
        }

        boolean listening() {
            return t >= from + length() * BEAT;
        }

        private void sing(Stage s, int star, Cue cue) {
            s.cue(cue, x(star), .5, z(star), .6f + .2f * star);
        }

        @Override
        protected State step(Mage m, Stage s) {
            int now = t - from, beat = now / BEAT;
            boolean mine = listening();
            for (int i = 0; i < STARS; i++) {
                boolean lit = mine ? on == i : now >= 0 && song[beat] == i && now % BEAT < LIT;
                for (int k = 0; k < (lit ? 5 : 1); k++) s.light(lit ? Light.STAR : mine ? Light.SIGN : Light.FAINT, x(i), .4 + k * .5, z(i));
            }
            if (!mine) {
                if (now >= 0 && now % BEAT < STEP) sing(s, song[beat], Cue.CHIME);
                return State.RUNNING;
            }
            int star = -1;
            for (int i = 0; i < STARS; i++) if (far(m.x, m.z, x(i), z(i)) < TOUCH) star = i;
            if (star != on) {
                on = star;
                held = 0;
                answered = false;
            }
            boolean late = now > length() * BEAT + PATIENCE;
            if (!late && (on < 0 || answered || (held += STEP) < HOLD)) return State.RUNNING;
            answered = true;
            if (late || song[heard] != on) {
                s.cue(Cue.MISS, m.x, 0, m.z, 1);
                again(20);
                return ++lost >= CHANCES ? fail("The song was lost three times.") : State.RUNNING;
            }
            sing(s, on, Cue.CHIME);
            s.light(Light.BURST, x(on), .6, z(on));
            if (++heard < length()) return State.RUNNING;
            if (++round >= ROUNDS) return State.CLEAR;
            again(30);
            return State.RUNNING;
        }

        private void again(int wait) {
            heard = 0;
            from = t + wait;
        }

        @Override
        public String progress() {
            return "verse " + Math.min(ROUNDS, round + 1) + "/" + ROUNDS + " · " + (listening() ? "your turn " + heard + "/" + length() : "listen") + " · " + chances();
        }
    }

    // ---- Libra: be the weight that keeps the great scales level ----

    static final class Scales extends StarTrial {
        /** Over 0 the scales lean to +x; at 1 either way they tip over. */
        double tilt, wind;
        int turns = READY;

        Scales(long seed) {
            super(seed);
        }

        @Override
        protected State step(Mage m, Stage s) {
            if (left(ZodiacRules.Kind.SCALES) <= 0) return State.CLEAR;
            double hard = .55 + .45 * t / ZodiacRules.Kind.SCALES.ticks;
            if (t >= turns) {
                double side = wind == 0 ? (rng.nextBoolean() ? 1 : -1) : rng.nextInt(4) == 0 ? Math.signum(wind) : -Math.signum(wind);
                wind = side * (.6 + .4 * rng.nextDouble()) * hard;
                turns = t + 50 + rng.nextInt(40);
                s.cue(Cue.WARN, 4.5 * side, 2, 0, 1.2f);
            }
            tilt += STEP * (.011 * wind + .0035 * m.x + .008 * tilt);
            for (int i = -6; i <= 6; i++) s.light(Light.SIGN, i * .75, 3 - tilt * 1.4 * i / 6.0, 0);
            for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 6; i++)
                s.light(side * wind > 0 ? Light.WARN : Light.STAR, side * 4.5 + .7 * Math.cos(i * Math.PI / 3), 2.2 - side * tilt * 1.4, .7 * Math.sin(i * Math.PI / 3));
            return Math.abs(tilt) >= 1 ? fail("The scales tipped over.") : State.RUNNING;
        }

        @Override
        public String progress() {
            int at = (int) Math.round((Math.clamp(tilt, -1, 1) + 1) * 5);
            return "▏" + "·".repeat(at) + "◆" + "·".repeat(10 - at) + "▕ stand under the rising pan · " + secs(left(ZodiacRules.Kind.SCALES));
        }
    }

    // ---- Sagittarius: no bow needed, only a steady eye ----

    static final class Archer extends StarTrial {
        static final int STARS = 12, HOLD = 10;
        static final double AWAY = 13;
        double az, el, drift, aim;
        boolean up;
        int struck;

        Archer(long seed) {
            super(seed);
        }

        double[] star() {
            return new double[] {AWAY * Math.cos(el) * Math.cos(az), Mage.EYES + AWAY * Math.sin(el), AWAY * Math.cos(el) * Math.sin(az)};
        }

        /** The eye must be this close to the star, in radians; closer for the later ones. */
        double wide() {
            return Math.toRadians(5.5 - .18 * struck);
        }

        @Override
        protected State step(Mage m, Stage s) {
            if (left(ZodiacRules.Kind.ARCHER) <= 0) return fail("Time is up, with " + struck + " of " + STARS + " stars struck.");
            if (!up) {
                az += (rng.nextBoolean() ? 1 : -1) * (.9 + rng.nextDouble() * 1.4);
                el = Math.toRadians(12 + rng.nextInt(45));
                drift = (rng.nextBoolean() ? 1 : -1) * Math.toRadians(.15 + .035 * struck);
                up = true;
                aim = 0;
                double[] p = star();
                s.cue(Cue.WARN, p[0], p[1], p[2], 1.6f);
            }
            az += drift * STEP;
            double[] p = star();
            double x = p[0] - m.x, y = p[1] - m.y - Mage.EYES, z = p[2] - m.z;
            double dot = (x * m.lookX + y * m.lookY + z * m.lookZ) / Math.sqrt(x * x + y * y + z * z);
            boolean on = Math.acos(Math.clamp(dot, -1, 1)) < wide();
            aim = Math.max(0, aim + (on ? STEP : -.5));
            s.light(Light.STAR, p[0], p[1], p[2]);
            for (int i = 0; i < 8; i++) {                                                  // the ring draws in as you hold it
                double a = i * Math.PI / 4, r = 1.3 * (1 - aim / HOLD) + .25;
                s.light(on ? Light.WARN : Light.SIGN, p[0] - Math.sin(az) * Math.cos(a) * r, p[1] + Math.sin(a) * r, p[2] + Math.cos(az) * Math.cos(a) * r);
            }
            if (aim < HOLD) return State.RUNNING;
            up = false;
            s.light(Light.BURST, p[0], p[1], p[2]);
            s.cue(Cue.CHIME, m.x, 1, m.z, .8f + .07f * struck);
            return ++struck >= STARS ? State.CLEAR : State.RUNNING;
        }

        @Override
        public String progress() {
            return "stars " + struck + "/" + STARS + " · hold your gaze on each · " + secs(left(ZodiacRules.Kind.ARCHER));
        }
    }

    // ---- Aquarius: carry starlight from the urn to four basins; haste spills it ----

    static final class Bearer extends StarTrial {
        static final double FULL = 10, NEED = 15;
        final double[][] basins = new double[4][];
        final double[] held = new double[4];
        double carry;

        Bearer(long seed, double[][] motes) {
            super(seed);
            for (int i = 0; i < 4; i++) basins[i] = motes[i * 2];
        }

        @Override
        protected boolean onLawn() {
            return false;
        }

        int filled() {
            int n = 0;
            for (double h : held) if (h >= NEED) n++;
            return n;
        }

        @Override
        protected State step(Mage m, Stage s) {
            if (left(ZodiacRules.Kind.BEARER) <= 0) return fail("Time is up, with " + filled() + " of 4 basins full.");
            if (carry > 0) {
                boolean haste = m.sprint || !m.ground;
                carry = Math.max(0, carry - (haste ? .5 : .05) * STEP / 2);
                s.light(Light.WATER, m.x, m.y + 2.2, m.z);
                if (haste) s.light(Light.WATER, m.x, m.y + .4, m.z);
                if (carry == 0) s.cue(Cue.MISS, m.x, 0, m.z, 1.4f);
            }
            if (carry < FULL && Math.hypot(m.x, m.z) < ZodiacRules.GATHER_RANGE) {
                carry = FULL;
                s.cue(Cue.WARN, 0, 0, 0, 1.3f);
            }
            for (int i = 0; i < 8; i++) s.light(Light.STAR, Math.cos(i * Math.PI / 4), .3, Math.sin(i * Math.PI / 4));
            for (int i = 0; i < 4; i++) {
                double x = basins[i][0], z = basins[i][1];
                boolean full = held[i] >= NEED;
                for (int k = 0; k < 8; k++) s.light(full ? Light.STAR : Light.SIGN, x + Math.cos(k * Math.PI / 4), .2, z + Math.sin(k * Math.PI / 4));
                for (double h = 0; h < held[i]; h += 3) s.light(Light.WATER, x, .3 + h * .15, z);
                if (full || carry <= 0 || far(m.x, m.z, x, z) >= ZodiacRules.GATHER_RANGE) continue;
                held[i] += carry;
                carry = 0;
                s.light(Light.BURST, x, .6, z);
                s.cue(Cue.CHIME, x, 0, z, held[i] >= NEED ? 1.5f : 1);
                if (filled() == 4) return State.CLEAR;
            }
            return State.RUNNING;
        }

        @Override
        public String progress() {
            return "basins " + filled() + "/4 · " + (carry > 0 ? "walk, don't spill: " + "▮".repeat((int) Math.ceil(carry / 2)) : "fill up in the middle") + " · " + secs(left(ZodiacRules.Kind.BEARER));
        }
    }

    // ---- Pisces: two fish on one cord; catch both before the first slips away ----

    static final class Fishes extends StarTrial {
        static final int PAIRS = 5, SLIP = 6 * 20, TURN = 20;
        static final double POOL = 4.6, CATCH = 1.3, SHY = 3;
        final double[] at = {0, Math.PI}, way = {1, -1};
        final int[] turned = new int[2];
        int held = -1, since, pairs;

        Fishes(long seed) {
            super(seed);
        }

        double x(int fish) {
            return POOL * Math.cos(at[fish]);
        }

        double z(int fish) {
            return POOL * Math.sin(at[fish]);
        }

        @Override
        protected State step(Mage m, Stage s) {
            if (left(ZodiacRules.Kind.FISHES) <= 0) return fail("Time is up, with " + pairs + " of " + PAIRS + " pairs caught.");
            if (held >= 0 && t - since > SLIP) {
                s.cue(Cue.MISS, x(held), 0, z(held), 1);
                held = -1;
            }
            double speed = (.21 + .015 * pairs) / POOL;
            for (int i = 0; i < 2; i++) {
                if (i == held) {
                    s.light(Light.STAR, m.x, m.y + 2.3, m.z);
                    continue;
                }
                at[i] += way[i] * speed * STEP;
                double x = x(i), z = z(i);
                for (int k = 0; k < 4; k++) {
                    double b = at[i] - way[i] * k * .12;
                    s.light(k == 0 ? Light.STAR : i == 0 ? Light.SIGN : Light.WATER, POOL * Math.cos(b), .6 + .1 * Math.sin(t * .3 + k), POOL * Math.sin(b));
                }
                double d = far(m.x, m.z, x, z);
                if (d < CATCH && m.y < 1.5) {
                    s.light(Light.BURST, x, .7, z);
                    s.cue(Cue.CHIME, x, 0, z, held < 0 ? 1 : 1.5f);
                    if (held < 0) {
                        held = i;
                        since = t;
                        return State.RUNNING;
                    }
                    held = -1;
                    double away = Math.atan2(-m.z, -m.x);
                    at[0] = away - .5;
                    at[1] = away + .5;
                    return ++pairs >= PAIRS ? State.CLEAR : State.RUNNING;
                }
                // shy: a fish swimming at you turns back, but it can't turn again at once
                boolean ahead = way[i] * (-Math.sin(at[i]) * (m.x - x) + Math.cos(at[i]) * (m.z - z)) > 0;
                if (d < SHY && ahead && t - turned[i] > TURN) {
                    way[i] = -way[i];
                    turned[i] = t;
                }
            }
            return State.RUNNING;
        }

        @Override
        public String progress() {
            return "pairs " + pairs + "/" + PAIRS + (held >= 0 ? " · catch the other: " + secs(Math.max(0, SLIP - (t - since))) : "") + " · " + secs(left(ZodiacRules.Kind.FISHES));
        }
    }
}
