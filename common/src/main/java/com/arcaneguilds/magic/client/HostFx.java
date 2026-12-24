package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.StarlightFx;
import com.arcaneguilds.world.spirit.ZodiacHost;
import com.arcaneguilds.world.spirit.ZodiacRules;
import net.minecraft.world.phys.Vec3;

/**
 * Spirit World hosts (S1.4, S1.5): the twelve Keepers of the Zodiac Isles, the Head Gardener and the Banquet Steward.
 * Since Dec 21 (Brad: "we are going to use these character models") the twelve Keepers are the Starlight Lineup 1
 * bodies from PR 185 (tools/art/starlight), drawn box by box by {@link StarlightFx}, with that kit's aura round them:
 * the turning seal at the feet, the constellation halo behind the shoulders and the rising sparkles
 * ({@link StarlightAura}). The kit has no Gardener or Steward, so those two stay the animals of the earlier pass
 * ({@link HostAnimals#keeper}: a hedgehog in a straw hat, a penguin with a tray), with the stars circling at their feet.
 */
final class HostFx {
    private HostFx() {}

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3];
    private static final FxMesh ORB = Primitives.sphere(1, 1);

    /** Each Keeper's Lineup 1 body, in ZodiacRules sign order (Aries first). */
    private static final int[] BODY = new int[12];

    static {
        for (int role = 0; role < 12; role++) BODY[role] = StarlightFx.id(ZodiacRules.IDS.get(role));
    }

    static void draw(FxCanvas c, Vec3 feet, double yawDeg, double age, int role, int seed) {
        if (role < 12 && BODY[role] >= 0) {
            double far = feet.length();
            StarlightFx.draw(c, feet.x, feet.y, feet.z, yawDeg, age, BODY[role], 0, far < FxBudget.FULL_DETAIL);
            StarlightAura.queue(feet, BODY[role], age, seed);
            return;
        }
        int col = ZodiacHost.colour(role);
        HostAnimals.keeper(c, feet, yawDeg, age, role, col);  // the Gardener's hedgehog, the Steward's penguin
        frame(feet, yawDeg);

        // ---- stars at the feet ----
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
