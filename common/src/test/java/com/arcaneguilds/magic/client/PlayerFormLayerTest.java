package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerFormLayerTest {
    @Test
    void transformedKnucklesMatchTheVanillaArmMatrixOnEitherHand() {
        var player = new PoseStack();
        player.translate(3, -1, 7);
        player.mulPose(new Quaternionf().rotateXYZ(.7f, .2f, -.1f));
        player.scale(-.9375f, -.9375f, .9375f);
        player.translate(0, -1.501, 0);
        var captured = new PoseStack().last();
        PlayerFormLayer.copyFrame(player, captured);

        for (boolean left : new boolean[]{false, true}) {
            int part = left ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM;
            int side = left ? 1 : -1;
            float[] limbs = new float[MoveShapes.LIMB_FLOATS];
            limbs[part] = side * 5;
            limbs[part + 1] = 3;
            limbs[part + 2] = -1;
            limbs[part + 3] = -.8f;
            limbs[part + 4] = .3f;
            limbs[part + 5] = .2f;
            var local = MoveShapes.limbPoint(limbs, part, side, 9.5, 0, new double[3]);
            var actual = captured.pose().transformPosition((float) -local[0], (float) local[1],
                    (float) local[2], new Vector3f());

            player.pushPose();
            player.translate(side * 5 / 16f, 3 / 16f, -1 / 16f);
            player.mulPose(new Quaternionf().rotationZYX(.2f, .3f, -.8f));
            var expected = player.last().pose().transformPosition(side / 16f, 9.5f / 16f, 0, new Vector3f());
            player.popPose();
            assertEquals(0, expected.distance(actual), 1e-5);
        }
    }
}
