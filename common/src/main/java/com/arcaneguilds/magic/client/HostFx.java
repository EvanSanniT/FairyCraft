package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.world.spirit.ZodiacHost;
import net.minecraft.world.phys.Vec3;

/**
 * Spirit World hosts (S1.4, S1.5; animal pass): the twelve Keepers of the Zodiac Isles, the Head Gardener and the
 * Banquet Steward. Since the Dec 21 look pass (Brad: "just animals and not so much human like") each host is its
 * sign's creature, drawn in the anime style by {@link SpiritFx#keeper}: the Ram a fluffy lamb, the Bull an auburn
 * bull, the Twins two circling foxes, the Crab a crab, the Lion a maned lion, the Maiden a white doe with a flower
 * crown, the Scales an owl holding a balance, the Scorpion a scorpion, the Archer a saddled horse under a bow of
 * light, the Sea-Goat a goat with a fish tail, the Water-Bearer an otter with an urn, and the Fishes two koi. The
 * Gardener is a hedgehog in a straw hat with a watering can; the Steward a penguin in a tall collar with a tray of
 * goblets. Here we add what marks a keeper: the halo of twelve beads with its own sign's bead lit, and the stars
 * circling at its feet.
 */
final class HostFx {
    private HostFx() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3], D = new double[3];
    private static final FxMesh ORB = Primitives.sphere(1, 1), RING = Primitives.ring(1, .05, 28, 4);
    private static final int GOLD = 0xE6B84E;

    static void draw(FxCanvas c, Vec3 feet, double yawDeg, double age, int role) {
        int col = ZodiacHost.colour(role);
        double top = SpiritFx.keeper(c, feet, yawDeg, age, role, col);  // the animal itself
        frame(feet, yawDeg);

        // ---- halo of twelve beads, and stars at the feet ----
        if (role < 12) {
            double hy = top + .15, r = .45;
            FR.at(0, hy, -.3, A);
            FR.dir(0, 0, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r).roll(age * .01);
            MeshFx.glow(RING, POSE, Materials.argb(.9f, GOLD), c.glow());
            for (int k = 0; k < 12; k++) {
                double a = k * Math.PI / 6 + age * .01;
                glowBall(c, Math.cos(a) * r, hy + Math.sin(a) * r, -.3, k == role ? .075 : .04,
                        k == role ? 1f : .7f, k == role ? col : 0xFFE6B0);
            }
        }
        for (int k = 0; k < 5; k++) {
            double a = age * .03 + k * Math.PI * 2 / 5;
            glowBall(c, Math.cos(a) * .95, .3 + .2 * Math.sin(age * .07 + k), Math.sin(a) * .95, .05, .85f,
                    k % 2 == 0 ? col : 0xFFF2C8);
        }
    }

    private static void glowBall(FxCanvas c, double x, double y, double z, double r, float alpha, int rgb) {
        FR.at(x, y, z, A);
        POSE.origin(A[0], A[1], A[2]).scale(r);
        MeshFx.glow(ORB, POSE, Materials.argb(alpha, rgb), c.glow());
    }

    private static void frame(Vec3 at, double yawDeg) {
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw);
        F[1] = 0;
        F[2] = Math.cos(yaw);
        R[0] = -Math.cos(yaw);
        R[1] = 0;
        R[2] = -Math.sin(yaw);
        FR.set(at.x, at.y, at.z, R, U, F);
    }
}
