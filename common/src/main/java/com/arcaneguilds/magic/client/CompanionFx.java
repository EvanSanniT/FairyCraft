package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.SpiritCompanion;
import com.arcaneguilds.magic.client.fx.CelestialKeyShapes;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.StarlightFx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 4.8b & Phase 4 Part 2: Celestial companions. Each spirit has its own body (SpiritFx; sixteen
 * of them are the Starlight bodies the Spirit World's Keepers wear),
 * gate arrival/departure seals, and state overlays (Horologium shelter enclosure, Crux dozing motes,
 * Gemini copied-spell mirror halo).
 */
final class CompanionFx {
    private CompanionFx() {}

    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final FxPose POSE = new FxPose();
    private static final FxMesh RING = Primitives.ring(1, .06, 28, 4);
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3];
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
        return GATES.isEmpty();
    }

    private static void frame(Vec3 at, double yawDeg) {
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw);
        F[2] = Math.cos(yaw);
        R[0] = -Math.cos(yaw);
        R[2] = -Math.sin(yaw);
        FR.set(at.x, at.y, at.z, R, U, F);
    }

    /** One companion, feet relative to the camera: its own body (SpiritFx), walking and striking. */
    static void draw(FxCanvas c, SpiritCompanion s, Vec3 feet, double yaw, double now) {
        String spirit = SpiritCompanion.spirit(s.key());
        float partial = (float) (now - Math.floor(now));
        float fade = (float) Math.clamp((s.tickCount + partial) / (double) ARRIVE, 0, 1);
        if (s.isDeadOrDying()) fade *= (float) Math.clamp(1 - s.deathTime / 20.0, 0, 1);
        SpiritFx.draw(c, spirit, feet, yaw, now + s.getId() * 7, s.walkAnimation.position(partial),
                s.walkAnimation.speed(partial), s.getAttackAnim(partial), fade, s.hurtTime > 0, colour(spirit),
                s.aiState() == SpiritCompanion.STATE_SHELTER);
        aura(spirit, feet, now, s.getId(), fade, s.aiState());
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
        SpiritFx.draw(c, spirit, feet, yaw, now, 0, 0, attack, 1f, false, colour(spirit),
                state == SpiritCompanion.STATE_SHELTER);
        aura(spirit, feet, now, key.hashCode(), 1f, state);
        drawStateOverlay(c, feet, spirit, state, tint, now, 1f);
    }

    /** The sixteen Starlight spirits wear the Keepers' aura; a sheltering Horologium is a clock case, so it has none. */
    private static void aura(String spirit, Vec3 feet, double now, int seed, float fade, byte state) {
        int star = StarlightFx.id(spirit);
        if (star >= 0 && state != SpiritCompanion.STATE_SHELTER) StarlightAura.queue(feet, star, now, seed, fade);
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
            frame(g.at.subtract(camera), 0);
            String spirit = SpiritCompanion.spirit(g.key);
            float fade = (float) (g.arrive ? 1 - u : 1 - u) * .9f;
            CelestialKeyShapes.companion(c, FR, spirit, colour(spirit), age * 3, g.arrive ? fade * .5f : fade, false);
        }
    }
}
