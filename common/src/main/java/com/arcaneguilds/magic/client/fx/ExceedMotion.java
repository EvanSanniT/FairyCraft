package com.arcaneguilds.magic.client.fx;

/**
 * How one Exceed moves (Brad, Dec 27 2026): it watches what its Slayer does and turns that into a pose for
 * {@link ExceedShapes} to draw. Everything blends, so it never snaps from one thing to the next.
 * <ul>
 *   <li><b>Beside its Slayer:</b> it blinks, looks around, twitches its ears, washes, stretches, and now and then does
 *       the one thing only it does ({@link Act#SIGNATURE}). It sits down when nothing happens for a while and falls
 *       asleep after a minute.</li>
 *   <li><b>On the way:</b> it trots or runs along on the ground, takes off, flies a lap or two round its Slayer with a
 *       roll in it, and lands to run on.</li>
 *   <li><b>Carrying:</b> it swoops in behind the shoulders, beats harder to climb, folds its wings to dive, leans into
 *       turns, glides when the flight is steady and flattens out in a rush.</li>
 *   <li><b>Answers:</b> its own move for its ability, a cheer for a spell, a flinch for a hit.</li>
 * </ul>
 * Plain numbers without the game, so tests can play it. Only visual, and it allocates nothing while it runs.
 */
public final class ExceedMotion {
    /** Something it does once, for this many ticks. */
    public enum Act {
        NONE(0), WASH(64), STRETCH(48), WAVE(44), DANCE(66), SIGNATURE(64), SUMMON(16), LAND(18), TAP(18), CHEER(20), FLINCH(12);

        public final int ticks;

        Act(int ticks) {
            this.ticks = ticks;
        }

        /** Done out of boredom, so anything else ends it. */
        boolean idle() {
            return this == WASH || this == STRETCH || this == WAVE || this == DANCE || this == SIGNATURE;
        }
    }

    /** What the Slayer does now. Speeds are in blocks a tick, the turn in degrees a tick. */
    public static final class Input {
        public boolean carry, flying, ground, asleep;
        /** Reduced motion: no spins, flips or shakes, and no idle acts. */
        public boolean calm;
        public double speed, rise, turn;
    }

    /** Out of boredom, in any order but never the same twice running; its own thing comes up most. */
    private static final Act[] BORED = {Act.SIGNATURE, Act.WASH, Act.STRETCH, Act.WAVE, Act.DANCE, Act.SIGNATURE};
    /** How fast it circles its Slayer, in radians a tick, and how far away, in blocks. */
    private static final double LAP_SPEED = .105, LAP_RADIUS = 1.3;
    /** A jump doesn't make a running Exceed fly. */
    private static final double AIRBORNE_AFTER = 14;
    public static final int SIT_AFTER = 400, DOZE_AFTER = 1200, CHEER_EVERY = 60;
    /** A trail step that comes this often is one rush. */
    private static final double RUSH_KEEPS = 7;
    private static final double TAU = Math.PI * 2, HALF = Math.PI / 2;
    /** A blink every so often, this long. */
    private static final double BLINK_EVERY = 70, BLINK = 5, LOOK_EVERY = 64;

    private final long seed;
    private String slug = "";
    private double last = Double.NaN, stillSince, nextIdle, actStart, cheeredAt = -1e6, rushedAt = -1e6, actWeight, groundAt = -1e6,
            travelled, flyAfter, angle, laps;
    private int idleCount;
    private Act act = Act.NONE, lastIdle = Act.NONE;
    private boolean calm, wasCarry;

    // How much of each thing it is doing, 0 to 1 (climb and bank from -1 to 1).
    double carry, walk, run, sit, doze, climb, bank, rush, glide, flying, orbit;
    private double wingPhase, gait;

    // The pose, read by ExceedShapes. Angles in radians; [0] is its left (-x), [1] its right.
    /** Where its feet are in the Slayer's body frame, in blocks, and how it is turned there. */
    double x, y, z, pitch, yaw, roll;
    /** Turns about its own middle, on top of the above. */
    double flip, spin, tumble;
    double headPitch, headYaw, headRoll;
    /** 0 hangs down, half pi points ahead, pi points up. Spread is out to the side. */
    final double[] armPitch = new double[2], armSpread = new double[2], legPitch = new double[2], legSpread = new double[2];
    /** How far each ear leans out and lies back. */
    final double[] earOut = new double[2], earBack = new double[2];
    double tailWag, tailLift, tailPhase, eyes, wingOpen, wingSize, wingBeat, wingSweep, wingLift;
    /** Happy's snack: how much of the fish is left while it eats, or 0. */
    double fish;

    public ExceedMotion(long seed) {
        this.seed = seed;
    }

    /** Whether it is on the ground beside its Slayer rather than in the air. */
    public boolean grounded() {
        return carry < .5 && low() > .5;
    }

    /** 0 in the air, 1 on the ground. */
    public double low() {
        return Math.max(walk, sit);
    }

    /** Where it is beside its Slayer, in blocks: to the right, up from the feet, and ahead. */
    public double side() {
        return x;
    }

    public double height() {
        return y;
    }

    public double ahead() {
        return z;
    }

    /** Whether it is flying round its Slayer. */
    public boolean circling() {
        return laps > 0;
    }

    public Act act() {
        return act;
    }

    public double doze() {
        return doze;
    }

    /** Its ability was used. */
    public void tap(double now) {
        begin(Act.TAP, now);
    }

    /** Another piece of the trail of a rush. */
    public void rushStep(double now) {
        rushedAt = now;
    }

    /** Its Slayer cast a spell: it cheers, but not at every one of them. */
    public void cheer(double now) {
        if (now - cheeredAt < CHEER_EVERY && now >= cheeredAt || act != Act.NONE && !act.idle()) return;
        cheeredAt = now;
        begin(Act.CHEER, now);
    }

    /** Its Slayer was hurt. */
    public void flinch(double now) {
        if (act == Act.FLINCH || act == Act.TAP || act == Act.SUMMON) return;
        begin(Act.FLINCH, now);
    }

    private void begin(Act next, double now) {
        act = next;
        actStart = now;
        actWeight = 1;
        stillSince = now;
        nextIdle = now + next.ticks + 80;
    }

    /** Moves on to {@code now} (game time in ticks) and works out the pose. */
    public void step(String slug, Input in, double now) {
        double dt = now - last;
        boolean fresh = !(dt >= 0 && dt < 40) || !slug.equals(this.slug);
        this.slug = slug;
        last = now;
        calm = in.calm;
        boolean moving = in.speed > .025;
        if (fresh) {
            stillSince = now;
            nextIdle = now + 60 + 100 * MoveShapes.hash(seed, 11);
            act = Act.NONE;
            actWeight = 0;
            wasCarry = in.carry;
            travelled = angle = laps = 0;
            flyAfter = 70 + 70 * MoveShapes.hash(seed, 15);
            groundAt = in.ground ? now : -1e6;
            dt = 1e6;
        }
        if (in.ground) groundAt = now;
        boolean ground = now - groundAt < AIRBORNE_AFTER;
        if (moving || in.carry || !ground || in.asleep) stillSince = now;
        if (in.carry != wasCarry) {
            // Buster Drop lets go and strikes at once: that is its landing.
            if (in.carry || act != Act.TAP) begin(in.carry ? Act.SUMMON : Act.LAND, now);
            wasCarry = in.carry;
        }
        double still = now - stillSince;
        lap(in, moving, still, now, Math.min(dt, 5));
        boolean trots = !in.carry && ground && moving && laps == 0, sits = !in.carry && !moving && laps == 0 && still > SIT_AFTER,
                sleeps = !in.carry && (in.asleep || still > DOZE_AFTER);

        carry = ease(carry, in.carry ? 1 : 0, dt, .24);
        flying = ease(flying, in.flying ? 1 : 0, dt, .25);
        walk = ease(walk, trots ? 1 : 0, dt, .35);
        run = ease(run, trots ? clamp((in.speed - .23) / .05, 0, 1) : 0, dt, .25);
        sit = ease(sit, sits ? 1 : 0, dt, .16);
        doze = ease(doze, sleeps ? 1 : 0, dt, .05);
        climb = ease(climb, in.carry ? clamp(in.rise / .4, -1, 1) : 0, dt, .2);
        bank = ease(bank, clamp(in.turn / 9, -1, 1), dt, .18);
        rush = ease(rush, in.carry && now - rushedAt < RUSH_KEEPS && now >= rushedAt ? 1 : 0, dt, .35);
        orbit = ease(orbit, laps > 0 ? 1 : 0, dt, .2);
        glide = ease(glide, in.carry && in.flying && in.speed > .3 && in.rise < .08 ? 1 : 0, dt, .08);

        double ticks = Math.min(dt, 5);
        wingPhase = (wingPhase + ticks * (mix(.3, .5, carry) + .3 * orbit + .3 * Math.max(0, climb) - .22 * glide * (1 - rush) + .5 * rush
                + (act == Act.SUMMON ? .5 : 0))) % TAU;
        gait = (gait + ticks * (.3 + Math.min(in.speed, .5) * 1.7)) % TAU;

        // What it does out of boredom, one thing after another.
        boolean free = !in.carry && !moving && !sleeps && !calm && laps == 0;
        if (act == Act.NONE && free && now >= nextIdle) {
            idleCount++;
            int pick = (int) (MoveShapes.hash(seed + idleCount, 12) * BORED.length);
            while (BORED[pick] == lastIdle) pick = (pick + 1) % BORED.length;
            begin(lastIdle = BORED[pick], now);
            stillSince = now - still;
            actWeight = 0;
            nextIdle = now + act.ticks + 30 + 70 * MoveShapes.hash(seed + idleCount, 13);
        }
        if (act != Act.NONE) {
            boolean over = now - actStart >= act.ticks || now < actStart;
            actWeight = ease(actWeight, over || act.idle() && !free ? 0 : 1, Math.min(dt, 5), act.idle() ? .22 : .6);
            if (over || act.idle() && !free && actWeight < .03) act = Act.NONE;
        }
        pose(now, act == Act.NONE ? 0 : now - actStart);
    }

    /** Runs for a while, then flies round its Slayer, then runs again. Now and then it circles one who stands still, too. */
    private void lap(Input in, boolean moving, double still, double now, double ticks) {
        if (in.carry || calm || in.asleep) {
            laps = 0;
            if (orbit < .02) angle = 0;
            return;
        }
        if (laps > 0) {
            angle += ticks * LAP_SPEED;
            if (angle < laps * TAU) return;
            angle = laps = travelled = 0;
            flyAfter = 90 + 110 * MoveShapes.hash(seed + ++idleCount, 15);
            nextIdle = Math.max(nextIdle, now + 40);
            return;
        }
        if (orbit > .02) return;
        angle = 0;
        travelled += moving ? ticks : ticks * .4;
        if (travelled < flyAfter || act != Act.NONE || still > DOZE_AFTER - 100) return;
        laps = MoveShapes.hash(seed + idleCount, 16) < .4 ? 2 : 1;
    }

    /** One thing on its own, {@code age} ticks into it, for the look bench, previews and tests. */
    public void show(String slug, String what, double age) {
        this.slug = slug;
        last = Double.NaN;
        calm = false;
        act = Act.NONE;
        actWeight = 1;
        carry = walk = run = sit = doze = climb = bank = rush = glide = flying = orbit = laps = angle = 0;
        gait = age * .66 % TAU;
        switch (what) {
            case "idle" -> {}
            case "walk" -> walk = 1;
            case "run" -> {
                walk = run = 1;
                gait = age * .82 % TAU;
            }
            case "circle" -> {
                orbit = laps = 1;
                angle = age * LAP_SPEED % TAU;
            }
            case "sit" -> sit = 1;
            case "doze" -> sit = doze = 1;
            case "carry" -> carry = flying = 1;
            case "climb" -> carry = flying = climb = 1;
            case "dive" -> {
                carry = flying = glide = 1;
                climb = -1;
            }
            case "bank" -> carry = flying = glide = bank = 1;
            case "glide" -> carry = flying = glide = 1;
            case "rush" -> carry = flying = glide = rush = 1;
            case "summon" -> {
                act = Act.SUMMON;
                carry = 1 - Math.exp(-.24 * age);
            }
            case "land" -> {
                act = Act.LAND;
                carry = Math.exp(-.24 * age);
            }
            case "tap" -> {
                act = Act.TAP;
                carry = flying = slug.equals("pantherlily") ? 0 : 1;
            }
            default -> act = Act.valueOf(what.toUpperCase(java.util.Locale.ROOT));
        }
        if (act != Act.NONE && age >= act.ticks) act = Act.NONE;
        wingPhase = age * (mix(.3, .5, carry) + .3 * orbit + .3 * Math.max(0, climb) - .22 * glide * (1 - rush) + .5 * rush) % TAU;
        pose(age, act == Act.NONE ? 0 : age);
    }

    // ---- The pose ----

    private void pose(double now, double age) {
        double me = now + 40 * MoveShapes.hash(seed, 14);
        rest(now, me);
        ground(now, me);
        circle(now);
        carried(now);
        if (act != Act.NONE) act(clamp(age / act.ticks, 0, 1), age, actWeight);
        if (calm) flip = spin = tumble = 0;
        // Asleep is asleep, whatever else goes on.
        eyes = Math.min(eyes, 1 - clamp(doze * 1.4 - .2, 0, 1));
        eyes = clamp(eyes, 0, 1.25);
    }

    /** Beside the shoulder on small wings. */
    private void rest(double now, double me) {
        double sway = temper();
        x = .80;
        y = 1.12 + Math.sin(now * .11) * .05;
        z = -.12;
        pitch = -.06 + Math.sin(now * .055) * .03;
        yaw = -.25;
        roll = Math.sin(now * .08) * .04;
        flip = spin = tumble = fish = 0;

        // It looks around: a new way every few seconds, with a quick turn of the head between.
        long k = (long) Math.floor(me / LOOK_EVERY);
        double turn = smooth(clamp((me / LOOK_EVERY - k) * 7, 0, 1));
        double awake = 1 - doze;
        headYaw = mix(look(k - 1, 21), look(k, 21), turn) * .55 * awake;
        headPitch = mix(look(k - 1, 22), look(k, 22), turn) * .16 * awake;
        headRoll = mix(look(k - 1, 23), look(k, 23), turn) * .13 * awake + (slug.equals("frosch") ? Math.sin(now * .09) * .1 : 0);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            armPitch[i] = Math.sin(now * .2) * .12 * side;
            armSpread[i] = .15 + Math.sin(now * .11 + .6) * .05;
            legPitch[i] = -.12 + Math.sin(now * .13 + i * 1.9) * .16;
            legSpread[i] = .1;
            earOut[i] = earBack[i] = 0;
            // An ear flicks now and then.
            double t = me / 53 + i * .37, in = (t - Math.floor(t)) * 53;
            if (in < 7 && MoveShapes.hash((long) Math.floor(t) + seed, 24 + i) < .45) earOut[i] = Math.sin(in / 7 * TAU) * .35;
        }
        tailWag = .6 * sway;
        tailPhase = now * .18 * sway;
        tailLift = 0;
        eyes = 1 - blink(me);
        wingOpen = 1;
        wingSize = 0;
        wingBeat = .3;
        wingSweep = wingLift = 0;
    }

    /** On its own legs, sitting, asleep. */
    private void ground(double now, double me) {
        double w = walk * (1 - sit);
        if (w > 0) {
            double s = Math.sin(gait), hop = Math.abs(Math.cos(gait));
            x = mix(x, .78, w);
            y = mix(y, .02 + hop * mix(.05, .1, run), w);
            z = mix(z, -.06, w);
            pitch = mix(pitch, -.05 - .2 * run, w);
            yaw = mix(yaw, s * .07, w);
            roll = mix(roll, s * mix(.07, .04, run), w);
            headPitch = mix(headPitch, .04 + .16 * run + hop * .05, w);
            headYaw *= 1 - .6 * w;
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                legPitch[i] = mix(legPitch[i], s * side * mix(.75, 1.05, run), w);
                legSpread[i] = mix(legSpread[i], .05, w);
                // Running, the arms stream out behind.
                armPitch[i] = mix(armPitch[i], mix(-s * side * .7, -1.15 + s * side * .12, run), w);
                armSpread[i] = mix(armSpread[i], mix(.15, .4, run), w);
                earBack[i] = mix(earBack[i], .15 + .5 * run, w);
            }
            tailLift = mix(tailLift, .35 + .3 * run, w);
            tailWag = mix(tailWag, .5, w);
            tailPhase = mix(tailPhase, gait, w > .5 ? 1 : 0);
            wingOpen = Math.min(wingOpen, 1 - w);
            wingBeat *= 1 - w;
        }
        if (sit > 0) {
            // Its legs are three pixels long: sitting, it is that much lower.
            double breath = Math.sin(now * mix(.1, .055, doze));
            x = mix(x, .78, sit);
            y = mix(y, -.07, sit);
            z = mix(z, .04, sit);
            pitch = mix(pitch, .06 + breath * .015 - .1 * doze, sit);
            yaw = mix(yaw, -.12, sit);
            roll = mix(roll, 0, sit);
            for (int i = 0; i < 2; i++) {
                legPitch[i] = mix(legPitch[i], 1.45 + (doze < .3 ? Math.sin(now * .12 + i * 2.4) * .1 : 0), sit);
                legSpread[i] = mix(legSpread[i], .28, sit);
                armPitch[i] = mix(armPitch[i], .42 + breath * .04, sit);
                armSpread[i] = mix(armSpread[i], .02, sit);
            }
            tailLift = mix(tailLift, -.45, sit);
            tailWag = mix(tailWag, .7 * (1 - .8 * doze), sit);
            wingOpen = Math.min(wingOpen, 1 - sit);
            wingBeat *= 1 - sit;
        }
        if (doze > 0) {
            // The head sinks, sinks, and comes up with a start.
            double t = me / 130 - Math.floor(me / 130), nod = t < .9 ? smooth(t / .9) : 1 - smooth((t - .9) / .1);
            headPitch = mix(headPitch, -.22 - .3 * nod, doze);
            headRoll = mix(headRoll, .16, doze);
            headYaw *= 1 - doze;
            for (int i = 0; i < 2; i++) earOut[i] = mix(earOut[i], .3, doze);
        }
    }

    /** Round its Slayer, nose along the circle, leaning in, with a roll half way. */
    private void circle(double now) {
        if (orbit <= 0) return;
        double o = smooth(orbit), a = angle % TAU, turned = a > Math.PI ? a - TAU : a;
        x = mix(x, LAP_RADIUS * Math.cos(a), o);
        z = mix(z, LAP_RADIUS * Math.sin(a), o);
        y = mix(y, 1.3 + .32 * Math.sin(a * 2) + .04 * Math.sin(now * .3), o);
        yaw = mix(yaw, -turned, o);
        roll = mix(roll, -.38, o);
        pitch = mix(pitch, -.12 + .22 * Math.cos(a * 2), o);
        tumble = -TAU * smooth((a - 2.3) / 1.5) * (a < 3.8 ? 1 : 0);
        headYaw = mix(headYaw, -.35, o);
        headPitch = mix(headPitch, .14, o);
        headRoll = mix(headRoll, .1, o);
        double kick = Math.sin(now * .3) * .12;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            armPitch[i] = mix(armPitch[i], mix(1.9, -.5, clamp(.5 - .5 * Math.cos(a), 0, 1)), o);
            armSpread[i] = mix(armSpread[i], .45, o);
            legPitch[i] = mix(legPitch[i], -.75 + kick * side, o);
            legSpread[i] = mix(legSpread[i], .1, o);
            earBack[i] = mix(earBack[i], .4, o);
        }
        tailLift = mix(tailLift, -.3, o);
        tailWag = mix(tailWag, .7, o);
        wingOpen = mix(wingOpen, 1, o);
        wingSize = .45 * o;
        wingBeat = mix(wingBeat, .42, o);
        wingSweep = .2 * o;
    }

    /** Behind the shoulders, holding on to them. */
    private void carried(double now) {
        if (carry <= 0) return;
        double c = smooth(carry), up = Math.max(0, climb), down = Math.max(0, -climb) * (1 - rush), arc = Math.sin(Math.PI * c);
        x = mix(x, 0, c);
        // It comes round the back, not through it.
        y = mix(y, 1.06 + Math.sin(now * .28) * .03 * (1 - glide * .6), c) + arc * .22;
        z = mix(z, -.45, c) - arc * .38;
        pitch = mix(pitch, mix(.08, .18, flying) + up * .1 - down * .12 - rush * .1, c);
        yaw = mix(yaw, 0, c);
        roll = mix(roll, bank * .42, c);
        headYaw = mix(headYaw * .5, bank * .45, c * .7);
        headPitch = mix(headPitch, up * .22 - down * .18 - rush * .12 + .04 * Math.sin(now * .09), c);
        headRoll = mix(headRoll, -bank * .15, c);
        double kick = Math.sin(now * .22);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            armPitch[i] = mix(armPitch[i], HALF + .15, c);
            armSpread[i] = mix(armSpread[i], .05, c);
            // The legs hang and paddle, and trail behind when it is fast.
            legPitch[i] = mix(legPitch[i], -.34 - .35 * glide - .55 * rush + kick * side * .14 * (1 - rush) + up * .3 * kick * side, c);
            legSpread[i] = mix(legSpread[i], .1 * (1 - rush), c);
            earBack[i] = mix(earBack[i], .2 * glide + .45 * down + .8 * rush, c);
        }
        tailWag = mix(tailWag, .6 - .35 * glide + .15 * rush, c);
        tailPhase = mix(tailPhase, now * (.36 + .5 * rush), c > .5 ? 1 : 0);
        tailLift = mix(tailLift, -.3 * glide - .6 * rush + .2 * down, c);
        wingSize = mix(wingSize, 1, c);
        wingOpen = mix(wingOpen, 1 - .45 * down, c);
        wingBeat = mix(wingBeat, .45 + .25 * up - .3 * glide * (1 - rush) - .1 * down - .18 * rush, c);
        wingSweep = mix(wingSweep, 0, c) + c * (.7 * rush + .5 * down);
        wingLift = c * (.12 * glide - .15 * rush);
    }

    private void act(double t, double age, double w) {
        // Up, a while, down again.
        double e = smooth(clamp(t * 5, 0, 1)) * smooth(clamp((1 - t) * 5, 0, 1)) * w;
        double once = smooth(clamp(t * 1.15, 0, 1));
        switch (act) {
            case WASH -> {
                // Licks a paw and rubs it over an ear.
                double rub = Math.sin(age * .42);
                arm(1, 1.85 + rub * .3, -.12, e);
                headPitch = mix(headPitch, -.22 + rub * .1, e);
                headRoll = mix(headRoll, .28 + rub * .08, e);
                headYaw = mix(headYaw, .25, e);
                earOut[1] = mix(earOut[1], .25 + rub * .25, e);
                eyes = Math.min(eyes, 1 - e);
            }
            case STRETCH -> {
                // Paws up, back arched, a big yawn with the eyes shut, then a shake of the head.
                double reach = smooth(clamp(t * 3, 0, 1)) * smooth(clamp((.8 - t) * 6, 0, 1)) * w, shake = t > .8 ? Math.sin(age * 1.6) * (1 - t) * 5 * w : 0;
                for (int i = 0; i < 2; i++) {
                    arm(i, 2.95, .35, reach);
                    legPitch[i] = mix(legPitch[i], -.3, reach * (1 - sit));
                    earBack[i] = mix(earBack[i], .5, reach);
                }
                pitch += .22 * reach;
                headPitch = mix(headPitch, .38, reach);
                headYaw += shake * .3;
                tailLift += .6 * reach;
                wingLift += .4 * reach;
                eyes = Math.min(eyes, 1 - reach);
            }
            case WAVE -> {
                // Hello!
                double to = Math.sin(age * .55);
                arm(1, 2.6, .95 + to * .4, e);
                headYaw = mix(headYaw, 0, e);
                headRoll = mix(headRoll, .2 + to * .05, e);
                roll += to * .04 * e;
                tailWag += .4 * e;
                eyes = Math.max(eyes, 1 + .15 * e);
            }
            case DANCE -> {
                // Side to side with the arms swinging across, and once round at the end.
                double beat = Math.sin(age * .38), up = Math.abs(Math.cos(age * .38));
                x += beat * .07 * e * (1 - sit);
                y += up * .05 * e;
                roll += beat * .2 * e;
                spin = sit > .5 ? 0 : TAU * smooth((t - .68) * 4.2);
                for (int i = 0; i < 2; i++) {
                    int side = i == 0 ? -1 : 1;
                    arm(i, 1.5 + beat * side * .9, .35, e);
                    legPitch[i] = mix(legPitch[i], beat * side * .6, e * (1 - sit));
                }
                headRoll = mix(headRoll, -beat * .22, e);
                tailWag += .5 * e;
            }
            case SIGNATURE -> signature(t, age, e);
            case SUMMON -> {
                // One hard beat and a roll on the way in.
                double k = Math.sin(Math.PI * t) * w;
                tumble = -TAU * once;
                wingLift += .5 * k;
                wingBeat += .35 * k;
                eyes = Math.max(eyes, 1 + .25 * k);
            }
            case LAND -> {
                // A flip back to its place, then the paws up: there!
                double k = Math.sin(Math.PI * clamp(t * 1.6, 0, 1)), ta = smooth(clamp((t - .45) * 6, 0, 1)) * smooth(clamp((1 - t) * 6, 0, 1)) * w;
                flip = TAU * smooth(clamp(t * 1.7, 0, 1));
                y += .18 * k;
                for (int i = 0; i < 2; i++) arm(i, 2.5, .7, ta);
            }
            case TAP -> ability(t, age, w, once);
            case CHEER -> {
                // Points where the spell went and bounces; with its paws full it only lifts its head and wings.
                double bounce = Math.abs(Math.sin(age * .45)), free = e * (1 - carry);
                y += bounce * .07 * free;
                arm(1, 1.75 + bounce * .25, .1, free);
                arm(0, 2.6, .5, free * bounce);
                headPitch = mix(headPitch, .16, e);
                headYaw *= 1 - e;
                wingLift += .3 * e * carry;
                tailWag += .4 * e;
                eyes = Math.max(eyes, 1 + .2 * e);
            }
            case FLINCH -> {
                double k = (1 - t) * (1 - t) * w;
                pitch += .28 * k * (1 - .6 * carry);
                y -= .05 * k;
                roll += calm ? 0 : Math.sin(age * 2.2) * .12 * k;
                for (int i = 0; i < 2; i++) {
                    arm(i, 1.95, -.3, k * (1 - carry));
                    earOut[i] = mix(earOut[i], .6, k);
                    earBack[i] = mix(earBack[i], .7, k);
                    legPitch[i] = mix(legPitch[i], .8, k * .6);
                }
                headPitch = mix(headPitch, -.3, k);
                eyes = Math.min(eyes, 1 - clamp(k * 2.5, 0, 1));
            }
            default -> {}
        }
    }

    /** What only this one does when it is bored. */
    private void signature(double t, double age, double e) {
        switch (slug) {
            case "carla" -> {
                // Folds her arms and turns her nose up.
                double huff = Math.sin(clamp((t - .35) * 5, 0, 1) * Math.PI) * e;
                for (int i = 0; i < 2; i++) arm(i, 1.2, -.75, e);
                headYaw = mix(headYaw, .75, e);
                headPitch = mix(headPitch, .24 + .1 * huff, e);
                y += .03 * huff;
                tailWag += .5 * huff;
                eyes = Math.min(eyes, 1 - e);
            }
            case "pantherlily" -> {
                // Trains: left, right, left, right.
                double beat = age * .5, punch = Math.sin(beat);
                for (int i = 0; i < 2; i++) {
                    int side = i == 0 ? -1 : 1;
                    double out = Math.max(0, punch * side);
                    arm(i, mix(2.1, HALF, out), mix(-.1, -.02, out), e);
                    legPitch[i] = mix(legPitch[i], .3 * side, e * (1 - sit));
                }
                yaw += -punch * .4 * e;
                headYaw = mix(headYaw, punch * .4, e);
                headPitch = mix(headPitch, -.08, e);
                pitch -= .1 * e;
                tailWag *= 1 - .6 * e;
            }
            case "lector" -> {
                // A turn on the spot, an arm in the air, and a bow to nobody in particular.
                double bow = smooth(clamp((t - .6) * 8, 0, 1)) * e, pose = e - bow;
                spin = TAU * smooth(clamp(t * 2.6, 0, 1));
                arm(1, 2.85, .35, pose);
                arm(0, .5, .75, pose);
                arm(1, 1.0, -.7, bow);
                arm(0, -.4, .9, bow);
                pitch -= .42 * bow;
                headPitch = mix(headPitch, .2, pose);
                eyes = Math.min(eyes, 1 - bow);
            }
            case "frosch" -> {
                // Both paws up, hop, hop, and the head goes from side to side.
                double hop = Math.abs(Math.sin(age * .3)), side = Math.sin(age * .3);
                y += hop * .13 * e;
                for (int i = 0; i < 2; i++) {
                    arm(i, 2.75 + hop * .2, .45, e);
                    legPitch[i] = mix(legPitch[i], .5 * hop, e * (1 - sit));
                    legSpread[i] = mix(legSpread[i], .1 + .4 * hop, e * (1 - sit));
                }
                roll += side * .12 * e;
                headRoll = mix(headRoll, side * .3, e);
            }
            case "volt" -> {
                // It charges up, fur on end, and shakes it all off.
                double load = smooth(clamp(t * 2.4, 0, 1)) * (1 - smooth((t - .5) / .1)) * e, off = Math.sin(clamp((t - .55) / .45, 0, 1) * Math.PI) * e;
                for (int i = 0; i < 2; i++) {
                    arm(i, .3, 1.1 + .1 * Math.sin(age * 2.9 + i), Math.max(load, off * .6));
                    legSpread[i] = mix(legSpread[i], .5, load);
                    earOut[i] = mix(earOut[i], -.12, load) + off * .5 * Math.sin(age * 1.5 + i);
                }
                roll += Math.sin(age * 3.1) * .03 * load + Math.sin(age * 1.5) * .26 * off;
                headRoll += -Math.sin(age * 1.5 + .7) * .4 * off;
                tailLift += .9 * load;
                tailWag += .6 * off;
                eyes = off > .15 ? Math.min(eyes, 1 - off) : Math.max(eyes, 1 + .25 * load);
            }
            case "nox" -> {
                // Rubs its chin, has an idea, and floats a slow snake's S.
                double idea = smooth(clamp((t - .55) * 9, 0, 1)) * e, think = e - idea;
                arm(1, 1.8 + Math.sin(age * .3) * .12, -.5, think);
                arm(0, 1.15, -.7, think);
                headPitch = mix(headPitch, -.14, think);
                headRoll = mix(headRoll, .22, think);
                eyes = Math.min(eyes, 1 - .55 * think);
                arm(1, 2.9, .1, idea);
                eyes = Math.max(eyes, 1.2 * idea);
                x += Math.sin(t * TAU) * .07 * e * (1 - sit);
                roll += Math.sin(t * TAU) * .14 * e;
                tailWag += .8 * e;
            }
            default -> {
                // Happy has a fish with it. Three bites and it is gone.
                double bite = Math.max(0, Math.sin(age * .36));
                fish = e < .05 ? 0 : clamp(1.15 - Math.floor(t * 3.6) * .27, .2, 1);
                for (int i = 0; i < 2; i++) arm(i, 1.75 + bite * .15, -.42, e);
                headPitch = mix(headPitch, .06 - bite * .24, e);
                headYaw *= 1 - e;
                tailWag += .4 * e;
                y += bite * .02 * e;
                eyes = Math.min(eyes, 1 - .85 * e * (bite > .35 ? 1 : 0));
            }
        }
    }

    /** Its body does its ability too: Max Speed, Premonition, Buster Drop, Halo Switch, Ribbit Switch, Static Snap, Venom Haze. */
    private void ability(double t, double age, double w, double once) {
        double k = Math.sin(Math.PI * t) * w, snap = (1 - t) * (1 - t) * w;
        switch (slug) {
            case "happy" -> {
                // A roll along the way it shoots.
                tumble = TAU * once;
                wingSweep += .8 * k;
                for (int i = 0; i < 2; i++) {
                    legPitch[i] = mix(legPitch[i], -1.1, k);
                    earBack[i] = mix(earBack[i], .8, k);
                }
                tailLift -= .5 * k;
            }
            case "carla" -> {
                // Everything stops: wings held wide, eyes wide, head up, seeing it before it comes.
                wingBeat *= 1 - k;
                wingLift += .55 * k;
                headPitch = mix(headPitch, .34, k);
                headYaw *= 1 - k;
                headRoll *= 1 - k;
                y += .06 * k;
                eyes = Math.max(eyes, 1 + .25 * k);
            }
            case "pantherlily" -> {
                // Fists over the head, and down with all it has.
                double up = smooth(clamp(t * 3.4, 0, 1)) * (1 - smooth(clamp((t - .32) * 7, 0, 1))), hit = smooth(clamp((t - .32) * 7, 0, 1)) * smooth(clamp((1 - t) * 4, 0, 1));
                for (int i = 0; i < 2; i++) {
                    arm(i, 3.05, -.12, up * w);
                    arm(i, .75, -.1, hit * w);
                    legPitch[i] = mix(legPitch[i], .7, hit * w);
                    legSpread[i] = mix(legSpread[i], .4, hit * w);
                }
                pitch += (.25 * up - .5 * hit) * w;
                y += (.16 * up - .3 * hit) * w;
                wingLift += (.5 * up - .5 * hit) * w;
                headPitch = mix(headPitch, .15, hit * w);
            }
            case "lector" -> {
                spin = TAU * once;
                for (int i = 0; i < 2; i++) arm(i, HALF, 1.2, k);
                headPitch = mix(headPitch, .25, k);
                wingLift += .3 * k;
            }
            case "frosch" -> {
                // Curls up and leaps over like a frog.
                flip = -TAU * once;
                for (int i = 0; i < 2; i++) {
                    legPitch[i] = mix(legPitch[i], 1.3, k);
                    legSpread[i] = mix(legSpread[i], .45, k);
                }
                headPitch = mix(headPitch, -.25, k);
            }
            case "volt" -> {
                // Stiff as a bolt, shaking.
                if (!calm) {
                    x += Math.sin(age * 5.1) * .03 * snap;
                    roll += Math.sin(age * 4.3) * .22 * snap;
                }
                for (int i = 0; i < 2; i++) {
                    legSpread[i] = mix(legSpread[i], .7, k);
                    earOut[i] = mix(earOut[i], -.12, k);
                }
                tailLift += 1.1 * k;
                wingLift += .5 * snap;
                eyes = Math.max(eyes, 1 + .25 * k);
            }
            case "nox" -> {
                // Slow, wide sweeps of the wings that spread the haze, the body winding along.
                yaw += Math.sin(t * TAU) * .5 * w;
                roll += Math.sin(t * TAU + 1) * .25 * k;
                wingBeat += .35 * k;
                wingLift -= .2 * k;
                tailWag += 1.1 * k;
                eyes = Math.min(eyes, 1 - .45 * k);
            }
            default -> {}
        }
    }

    // ---- Small helpers ----

    /** Brings arm {@code i} towards a place by {@code w}, off whatever it was holding. */
    private void arm(int i, double pitch, double spread, double w) {
        // The head is wider than the shoulders: a raised arm goes past it, not into it.
        double past = smooth((pitch - 2.2) / .3) * .85;
        armPitch[i] = mix(armPitch[i], pitch, w);
        armSpread[i] = mix(armSpread[i], Math.max(spread, past), w);
    }

    /** How lively the tail is. */
    private double temper() {
        return switch (slug) {
            case "carla", "nox" -> .8;
            case "pantherlily" -> .65;
            case "volt" -> 1.5;
            case "lector" -> 1;
            default -> 1.2;
        };
    }

    /** How far up its wings are now, for the feather that follows {@code lag} behind the first. */
    double beat(double lag) {
        double a = wingPhase - lag;
        // Down fast, up slowly.
        return Math.sin(a + .35 * Math.sin(a)) * wingBeat + wingLift;
    }

    private double blink(double me) {
        long k = (long) Math.floor(me / BLINK_EVERY);
        double at = me - k * BLINK_EVERY - 24 - 38 * MoveShapes.hash(k + seed, 25);
        return at > 0 && at < BLINK ? Math.sin(at / BLINK * Math.PI) : 0;
    }

    private double look(long k, int salt) {
        return MoveShapes.hash(k + seed * 7, salt) * 2 - 1;
    }

    private static double ease(double from, double to, double dt, double rate) {
        double v = to + (from - to) * Math.exp(-rate * dt);
        return Math.abs(v - to) < 1e-3 ? to : v;
    }

    static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double smooth(double t) {
        t = clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
