package com.arcaneguilds.world.edolas.sky;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * E3.5: the Royal transport's flight plan and steering, as pure maths. The ship circles Extalia a few times above
 * its rooftops, then sinks back toward the Royal City below and is gone. While it flies, anyone who reaches it can
 * board; with its crew cleared out, the first player aboard holds the helm.
 */
public final class AirshipRules {
    /** Ticks between flights, and from Extalia being raised to the first one. */
    public static final long INTERVAL = 20L * 60 * 30, FIRST = 20L * 60 * 5;
    /** Cruising speed (blocks a tick): slow enough to catch on a Legion or a Sky Skiff. */
    public static final double CRUISE = 0.3;
    /** How near a waypoint counts as reached (blocks). */
    public static final double ARRIVE = 6;
    public static final int RING_POINTS = 10, LAPS = 3;
    /** How far outside Extalia's edge the ring runs, and how high above its top. */
    public static final int RING_OUT = 34, RING_UP = 24;
    /** Lacrima Shards and Refined Cores in the hold, handed to whoever takes the helm. */
    public static final int CARGO_SHARDS = 12, CARGO_CORES = 2;
    /** Royal Army standing lost for seizing a Royal ship. */
    public static final int HIJACK_REP = -200;

    private AirshipRules() {}

    /** Waypoints around an Extalia of {@code radius} centred (top surface) at {@code centre}; the last is the descent. */
    public static List<Vec3> route(Vec3 centre, int radius) {
        var out = new ArrayList<Vec3>();
        double r = radius + RING_OUT, y = centre.y + RING_UP;
        for (int lap = 0; lap < LAPS; lap++)
            for (int i = 0; i < RING_POINTS; i++) {
                double a = -Math.PI / 2 + i * 2 * Math.PI / RING_POINTS;
                out.add(new Vec3(centre.x + Math.cos(a) * r, y + (i % 2 == 0 ? 0 : 4), centre.z + Math.sin(a) * r));
            }
        // Back toward the start, then down below the island's underside, toward the city.
        out.add(new Vec3(centre.x, y, centre.z - r));
        out.add(new Vec3(centre.x, centre.y - 120, centre.z - r - 40));
        return out;
    }

    /** Where the ship appears: the first waypoint, a little back along the ring. */
    public static Vec3 launch(List<Vec3> route) {
        Vec3 a = route.get(0), b = route.get(1);
        return a.add(a.subtract(b).normalize().scale(20));
    }

    /** One tick's controls: forward (0 or 1), strafe (-1..1, positive turns left), pitch (degrees, negative climbs). */
    public record Controls(float forward, float strafe, float pitch) {}

    /**
     * Steers a ship facing {@code yaw} (degrees, Minecraft style: forward is (-sin, cos)) at {@code pos} with
     * {@code speed} toward {@code target}.
     */
    public static Controls steer(float yaw, double speed, Vec3 pos, Vec3 target) {
        double dx = target.x - pos.x, dz = target.z - pos.z, dy = target.y - pos.y;
        float want = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float diff = wrap(want - yaw);
        // simulate() turns by -strafe * rate, so a positive difference needs a negative strafe.
        float strafe = clamp(-diff / 12f, -1, 1);
        double flat = Math.sqrt(dx * dx + dz * dz);
        // Climb or dive by the slope to the target, steeper when close; hold level when it's level.
        float pitch = clamp((float) -Math.toDegrees(Math.atan2(dy, Math.max(4, flat))) * 2.5f, -45, 45);
        float forward = speed < CRUISE && Math.abs(diff) < 100 ? 1 : 0;
        return new Controls(forward, strafe, pitch);
    }

    public static boolean reached(Vec3 pos, Vec3 target) {
        return pos.distanceToSqr(target) <= ARRIVE * ARRIVE * 2.5;
    }

    static float wrap(float deg) {
        float d = deg % 360f;
        if (d >= 180) d -= 360;
        if (d < -180) d += 360;
        return d;
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
