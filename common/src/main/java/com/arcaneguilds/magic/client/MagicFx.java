package com.arcaneguilds.magic.client;

import static dev.architectury.event.events.client.ClientCommandRegistrationEvent.literal;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.kit.MoveDef;

import dev.architectury.event.events.client.ClientCommandRegistrationEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Game side of the L3 toolkit: one particle pool and budget for this client, the "Magic effects"
 * setting, and bursts a move plays on release, in flight, on impact, and on trap break-free.
 */
public final class MagicFx {
    private MagicFx() {}

    static final FxParticles PARTICLES = new FxParticles(new FxBudget());
    private static final Map<SchoolFx, FxParticles.Style[]> STYLES = new EnumMap<>(SchoolFx.class);
    private static final double[] RIGHT = new double[3], UP = new double[3];

    static {
        for (SchoolFx s : SchoolFx.values())
            STYLES.put(s, new FxParticles.Style[] {
                new FxParticles.Style(s, .16, .55, .1, .004f, .86f, .16f, 8, 14),
                new FxParticles.Style(s, .03, 1, .2, .001f, .9f, .12f, 6, 10),
                new FxParticles.Style(s, .22, 1, .35, .012f, .84f, .2f, 10, 18)
            });
    }

    static SchoolFx school(MoveDef m) {
        if (m != null) {
            SchoolFx fx = SchoolFx.of(m.sealKey());
            if (fx != null) return fx;
            if (m.school() != null) {
                fx = SchoolFx.of(m.school());
                if (fx != null) return fx;
            }
        }
        return SchoolFx.ICE_MAKE;
    }

    /** The magic circle this spell is cast from, as a row of the seal sheet. */
    static int seal(MoveDef m) {
        SchoolFx look = school(m);
        return m == null ? look.ordinal() : SchoolFx.seal(m.school(), m.fx().resolvedTint(0, look.primary), look);
    }

    /** The circle of a whole school. */
    static int sealOf(String schoolId, SchoolFx look) {
        return SchoolFx.seal(schoolId, look.primary, look);
    }

    static SchoolFx school(String schoolId) {
        SchoolFx fx = schoolId == null ? null : SchoolFx.of(schoolId);
        return fx == null ? SchoolFx.ICE_MAKE : fx;
    }

    /** Per-move primary tint when overridden in move JSON ({@code fx.tint} / rainbow), else the school colour. */
    static int tint(MoveDef m, long tick) {
        int fallback = school(m).primary;
        if (m == null) return fallback;
        var fx = m.fx();
        return painted(fx.hasTint() ? fx.resolvedTint(tick, fallback) : fallback);
    }

    /** The spell style of whoever's effect just arrived, so rings, marks and shards that outlast it keep its colours. */
    static com.arcaneguilds.magic.client.fx.SpellPaint arriving;

    static int painted(int rgb) {
        return arriving == null ? rgb : arriving.apply(rgb) & 0xFFFFFF;
    }

    /** Applies the caster's optional Wardrobe gentle spell trail tint shift on top of {@link #tint(MoveDef, long)}. */
    static int tint(MoveDef m, long tick, int owner) {
        return WardrobeClient.spellTint(owner, tint(m, tick));
    }

    private static int particleOverride(MoveDef m, long tick, int owner) {
        int base = tint(m, tick);
        int shifted = WardrobeClient.spellTint(owner, base);
        if (shifted != base) return shifted;
        if (m == null) return -1;
        var fx = m.fx();
        int schoolPrimary = school(m).primary;
        if (!fx.hasTint()) return -1;
        int resolved = fx.resolvedTint(tick, schoolPrimary);
        return resolved == schoolPrimary && !fx.rainbow() ? -1 : resolved;
    }

    private static Path settings() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-magic-effects");
    }

    static void init() {
        ImpactFx.init();
        CastFx.init();
        try {
            var p = settings();
            if (Files.isRegularFile(p))
                PARTICLES.budget().level(FxBudget.Level.valueOf(Files.readString(p).trim().toUpperCase(Locale.ROOT)));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Ignoring FairyCraft magic effects setting", e);
        }
        ClientCommandRegistrationEvent.EVENT.register((dispatcher, ctx) -> {
            var effects = literal("effects");
            for (FxBudget.Level level : FxBudget.Level.values())
                effects.then(literal(level.name().toLowerCase(Locale.ROOT)).executes(c -> {
                    set(level);
                    return 1;
                }));
            dispatcher.register(literal("fc").then(effects));
            dispatcher.register(literal("fc").then(literal("shake")
                    .then(literal("on").executes(c -> { ImpactFx.shake(true); return 1; }))
                    .then(literal("off").executes(c -> { ImpactFx.shake(false); return 1; }))));
            dispatcher.register(literal("fc").then(literal("callouts")
                    .then(literal("on").executes(c -> { CastFx.callouts(true); return 1; }))
                    .then(literal("off").executes(c -> { CastFx.callouts(false); return 1; }))));
            dispatcher.register(literal("fc").then(literal("damagenumbers")
                    .then(literal("on").executes(c -> { CastFx.damageNumbers(true); return 1; }))
                    .then(literal("off").executes(c -> { CastFx.damageNumbers(false); return 1; }))));
        });
    }

    /** Whether a setting was ever saved, by the player or by {@link LightEffects}. */
    static boolean chosen() {
        return Files.isRegularFile(settings());
    }

    public static FxBudget.Level level() {
        return PARTICLES.budget().level();
    }

    static void set(FxBudget.Level level) {
        PARTICLES.budget().level(level);
        try {
            Files.createDirectories(settings().getParent());
            Files.writeString(settings(), level.name().toLowerCase(Locale.ROOT));
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to save FairyCraft magic effects setting", e);
        }
        var player = Minecraft.getInstance().player;
        if (player != null)
            player.displayClientMessage(Component.translatable("arcaneguilds.effects.set",
                    Component.translatable("arcaneguilds.effects." + level.name().toLowerCase(Locale.ROOT))), true);
    }

    static void clear() {
        PARTICLES.clear();
        ImpactFx.clear();
    }

    static void tick(Minecraft mc) {
        var budget = PARTICLES.budget();
        budget.reducedMotion(LedgerEffects.low());
        budget.vanilla(switch (mc.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> .5;
            case MINIMAL -> .25;
        });
        var cam = mc.gameRenderer.getMainCamera().getPosition();
        PARTICLES.camera(cam.x, cam.y, cam.z);
        if (ImpactFx.tick()) PARTICLES.tick();
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (PARTICLES.live() == 0) return;
        var c = Minecraft.getInstance().gameRenderer.getMainCamera();
        var left = c.getLeftVector();
        var up = c.getUpVector();
        RIGHT[0] = -left.x();
        RIGHT[1] = -left.y();
        RIGHT[2] = -left.z();
        UP[0] = up.x();
        UP[1] = up.y();
        UP[2] = up.z();
        PARTICLES.emit(camera.x, camera.y, camera.z, RIGHT, UP, partial, canvas.particle(), canvas.particleGlow());
    }

    private static boolean mine(int owner) {
        var p = Minecraft.getInstance().player;
        return p != null && p.getId() == owner;
    }

    private static double distance(Vec3 at) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(at);
    }

    private static int burst(MoveDef m, int style, int count, Vec3 at, Vec3 dir, int owner, long cast, boolean heavy) {
        var s = STYLES.get(school(m))[style];
        // Evan (Dec 13): spells look bigger the higher the caster's prestige: +12% particles a prestige.
        var rank = ClientPayloads.ranks().get(owner);
        if (rank != null && rank.prestige() > 0) count = Math.round(count * (1 + .12f * Math.min(5, rank.prestige())));
        var mc = Minecraft.getInstance();
        long tick = mc.level == null ? cast : mc.level.getGameTime();
        // the burst's own colours first, then the style once over all of them
        var arrived = arriving;
        arriving = null;
        int override = particleOverride(m, tick, owner);
        arriving = arrived;
        PARTICLES.paint(StyleFx.paint(owner));
        int added = PARTICLES.burst(s, count, at.x, at.y, at.z, dir.x, dir.y, dir.z, distance(at), owner, cast,
                mine(owner), heavy, override);
        PARTICLES.paint(null);
        return added;
    }

    /** Evan (Dec 13): one of a prestiged mage's element motes, drifting along {@code dir}. */
    static void prestigeMote(String schoolId, int owner, long stamp, Vec3 at, Vec3 dir) {
        var sch = school(schoolId);
        var s = STYLES.get(sch)[1];
        PARTICLES.burst(s, 1, at.x, at.y, at.z, dir.x, dir.y, dir.z, distance(at), owner, stamp, mine(owner), false,
                WardrobeClient.auraOverride(owner, sch.primary));
    }

    static void release(MoveDef m, int owner, long cast, Vec3 at, Vec3 dir) {
        burst(m, 0, 10, at, dir, owner, cast, false);
    }

    static void travel(MoveDef m, int owner, long cast, Vec3 at, Vec3 dir) {
        burst(m, 1, 2, at, dir.scale(-1), owner, cast, false);
    }

    static void impact(MoveDef m, int owner, long cast, Vec3 at, boolean heavy, boolean miss) {
        burst(m, 2, miss ? 5 : heavy ? 18 : 12, at, new Vec3(0, 1, 0), owner, cast, heavy);
    }

    static void breakFree(MoveDef m, int owner, long cast, Vec3 at) {
        burst(m, 2, 16, at, new Vec3(0, 1, 0), owner, cast, false);
    }

    private static final FxParticles.Style INWARD = new FxParticles.Style(SchoolFx.DEMON, .11, .06, 0, 0, 1f, .13f,
            9, 10, FxParticles.Sprite.WISP, 0x3E1158);
    private static final java.util.Random RANDOM = new java.util.Random();

    static void inward(Vec3 center, int owner, long cast) {
        for (int k = 0; k < 2; k++) {
            Vec3 off = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian()).normalize().scale(1.05);
            Vec3 at = center.add(off);
            PARTICLES.burst(INWARD, 1, at.x, at.y, at.z, -off.x, -off.y, -off.z, distance(at), owner, cast, mine(owner), false);
        }
    }

    static int benchBurst(SchoolFx school, int style, int count, Vec3 at, Vec3 dir, int owner, long cast, boolean mine) {
        return PARTICLES.burst(STYLES.get(school)[style], count, at.x, at.y, at.z, dir.x, dir.y, dir.z, distance(at),
                owner, cast, mine, false);
    }
}
