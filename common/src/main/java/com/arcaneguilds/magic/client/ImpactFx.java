package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.client.fx.Debris;
import com.arcaneguilds.magic.client.fx.Decals;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.SchoolFx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Game side of the L4 impact toolkit: what a hit, a miss or a clash looks and sounds like on this
 * client. A heavy hit lands with a flash on the target, a 3-tick hit pause of magic effects, a
 * ground ring, debris, a mark and a light shake within 6 blocks. Everything runs on an fx clock
 * that stops during the hit pause; server time never pauses.
 */
public final class ImpactFx {
    private ImpactFx() {}

    static final Decals DECALS = new Decals();
    static final Debris DEBRIS = new Debris();
    static final Impacts.Pause PAUSE = new Impacts.Pause();
    static final Impacts.Shake SHAKE = new Impacts.Shake();

    private static final int RINGS = 16, FLASHES = 16;
    private static final double[] ringX = new double[RINGS], ringY = new double[RINGS], ringZ = new double[RINGS],
            ringR = new double[RINGS], ringBorn = new double[RINGS];
    private static final int[] ringRgb = new int[RINGS];
    private static int ringNext;
    private static final int[] flashEntity = new int[FLASHES];
    private static final double[] flashBorn = new double[FLASHES];
    private static final Impacts.Status[] flashStatus = new Impacts.Status[FLASHES];
    private static int flashNext;

    private static final int DOMES = 8, BURNS = 16;
    private static final double[] domeX = new double[DOMES], domeY = new double[DOMES], domeZ = new double[DOMES],
            domeBorn = new double[DOMES];
    private static int domeNext;
    private static final int[] burnEntity = new int[BURNS];
    private static final double[] burnUntil = new double[BURNS];
    private static final boolean[] burnFrost = new boolean[BURNS];
    private static int burnNext;
    // Step 4.1 read-at-range starburst impact flashes sized by damage.
    private static final int BURSTS = 16;
    private static final double[] burstX = new double[BURSTS], burstY = new double[BURSTS], burstZ = new double[BURSTS],
            burstSize = new double[BURSTS], burstBorn = new double[BURSTS];
    private static final int[] burstRgb = new int[BURSTS];
    private static int burstNext;
    private static final com.arcaneguilds.magic.client.fx.FxMesh BURST_STAR = Primitives.star(6, .42);

    /** Magic-effects time in ticks: client ticks that were not hit-paused. */
    private static long clock;
    /** The spell style of whoever lit it. */
    private static final com.arcaneguilds.magic.client.fx.SpellPaint[] burnPaint = new com.arcaneguilds.magic.client.fx.SpellPaint[BURNS];
    private static boolean shakeOn = true;

    static {
        resetSlots();
    }

    private static void resetSlots() {
        for (int i = 0; i < RINGS; i++) ringBorn[i] = -1000;
        for (int i = 0; i < FLASHES; i++) flashBorn[i] = -1000;
        for (int i = 0; i < BURSTS; i++) burstBorn[i] = -1000;
        for (int i = 0; i < DOMES; i++) domeBorn[i] = -1000;
        for (int i = 0; i < BURNS; i++) burnUntil[i] = -1000;
    }

    private static Path shakeSetting() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-no-shake");
    }

    static void init() {
        shakeOn = !Files.isRegularFile(shakeSetting());
    }

    static void shake(boolean on) {
        shakeOn = on;
        try {
            if (on) Files.deleteIfExists(shakeSetting());
            else {
                Files.createDirectories(shakeSetting().getParent());
                Files.writeString(shakeSetting(), "off");
            }
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to save FairyCraft shake setting", e);
        }
        var player = Minecraft.getInstance().player;
        if (player != null)
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    on ? "arcaneguilds.shake.on" : "arcaneguilds.shake.off"), true);
    }

    static double now(float partial) {
        return clock + (PAUSE.active() ? 0 : partial);
    }

    /** One client tick. Returns false while the hit pause holds magic effects still. */
    static boolean tick() {
        if (PAUSE.frozen()) return false;
        clock++;
        DEBRIS.tick();
        DECALS.tick(clock);
        tickBurns();
        return true;
    }

    /** Bench only: ages debris by one tick so a captured beat shows shards already flying. */
    static void tickDebrisForBench() {
        DEBRIS.tick();
    }

    static void clear() {
        DECALS.clear();
        DEBRIS.clear();
        PAUSE.clear();
        SHAKE.clear();
        resetSlots();
    }

    static boolean idle() {
        return DECALS.live() == 0 && DEBRIS.live() == 0 && clock - newest() > 20;
    }

    private static double newest() {
        double n = -1000;
        for (double b : ringBorn) n = Math.max(n, b);
        for (double b : flashBorn) n = Math.max(n, b);
        for (double b : domeBorn) n = Math.max(n, b);
        for (double b : burnUntil) n = Math.max(n, b - 20);
        return n;
    }

    private static FxBudget budget() {
        return MagicFx.PARTICLES.budget();
    }

    private static double distance(Vec3 at) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(at);
    }

    /** Top of the first solid block at or up to 6 blocks below {@code at}, or NaN if none. */
    static double ground(Level level, Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int i = 0; i < 7; i++, p.move(Direction.DOWN)) {
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (!shape.isEmpty() && p.getY() + shape.max(Direction.Axis.Y) <= at.y + .01)
                return p.getY() + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    static Decals.Mark mark(MoveDef m) {
        return FxPresets.get(m).mark();
    }

    /** Decal tint: dark marks take a dark shade of the school colour, frost and splash stay light. */
    static int markRgb(MoveDef m) {
        SchoolFx s = MagicFx.school(m);
        int primary = MagicFx.tint(m, clock);
        return switch (mark(m)) {
            case FROST -> MagicFx.painted(0xD8F6FF);
            case SPLASH -> MagicFx.painted(0x3A6FB0);
            case STAR -> Materials.darken(primary, .55f);
            default -> primary != s.primary ? Materials.darken(primary, .4f) : Materials.darken(MagicFx.painted(s.edge), .35f);
        };
    }

    /** A mark on the ground under {@code at} (step 2.20: Fire Thrust's scorch, Earth Slide's cracks). Visual only. */
    static void groundMark(Decals.Mark mark, Vec3 at, double radius, int rgb) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || budget().level() == FxBudget.Level.MINIMAL) return;
        double g = ground(mc.level, at.add(0, .5, 0));
        if (Double.isNaN(g) || at.y - g > 3) return;
        DECALS.add(mark, at.x, g, at.z, radius, rgb, clock, budget().decalTicks());
    }

    private static void decal(MoveDef m, Vec3 at, double radius, double born) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || budget().level() == FxBudget.Level.MINIMAL) return;
        double g = ground(mc.level, at);
        if (Double.isNaN(g) || at.y - g > 3) return;
        DECALS.add(mark(m), at.x, g, at.z, radius, markRgb(m), born, budget().decalTicks());
    }

    private static void ring(MoveDef m, Vec3 at, double radius, double born) {
        var mc = Minecraft.getInstance();
        double g = mc.level == null ? Double.NaN : ground(mc.level, at);
        int i = ringNext;
        ringNext = (ringNext + 1) % RINGS;
        ringX[i] = at.x;
        ringY[i] = Double.isNaN(g) ? at.y - 1 : g;
        ringZ[i] = at.z;
        ringR[i] = radius;
        ringBorn[i] = born;
        ringRgb[i] = MagicFx.tint(m, clock);
    }

    /** A ring over the ground under {@code at}. */
    static void ring(Vec3 at, double radius, int rgb) {
        int i = ringNext;
        ring(null, at, radius, clock);
        ringRgb[i] = rgb;
    }

    private static void flash(Vec3 at, SchoolFx school, double born) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        LivingEntity best = null;
        double bestD = 2.25;
        for (var e : mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.5))) {
            double d = e.getBoundingBox().getCenter().distanceToSqr(at);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        if (best == null) return;
        int i = flashNext;
        flashNext = (flashNext + 1) % FLASHES;
        flashEntity[i] = best.getId();
        flashBorn[i] = born;
        flashStatus[i] = Impacts.Status.of(school);
    }

    /** A move struck a target at {@code at}. */
    static void hit(MoveDef m, Vec3 at, boolean heavy) {
        hit(m, at, heavy, 0, heavy ? 12f : 5f);
    }

    static void hit(MoveDef m, Vec3 at, boolean heavy, int aged) {
        hit(m, at, heavy, aged, heavy ? 12f : 5f);
    }

    /**
     * A hit that happened {@code aged} fx ticks ago, with damage-scaled flash, ring and decal so hits
     * read cleanly from range (Step 4.1).
     */
    static void hit(MoveDef m, Vec3 at, boolean heavy, int aged, float damage) {
        SchoolFx school = MagicFx.school(m);
        double born = clock - aged;
        float dmg = Math.max(2f, damage);
        boolean coldFire = m != null && "arcaneguilds:blue_fire".equals(m.id());
        flash(at, coldFire ? SchoolFx.ICE_MAKE : school, born);
        // Starburst impact flash sized by damage (reads clearly from 20+ blocks away).
        int bi = burstNext;
        burstNext = (burstNext + 1) % BURSTS;
        burstX[bi] = at.x;
        burstY[bi] = at.y;
        burstZ[bi] = at.z;
        burstSize[bi] = Math.clamp(.5 + dmg * .075, .5, 2.25);
        burstBorn[bi] = born;
        burstRgb[bi] = coldFire ? MagicFx.painted(0x7CEBFF) : MagicFx.tint(m, clock);

        if (school == SchoolFx.FIRE && aged == 0) burn(at, coldFire);
        if (aged == 0) {
            SoundStacks.play(m, SoundStacks.Beat.IMPACT, at);
            SoundStacks.play(heavy ? SoundStacks.HEAVY : SoundStacks.HIT, at);
        }
        double d = distance(at);
        double ringRad = Math.clamp(1.25 + dmg * .14, 1.25, 4.4);
        double decalRad = Math.clamp(.4 + dmg * .045, .4, 1.65);
        if (!heavy) {
            decal(m, at, decalRad, born);
            if (dmg >= 6f) ring(m, at, ringRad, born);
            return;
        }
        ring(m, at, Math.max(2.2, ringRad), born);
        decal(m, at, Math.max(.9, decalRad), born);
        if (budget().level() != FxBudget.Level.MINIMAL && FxBudget.detail(d) > 0) {
            var mc = Minecraft.getInstance();
            double g = mc.level == null ? Double.NaN : ground(mc.level, at);
            DEBRIS.burst(LedgerEffects.material(m), budget().level() == FxBudget.Level.FULL ? 7 : 4,
                    at.x, at.y, at.z, Double.isNaN(g) ? at.y - 1.2 : g, 1);
            for (int i = 0; i < aged; i++) DEBRIS.tick();
        }
        if (aged > 0) return;
        // Part 5: the hit pause grows with the hit (1 to 3 ticks; the VFX spec caps it at 3).
        if (!LedgerEffects.low() && d < 24) PAUSE.hit(dmg >= 14f ? 3 : dmg >= 8f ? 2 : 1);
        if (!LedgerEffects.low() && shakeOn) SHAKE.hit(d, clock);
    }

    private static final com.arcaneguilds.magic.client.fx.FxParticles.Style LICK =
            new com.arcaneguilds.magic.client.fx.FxParticles.Style(SchoolFx.FIRE, .04, .5, 1, -.003f, .9f, .16f, 6, 10,
                    com.arcaneguilds.magic.client.fx.FxParticles.Sprite.FLAME, 0xC77BFF);
    private static final com.arcaneguilds.magic.client.fx.FxParticles.Style FROST_LICK =
            new com.arcaneguilds.magic.client.fx.FxParticles.Style(SchoolFx.ICE_MAKE, .03, .45, 1, -.002f, .85f, .15f, 6, 11,
                    com.arcaneguilds.magic.client.fx.FxParticles.Sprite.SPARK, 0x7CEBFF);

    /** Sticky purple flame (or cold blue frost for Blue Fire) keeps licking a struck target for 3 s. */
    private static void burn(Vec3 at, boolean frost) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (var e : mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.5))) {
            int i = burnNext;
            burnNext = (burnNext + 1) % BURNS;
            burnEntity[i] = e.getId();
            burnUntil[i] = clock + 60;
            burnFrost[i] = frost;
            burnPaint[i] = MagicFx.arriving;
            return;
        }
    }

    private static void tickBurns() {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (int i = 0; i < BURNS; i++) {
            if (burnUntil[i] <= clock) continue;
            Entity e = mc.level.getEntity(burnEntity[i]);
            if (e == null || !e.isAlive()) {
                burnUntil[i] = -1000;
                continue;
            }
            if ((clock & 1) != 0) continue;
            AABB box = e.getBoundingBox();
            double x = box.minX + Math.random() * box.getXsize(), y = box.minY + Math.random() * box.getYsize(),
                    z = box.minZ + Math.random() * box.getZsize();
            MagicFx.PARTICLES.paint(burnPaint[i]);
            MagicFx.PARTICLES.burst(burnFrost[i] ? FROST_LICK : LICK, 1, x, y, z, 0, 1, 0,
                    distance(new Vec3(x, y, z)), e.getId(), -3, false, false);
            MagicFx.PARTICLES.paint(null);
        }
    }

    /** The Ice-Make wall breaks: shards from across its width, a frost puff and a frost mark below. */
    static void shatter(Vec3 center, Vec3 normal, double radius) {
        var mc = Minecraft.getInstance();
        double g = mc.level == null ? Double.NaN : ground(mc.level, center);
        if (budget().level() != FxBudget.Level.MINIMAL) {
            int each = budget().level() == FxBudget.Level.FULL ? 8 : 4;
            double sx = -normal.z, sz = normal.x, sl = Math.sqrt(sx * sx + sz * sz);
            if (sl < 1e-4) { sx = 1; sz = 0; sl = 1; }
            for (int k = -1; k <= 1; k++) {
                double off = k * radius * .6 / sl;
                DEBRIS.burst(Materials.ICE_GLASS, each, center.x + sx * off, center.y, center.z + sz * off,
                        Double.isNaN(g) ? center.y - 1 : g, .8);
            }
        }
        MagicFx.benchBurst(SchoolFx.ICE_MAKE, 2, 14, center, normal, 0, -4, false);
        decal(com.arcaneguilds.magic.MagicKits.def("arcaneguilds:ice_make_shield"), center, radius, clock);
    }

    /**
     * Evan (Dec 13): a magic wall or shield broken by Crash (or any wall-breaking spell) bursts into glass
     * shards in its own colour along its width, with a ring and a clear-glass spray.
     */
    static void magicShatter(MoveDef m, Vec3 center, Vec3 normal, double radius) {
        SoundStacks.play(SoundStacks.BREAKFREE, center);
        var mc = Minecraft.getInstance();
        double g = mc.level == null ? Double.NaN : ground(mc.level, center);
        double floor = Double.isNaN(g) ? center.y - 1 : g;
        if (budget().level() != FxBudget.Level.MINIMAL) {
            int each = budget().level() == FxBudget.Level.FULL ? 10 : 5;
            double sx = -normal.z, sz = normal.x, sl = Math.sqrt(sx * sx + sz * sz);
            if (sl < 1e-4) { sx = 1; sz = 0; sl = 1; }
            var tinted = LedgerEffects.material(m);
            for (int k = -2; k <= 2; k++) {
                double off = k * Math.max(.5, radius) * .45 / sl;
                for (int h = 0; h < 2; h++) {
                    DEBRIS.burst(h == 0 ? tinted : Materials.ICE_GLASS, each / 2 + 1, center.x + sx * off,
                            center.y + (h - .5) * .8, center.z + sz * off, floor, 1.15);
                }
            }
        }
        ring(m, center, Math.max(1.2, radius + .8), clock);
    }

    /** Trap broken early by jump: ring burst and crystal-wind break sound. */
    static void breakFree(MoveDef m, Vec3 at) {
        SoundStacks.play(SoundStacks.BREAKFREE, at);
        ring(m, at, 1.8, clock);
    }

    /** Small crack feedback on each partial jump press while breaking out of a trap. */
    static void breakFreeCrack(MoveDef m, Vec3 at) {
        SoundStacks.play(SoundStacks.BREAKFREE_CRACK, at);
        if (budget().level() != FxBudget.Level.MINIMAL && FxBudget.detail(distance(at)) > 0) {
            var mc = Minecraft.getInstance();
            double g = mc.level == null ? Double.NaN : ground(mc.level, at);
            DEBRIS.burst(LedgerEffects.material(m), budget().level() == FxBudget.Level.FULL ? 5 : 3,
                    at.x, at.y, at.z, Double.isNaN(g) ? at.y - 1.0 : g, .7);
        }
        MagicFx.benchBurst(MagicFx.school(m), 2, 6, at, new Vec3(0, 1, 0), -1, -1, false);
    }

    /** Faint shimmer emitted when a target enters the 1.5 s post-hold free window (Fair Fights v3). */
    static void holdFreeShimmer(Vec3 at) {
        if (budget().level() == FxBudget.Level.MINIMAL) return;
        int count = budget().level() == FxBudget.Level.FULL ? 6 : 3;
        MagicFx.benchBurst(MagicFx.school("arcaneguilds:white_dragon_slayer"), 2, count, at,
                new Vec3(0, 1, 0), 0xFFF4D0, -1, false);
    }

    /**
     * E3.3: an Edolas arm struck (or swept past) {@code at}: a hit flash on the nearest mob, and for heavy hits a
     * ground ring in the arm's colour and a light shake.
     */
    static void armHit(Vec3 at, SchoolFx status, int rgb, boolean heavy) {
        flash(at, status, clock);
        if (!heavy) return;
        int i = ringNext;
        ringNext = (ringNext + 1) % RINGS;
        double g = Minecraft.getInstance().level == null ? Double.NaN : ground(Minecraft.getInstance().level, at);
        ringX[i] = at.x;
        ringY[i] = Double.isNaN(g) ? at.y - 1 : g + 0.05;
        ringZ[i] = at.z;
        ringR[i] = 2.2;
        ringBorn[i] = clock;
        ringRgb[i] = rgb;
        if (!LedgerEffects.low() && shakeOn) SHAKE.hit(distance(at), clock);
    }

    /** Big celebratory seal flash & ring around a mage advancing to a new guild rank. */
    static void rankRing(Vec3 at, int rgb) {
        SoundStacks.play(SoundStacks.RANK_UP, at);
        int i = ringNext;
        ringNext = (ringNext + 1) % RINGS;
        double g = Minecraft.getInstance().level == null ? Double.NaN : ground(Minecraft.getInstance().level, at);
        ringX[i] = at.x;
        ringY[i] = Double.isNaN(g) ? at.y : g + 0.05;
        ringZ[i] = at.z;
        ringR[i] = 2.8;
        ringBorn[i] = clock;
        ringRgb[i] = rgb;
    }

    /** Soul Extinctor's dome blast where the beam ends, with a ring, a rune mark and a shake. */
    static void dome(MoveDef m, Vec3 at, int aged) {
        int i = domeNext;
        domeNext = (domeNext + 1) % DOMES;
        domeX[i] = at.x;
        domeY[i] = at.y;
        domeZ[i] = at.z;
        domeBorn[i] = clock - aged;
        ring(m, at, 3.2, clock - aged);
        decal(m, at, 1.5, clock - aged);
        if (aged == 0) {
            SoundStacks.play(SoundStacks.HEAVY, at);
            double d = distance(at);
            if (!LedgerEffects.low() && shakeOn) SHAKE.hit(d * .75, clock);
        }
    }

    /** A strike ended on nothing: a dull sound and a small mark if it came down near the ground. */
    static void miss(MoveDef m, Vec3 at) {
        SoundStacks.play(SoundStacks.MISS, at);
        decal(m, at, .35, clock);
    }

    /** A move hit a shield or wall: a two-colour spark burst and a clang. */
    static void clash(MoveDef shield, Vec3 at) {
        SoundStacks.play(SoundStacks.CLASH, at);
        MagicFx.benchBurst(MagicFx.school(shield), 2, 8, at, new Vec3(0, 1, 0), 0, -1, false);
        MagicFx.benchBurst(SchoolFx.LIGHTNING, 2, 6, at, new Vec3(0, 1, 0), 0, -1, false);
    }

    /** Camera offsets in degrees for this frame (yaw, pitch); zero when shake is off. */
    public static void cameraShake(float partial, double[] out) {
        if (!shakeOn || LedgerEffects.low()) {
            out[0] = out[1] = 0;
            return;
        }
        SHAKE.offset(now(partial), out);
    }

    private static final FxPose POSE = new FxPose();
    private static final double[] R = {1, 0, 0}, U = {0, 1, 0}, F = {0, 0, 1};

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        double now = now(partial);
        Level level = mc.level;
        DECALS.emit(camera.x, camera.y, camera.z, now,
                i -> LevelRenderer.getLightColor(level, BlockPos.containing(DECALS.x(i), DECALS.y(i) + .1, DECALS.z(i))),
                canvas.decal());
        DEBRIS.draw(camera.x, camera.y, camera.z, PAUSE.active() ? 0 : partial,
                i -> FxCanvas.magicLight(LevelRenderer.getLightColor(level,
                        BlockPos.containing(DEBRIS.x(i), DEBRIS.y(i), DEBRIS.z(i)))), canvas);
        for (int i = 0; i < RINGS; i++) {
            double age = now - ringBorn[i];
            float a = Impacts.ringAlpha(age);
            if (a <= 0) continue;
            double r = Impacts.ringRadius(age, ringR[i]);
            Impacts.ring(ringX[i] - camera.x, ringY[i] - camera.y, ringZ[i] - camera.z, r, .55, ringRgb[i], a, canvas.glow());
            Impacts.ring(ringX[i] - camera.x, ringY[i] - camera.y, ringZ[i] - camera.z, r * .7, .25, 0xFFFFFF, a * .6f, canvas.glow());
        }
        // Damage-scaled starburst impact flash so hits read crisply across the arena.
        for (int i = 0; i < BURSTS; i++) {
            double age = now - burstBorn[i];
            if (age < 0 || age > 6.5) continue;
            float a = (float) (1 - age / 6.5);
            double bx = burstX[i] - camera.x, by = burstY[i] - camera.y, bz = burstZ[i] - camera.z;
            double sc = burstSize[i] * (.65 + age * .28);
            POSE.origin(bx, by, bz).aim(-bx, -by, -bz).roll(age * .25).scale(sc, sc, .1);
            MeshFx.glow(BURST_STAR, POSE, Materials.argb(.92f * a, 0xFFFFFF), canvas.glow());
            POSE.scale(sc * 1.25, sc * 1.25, .08);
            MeshFx.glow(BURST_STAR, POSE, Materials.argb(.68f * a, burstRgb[i]), canvas.glow());
        }
        for (int i = 0; i < DOMES; i++) {
            double age = now - domeBorn[i];
            if (AdFilm.flashes < 1 || age < 0 || age >= com.arcaneguilds.magic.client.fx.HeroShapes.DOME_TICKS) continue;
            com.arcaneguilds.magic.client.fx.HeroShapes.dome(canvas, domeX[i] - camera.x, domeY[i] - camera.y,
                    domeZ[i] - camera.z, 2.6, age, FxCanvas.magicLight(LevelRenderer.getLightColor(level,
                            BlockPos.containing(domeX[i], domeY[i] + 1, domeZ[i]))));
        }
        var sphere = Primitives.sphere(1, 1);
        for (int i = 0; i < FLASHES; i++) {
            double age = now - flashBorn[i];
            Impacts.Status s = flashStatus[i];
            if (s == null) continue;
            float a = Impacts.flashAlpha(s, AdFilm.flashes < 1 && age > 2 && ((int) age & 1) == 1 ? age - 1 : age) * AdFilm.flashes;    // filmed flashes don't flicker
            if (a <= 0) continue;
            Entity e = level.getEntity(flashEntity[i]);
            if (e == null) continue;
            AABB box = e.getBoundingBox();
            Vec3 c = box.getCenter().add(e.getPosition(partial).subtract(e.position())).subtract(camera);
            POSE.origin(c.x, c.y, c.z).axes(R, U, F).scale(box.getXsize() * .62, box.getYsize() * .56, box.getZsize() * .62);
            MeshFx.glow(sphere, POSE, Materials.argb(a, Impacts.flashRgb(s, age)), canvas.glow());
        }
    }
}
