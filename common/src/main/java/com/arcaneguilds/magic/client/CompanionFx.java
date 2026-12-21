package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.SpiritCompanion;
import com.arcaneguilds.magic.client.fx.CelestialKeyShapes;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 4.8b: Celestial companions. Each spirit has its own body (SpiritFx, Evan Dec 20); it fades in through a gate
 * seal when its key is drawn and out again when it goes home or is knocked out.
 */
final class CompanionFx {
    private CompanionFx() {}

    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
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
                s.walkAnimation.speed(partial), s.getAttackAnim(partial), fade, s.hurtTime > 0, colour(spirit));
    }

    /** Bench: a companion with no entity behind it (fully faded in); every other beat it strikes. */
    static void benchDraw(FxCanvas c, String key, Vec3 feet, double yaw, double now) {
        String spirit = SpiritCompanion.spirit(key);
        double beat = now % 40;
        double attack = beat < 10 ? beat / 10 : 0;
        SpiritFx.draw(c, spirit, feet, yaw, now, 0, 0, attack, 1f, false, colour(spirit));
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
