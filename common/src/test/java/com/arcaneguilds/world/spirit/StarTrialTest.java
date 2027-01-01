package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Every keeper's trial, played by a simple bot that moves no faster than a player and reacts as late as one. */
class StarTrialTest {
    private static final double WALK = .2158, SPRINT = .2806;
    /** Spots like an isle's: eight round it, the lawn's middle two blocks off the isle's. */
    private static final double[][] MOTES = new double[8][];

    static {
        for (int i = 0; i < 8; i++) MOTES[i] = new double[] {8.5 * Math.cos(-1.13 + i * Math.PI / 4), 8.5 * Math.sin(-1.13 + i * Math.PI / 4) + 2};
    }

    private static final StarTrial.Stage QUIET = new StarTrial.Stage() {
        public void light(StarTrial.Light kind, double x, double y, double z) {}

        public void cue(StarTrial.Cue cue, double x, double y, double z, float pitch) {}

        public void shove(double x, double z) {}
    };

    /** A player on the lawn: walks, runs, jumps and turns as fast as people do. */
    private static final class Bot {
        double x, y, z, vy, yaw, pitch;
        boolean sprint;

        void go(double tx, double tz, boolean run) {
            double d = Math.hypot(tx - x, tz - z), v = (run ? SPRINT : WALK) * StarTrial.STEP;
            sprint = run && d > .3;
            if (d < 1e-6) return;
            x += (tx - x) / d * Math.min(v, d);
            z += (tz - z) / d * Math.min(v, d);
        }

        void fall() {
            for (int i = 0; i < StarTrial.STEP; i++) {
                y = Math.max(0, y + vy);
                vy = y == 0 ? 0 : (vy - .08) * .98;
            }
        }

        void look(double tx, double ty, double tz) {
            double dx = tx - x, dy = ty - y - 1.62, dz = tz - z, most = Math.toRadians(9) * StarTrial.STEP;
            double wantYaw = Math.atan2(dz, dx), wantPitch = Math.atan2(dy, Math.hypot(dx, dz));
            yaw += Math.clamp(Math.IEEEremainder(wantYaw - yaw, Math.PI * 2), -most, most);
            pitch += Math.clamp(wantPitch - pitch, -most, most);
        }

        StarTrial.Mage mage() {
            return new StarTrial.Mage(x, y, z, y == 0, sprint, Math.cos(pitch) * Math.cos(yaw), Math.sin(pitch), Math.cos(pitch) * Math.sin(yaw));
        }
    }

    private static void play(StarTrial trial, Bot b) {
        switch (trial) {
            case StarTrial.Rush r -> {
                if (r.at >= 0) b.go(r.motes[r.at][0], r.motes[r.at][1], true);
            }
            case StarTrial.Vigil v -> {
                if (v.lands > 0 && v.lands - v.t < 16 && ZodiacRules.struck((b.x - v.sx) * .8, (b.z - v.sz) * .8)) {
                    double r = Math.hypot(b.x, b.z);                     // step out towards the lawn's middle, or round it
                    b.go(r < 2 ? b.x + (b.x - v.sx) + .01 : 0, r < 2 ? b.z + (b.z - v.sz) + .01 : 0, true);
                } else if (v.lands < 0) b.go(0, 0, false);
            }
            case StarTrial.Tide w -> {
                double far = b.x * w.dx + b.z * w.dz - w.at;
                if (w.up && b.y == 0 && far > 0 && far < w.speed * 6) b.vy = .42;
            }
            case StarTrial.Echo e -> {
                if (!e.listening()) b.go(0, 0, false);
                else {
                    int want = e.song[e.heard];
                    b.go(StarTrial.Echo.x(want), StarTrial.Echo.z(want), false);
                }
                // cross by the middle, so as not to touch another star
                if (e.listening() && e.on < 0 && Math.hypot(b.x, b.z) > 3.2 && StarTrial.far(b.x, b.z, StarTrial.Echo.x(e.song[e.heard]), StarTrial.Echo.z(e.song[e.heard])) > 2) b.go(0, 0, false);
            }
            case StarTrial.Scales s -> b.go(Math.clamp(-5 * s.tilt - 3 * s.wind, -5.5, 5.5), 0, true);
            case StarTrial.Archer a -> {
                if (a.up) b.look(a.star()[0], a.star()[1], a.star()[2]);
            }
            case StarTrial.Bearer c -> {
                if (c.carry <= 0) b.go(0, 0, true);
                else for (int i = 0; i < 4; i++)
                    if (c.held[i] < StarTrial.Bearer.NEED) {
                        b.go(c.basins[i][0], c.basins[i][1], false);
                        break;
                    }
            }
            case StarTrial.Fishes f -> {
                int want = f.held == 0 ? 1 : f.held == 1 ? 0 : StarTrial.far(b.x, b.z, f.x(0), f.z(0)) < StarTrial.far(b.x, b.z, f.x(1), f.z(1)) ? 0 : 1;
                b.go(f.x(want) * .97, f.z(want) * .97, true);
            }
            default -> fail("no bot for " + trial);
        }
        b.fall();
    }

    private static StarTrial run(ZodiacRules.Kind kind, long seed, boolean plays) {
        var trial = StarTrial.of(kind, MOTES, seed);
        var bot = new Bot();
        for (int i = 0; i < 20 * 60 * 5; i++) {
            var state = trial.tick(bot.mage(), QUIET);
            assertFalse(trial.progress().isBlank());
            if (state == StarTrial.State.CLEAR) {
                assertTrue(plays, kind + " can't be won by standing still");
                return trial;
            }
            if (state == StarTrial.State.FAILED) {
                assertFalse(trial.why().isBlank());
                return null;
            }
            if (plays) play(trial, bot);
        }
        return fail(kind + " never ends");
    }

    @Test
    void everyTrialCanBeWon() {
        for (var kind : ZodiacRules.Kind.values()) {
            if (kind == ZodiacRules.Kind.CLIMB) continue;
            int won = 0, slowest = 0;
            for (long seed = 0; seed < 40; seed++) {
                var t = run(kind, seed, true);
                if (t == null) continue;
                won++;
                slowest = Math.max(slowest, t.ticks());
            }
            System.out.println(kind + " won " + won + "/40, slowest " + slowest / 20 + " s");
            assertTrue(won >= 32, kind + " won only " + won + " of 40");
            assertTrue(slowest < 20 * 150, kind + " takes too long: " + slowest);
        }
    }

    @Test
    void standingStillLosesAlmostAlways() {
        for (var kind : ZodiacRules.Kind.values()) {
            if (kind == ZodiacRules.Kind.CLIMB) continue;
            for (long seed = 0; seed < 20; seed++) assertNull(run(kind, seed, false), kind.toString());
        }
    }

    @Test
    void leavingTheLawnEndsIt() {
        var trial = StarTrial.of(ZodiacRules.Kind.TIDE, MOTES, 1);
        assertEquals(StarTrial.State.RUNNING, trial.tick(new StarTrial.Mage(0, 0, 0, true, false, 1, 0, 0), QUIET));
        assertEquals(StarTrial.State.FAILED, trial.tick(new StarTrial.Mage(7, 0, 0, true, false, 1, 0, 0), QUIET));
        assertTrue(trial.why().contains("lawn"));
    }

    @Test
    void twelveSignsNineKinds() {
        assertEquals(ZodiacRules.Kind.values().length, Arrays.stream(new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}).mapToObj(ZodiacRules::kind).distinct().count());
    }
}
