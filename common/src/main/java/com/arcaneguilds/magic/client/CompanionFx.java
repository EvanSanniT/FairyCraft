package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.SpiritCompanion;
import com.arcaneguilds.magic.client.fx.CelestialKeyShapes;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.client.fx.Primitives;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 4.8b & Phase 4 Part 2: Celestial companions. Each spirit has its own body (SpiritFx),
 * gate arrival/departure seals, and state overlays (Horologium shelter enclosure, Crux dozing motes,
 * Gemini copied-spell mirror halo).
 */
final class CompanionFx {
    private CompanionFx() {}

    private static final FxPose POSE = new FxPose();
    private static final FxMesh RING = Primitives.ring(1, .06, 28, 4);
    private static final int ARRIVE = 14, LEAVE = 18;

    private record Gate(Vec3 at, String key, boolean arrive, long start) {}
    private static final List<Gate> GATES = new ArrayList<>();

    /** The colour of a spirit: its first key move's tint (Leo gold, Aries pink when they have none). */
    static int colour(String spirit) {
        if (spirit.equals("leo")) return 0xF4B63F;
        if (spirit.equals("aries")) return 0xF8C8DC;
        for (var s : CelestialKeyShapes.SPECS.values()) if (s.spirit().equals(spirit)) return s.defaultTint();
        return 0xF4D03F;
    }

    static void receive(CompoundTag t, long now) {
        GATES.add(new Gate(new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), t.getString("key"),
                ("arrive".equals(t.getString("kind")) || "rise".equals(t.getString("kind"))), now));
        if (GATES.size() > 16) GATES.remove(0);
    }

    static boolean idle() {
        return GATES.isEmpty() && CAMEOS.isEmpty();
    }

    // ---------------------------------------------------------------- the spirit of one spell

    /**
     * Evan (Dec 24): a gate spell brings the real spirit. It steps out of a golden gate beside its mage while the
     * spell winds up, does the deed itself, and is gone again.
     */
    private static final class Cameo {
        final String spirit;
        final int owner;
        final Vec3 from;
        final long start;
        final int windup;
        Vec3 target;
        long strikeAt = -1;

        Cameo(String spirit, int owner, Vec3 from, Vec3 target, long start, int windup) {
            this.spirit = spirit;
            this.owner = owner;
            this.from = from;
            this.target = target;
            this.start = start;
            this.windup = windup;
        }

        /** When it is gone again: a moment after it struck, or after a cast that never came. */
        long end() {
            return strikeAt >= 0 ? strikeAt + STAY : start + windup + 12;
        }
    }

    private static final int STAY = 20, STRIKE = 9;
    private static final List<Cameo> CAMEOS = new ArrayList<>();

    /** The spirit that does this spell ("leo"), or "" when the mage does it. */
    static String spiritOf(MoveDef m) {
        String id = m.id().substring(m.id().indexOf(':') + 1);
        if (id.startsWith("open_gate_")) return id.substring("open_gate_".length());
        switch (id) {
            case "wool_shield": return "aries";
            case "earth_wave": return "taurus";
            case "pool_b_spica_hole": return "virgo";
            case "pool_b_aqua_metria": return "aquarius";
            case "pool_b_lion_maiden": return "leo";
            default:
        }
        // Lucy's own kicks and spells: the mage does these, so no spirit runs along and stands before the foe.
        if (m.behavior().flag("mages_own", false)) return "";
        return m.form() != null && m.form().startsWith("arcaneguilds:key_") ? SpiritCompanion.spirit(m.form()) : "";
    }

    /**
     * Called for every beat of a spell that arrives. Returns where its effect should start: the spirit's own chest
     * when it throws or shoots something from where it stands, else {@code a} unchanged.
     */
    static Vec3 cameo(MoveDef m, String phase, int owner, Vec3 a, Vec3 b, int ticks, long now) {
        boolean tell = phase.equals("tell");
        if (!tell && !phase.equals("strike") && !phase.equals("guard") && !phase.equals("aura")) return a;
        String spirit = spiritOf(m);
        if (spirit.isEmpty() || VoxelModel.get("spirit", spirit) == null) return a;
        var level = net.minecraft.client.Minecraft.getInstance().level;
        var mage = level == null ? null : level.getEntity(owner);
        if (mage == null || StarDressFx.worn(owner).endsWith("_" + spirit)) return a;
        // A spirit that is already out does it with its own body.
        for (var s : level.getEntitiesOfClass(SpiritCompanion.class, mage.getBoundingBox().inflate(24)))
            if (s.ownerEntity() == owner && SpiritCompanion.spirit(s.key()).equals(spirit))
                return tell ? a : s.position().add(0, s.getBbHeight() * .6, 0);
        Cameo c = null;
        for (var old : CAMEOS) if (old.owner == owner && old.spirit.equals(spirit) && old.strikeAt < 0) c = old;
        if (c == null) {
            if (!tell) for (var old : CAMEOS)     // the later hits of one spell belong to the spirit already striking
                if (old.owner == owner && old.spirit.equals(spirit) && now - old.strikeAt < STAY) {
                    old.target = b;
                    return a;
                }
            Vec3 look = mage.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z).lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, mage.getYRot())
                    : new Vec3(look.x, 0, look.z).normalize();
            Vec3 at = mage.position().add(flat.scale(1.7)).add(-flat.z * 1.35, 0, flat.x * 1.35);
            c = new Cameo(spirit, owner, at, at.add(flat.scale(6)), now, tell ? Math.max(1, ticks) : 0);
            if (CAMEOS.size() >= 24) CAMEOS.removeFirst();
            CAMEOS.add(c);
        }
        if (tell) return a;
        c.strikeAt = now;
        boolean aimed = b.subtract(c.from).horizontalDistanceSqr() > 1;
        if (aimed) c.target = b;
        return SpiritFx.leaps(spirit) || !aimed || phase.equals("guard") || phase.equals("aura") ? a
                : c.from.add(0, 1.1, 0);
    }

    /** The spirits of running spells. */
    static void cameos(FxCanvas c, Vec3 camera, long tick, float partial) {
        CAMEOS.removeIf(s -> tick >= s.end() || tick < s.start);
        for (var s : CAMEOS) {
            double now = tick + partial, age = now - s.start, left = s.end() - now;
            Vec3 way = s.target.subtract(s.from), flat = new Vec3(way.x, 0, way.z);
            double far = flat.length();
            flat = far < 1e-3 ? new Vec3(0, 0, 1) : flat.scale(1 / far);
            double yaw = Math.toDegrees(Math.atan2(-flat.x, flat.z));
            Vec3 feet = s.from;
            boolean own = ownEyes(s.owner);
            double attack = 0;
            if (s.strikeAt >= 0) {
                double hit = now - s.strikeAt;
                if (SpiritFx.leaps(s.spirit) && far > 2) {
                    double u = Math.clamp(hit / 4, 0, 1);
                    double drop = Math.clamp(s.target.y - 1 - s.from.y, -4, 4);
                    feet = s.from.add(flat.scale(Math.min(far - 1.3, 18) * u * u * (3 - 2 * u)))
                            // Its own mage in first person sees the foe past it: it strikes from the side.
                            .add(-flat.z * (own ? 1.5 * u : 0), 0, flat.x * (own ? 1.5 * u : 0))
                            .add(0, drop * u + .55 * Math.sin(Math.PI * u), 0);
                }
                attack = hit < 2 ? 0 : Math.clamp((hit - 2) / STRIKE, 0, 1);
                if (attack >= 1) attack = 0;
            }
            float grow = (float) Math.min(Math.clamp(age / Math.clamp(s.windup, 1, 5), 0, 1), Math.clamp(left / 5, 0, 1));
            // The gate it steps out of, and the one that takes it back.
            double open = Math.max(1 - age / 14, 0), close = Math.clamp(1 - Math.abs(left - 4) / 6, 0, 1);
            int rgb = colour(s.spirit);
            if (open > .02) gate(c, s.from.subtract(camera), yaw, age, (float) Math.min(1, open * 1.6), rgb);
            if (close > .02) gate(c, feet.subtract(camera), yaw, age, (float) close, rgb);
            if (own) SpiritFx.veil = veil(feet.subtract(camera));
            SpiritFx.draw(c, s.spirit, feet.subtract(camera), yaw, now, 0, 0, attack, grow, false, c.light(), false);
            SpiritFx.veil = 1;
        }
    }

    private static boolean ownEyes(int owner) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc.player != null && mc.player.getId() == owner && mc.options.getCameraType().isFirstPerson();
    }

    /** How solid the player's own spirit is, feet relative to the camera: see-through when it stands before their eyes. */
    private static float veil(Vec3 feet) {
        var look = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
        double away = Math.sqrt(feet.x * feet.x + feet.z * feet.z);
        return veil(away, away < 1e-3 ? 1 : (feet.x * look.x() + feet.z * look.z()) / away);
    }

    /** @param front 1 = straight ahead, 0 = beside, -1 = behind */
    static float veil(double away, double front) {
        if (away >= 4 || front < .4) return 1;
        return (float) (.15 + .85 * Math.clamp((away - 1.4) / 2.6, 0, 1));
    }

    /** A standing ring of golden light with the spirit's own colour inside, over a seal on the ground. */
    private static void gate(FxCanvas c, Vec3 at, double yawDeg, double age, float strength, int rgb) {
        double yaw = Math.toRadians(yawDeg), fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double size = .55 + .75 * strength;
        POSE.origin(at.x - fx * .3, at.y + 1.05, at.z - fz * .3).aim(fx, 0, fz).roll(age * .12).scale(size);
        MeshFx.glow(RING, POSE, Materials.argb(.9f * strength, 0xF7CE46), c.glow());
        POSE.origin(at.x - fx * .32, at.y + 1.05, at.z - fz * .32).aim(fx, 0, fz).roll(-age * .1).scale(size * .8);
        MeshFx.glow(RING, POSE, Materials.argb(.7f * strength, rgb), c.glow());
        POSE.origin(at.x, at.y + .05, at.z).aim(0, 1, 0).roll(age * .08).scale(size * .9);
        MeshFx.glow(RING, POSE, Materials.argb(.8f * strength, 0xFFE9A0), c.glow());
        POSE.origin(at.x, at.y + .06, at.z).aim(0, 1, 0).roll(-age * .1).scale(size * .62);
        MeshFx.glow(RING, POSE, Materials.argb(.6f * strength, rgb), c.glow());
    }

    /** One companion, feet relative to the camera: its own body (SpiritFx), walking and striking. */
    static void draw(FxCanvas c, SpiritCompanion s, Vec3 feet, double yaw, double now) {
        String spirit = SpiritCompanion.spirit(s.key());
        float partial = (float) (now - Math.floor(now));
        float fade = (float) Math.clamp((s.tickCount + partial) / (double) ARRIVE, 0, 1);
        if (s.isDeadOrDying()) fade *= (float) Math.clamp(1 - s.deathTime / 20.0, 0, 1);
        if (ownEyes(s.ownerEntity())) SpiritFx.veil = veil(feet);
        SpiritFx.draw(c, spirit, feet, yaw, now + s.getId() * 7, s.walkAnimation.position(partial),
                s.walkAnimation.speed(partial), s.getAttackAnim(partial), fade, s.hurtTime > 0, c.light(),
                s.aiState() == SpiritCompanion.STATE_SHELTER);
        SpiritFx.veil = 1;
        drawStateOverlay(c, feet, spirit, s.aiState(), s.copiedTint(), now, fade);
    }

    /** Bench: a companion with no entity behind it (fully faded in); every other beat it strikes. */
    static void benchDraw(FxCanvas c, String key, Vec3 feet, double yaw, double now) {
        benchDraw(c, key, feet, yaw, now, SpiritCompanion.STATE_NORMAL, -1);
    }

    static void benchDraw(FxCanvas c, String key, Vec3 feet, double yaw, double now, byte state, int tint) {
        String spirit = SpiritCompanion.spirit(key);
        double beat = now % 40;
        double attack = beat < 10 ? beat / 10 : 0;
        SpiritFx.draw(c, spirit, feet, yaw, now, 0, 0, attack, 1f, false, c.light(),
                state == SpiritCompanion.STATE_SHELTER);
        drawStateOverlay(c, feet, spirit, state, tint, now, 1f);
    }

    private static void drawStateOverlay(FxCanvas c, Vec3 feet, String spirit, byte state, int tint, double now, float fade) {
        if (state == SpiritCompanion.STATE_DOZING) {
            double bob = Math.sin(now * .12) * .12;
            POSE.origin(feet.x, feet.y + 2.0 + bob, feet.z).aim(0, 1, 0).scale(.45);
            MeshFx.glow(RING, POSE, Materials.argb(.7f * fade, 0xB8C8FF), c.glow());
        } else if (state == SpiritCompanion.STATE_COPIED) {
            int rgb = tint >= 0 ? tint : 0xFFE47A;
            POSE.origin(feet.x, feet.y + .95, feet.z).aim(Math.sin(now * .08), .3, Math.cos(now * .08)).scale(.92);
            MeshFx.glow(RING, POSE, Materials.argb(.85f * fade, rgb), c.glow());
        }
    }

    /** The gates that open and close as spirits come and go (a seal swelling, then shrinking away). */
    static void gates(FxCanvas c, Vec3 camera, long tick, float partial) {
        GATES.removeIf(g -> tick - g.start > (g.arrive ? ARRIVE : LEAVE));
        for (var g : GATES) {
            double age = tick - g.start + partial;
            double u = Math.clamp(age / (g.arrive ? ARRIVE : LEAVE), 0, 1);
            String spirit = SpiritCompanion.spirit(g.key);
            gate(c, g.at.subtract(camera), 0, age, (float) (1 - u), colour(spirit));
        }
    }
}
