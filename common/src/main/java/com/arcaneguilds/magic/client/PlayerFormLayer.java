package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.Move;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;

/** Captures the final player pose. The world pass still owns distance, shape budget and batching. */
public final class PlayerFormLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static long frame;
    private static boolean inWorld;
    private static final MoveShapes.Frame LOCAL = new MoveShapes.Frame().set(0, 0, 0,
            new double[]{-1, 0, 0}, new double[]{0, 1, 0}, new double[]{0, 0, 1});
    private static final double[] ELBOW = new double[3], FIST = new double[3], FRONT = new double[3];

    public PlayerFormLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    public static void beginWorld() {
        frame++;
        inWorld = true;
    }

    public static void endWorld() {
        inWorld = false;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float stride, float speed, float partial, float age, float yaw, float pitch) {
        if (!inWorld || player.isInvisible() || player.isSpectator()) return;
        Attachment attachment = LedgerEffects.attachment(player.getId());
        if (attachment == null) return;
        long t0 = System.nanoTime();
        var model = getParentModel();
        attachment.left = player.getMainArm() == HumanoidArm.LEFT;
        attachment.flying = WingsClient.flying(player);
        attachment.captureArm(model);
        capturePart(attachment.limbs, MoveShapes.HEAD, model.head);
        copyFrame(stack, attachment.root);
        if (attachment.move == Move.SATAN_SOUL || attachment.move == Move.BEAST_SOUL_LIZARDMAN
                || attachment.move == Move.ANIMAL_SOUL_CAT || attachment.move == Move.ANIMAL_SOUL_PENGUIN) {
            stack.pushPose();
            model.body.translateAndRotate(stack);
            copyFrame(stack, attachment.torso);
            stack.popPose();
        }
        attachment.frameSeen = frame;
        LedgerEffects.layerNanos += System.nanoTime() - t0;
    }

    // MoveShapes uses blocks from the feet, while the player model uses blocks down from the neck.
    // The entity matrix already includes player scale, crouch, swim, mounting and elytra rotations.
    static void copyFrame(PoseStack source, PoseStack.Pose dest) {
        float scale = (float) (1 / MoveShapes.PLAYER_SCALE);
        dest.pose().set(source.last().pose()).translate(0, (float) MoveShapes.MODEL_Y, 0)
                .scale(scale, -scale, -scale);
    }

    private static void capturePart(float[] dest, int at, ModelPart part) {
        dest[at] = part.x;
        dest[at + 1] = part.y;
        dest[at + 2] = part.z;
        dest[at + 3] = part.xRot;
        dest[at + 4] = part.yRot;
        dest[at + 5] = part.zRot;
    }

    static final class Attachment {
        final Move move;
        final PoseStack.Pose root = new PoseStack().last(), torso = new PoseStack().last();
        final float[] limbs = new float[MoveShapes.LIMB_FLOATS];
        long frameSeen = -1;
        boolean left, flying;

        Attachment(Move move) {
            this.move = move;
        }

        boolean visibleThisFrame() {
            return frameSeen == frame;
        }

        void captureArm(PlayerModel<?> model) {
            capturePart(limbs, left ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM, left ? model.leftArm : model.rightArm);
        }

        void draw(FxCanvas canvas, double age) {
            canvas.pose(root);
            if (move == Move.BEAST_ARM_IRON_BULL) {
                drawArm(canvas, age);
            } else if (move == Move.BEAST_SOUL_LIZARDMAN) {
                drawArm(canvas, age);
                com.arcaneguilds.magic.client.fx.KitShapes.lizardBody(canvas.pose(torso), LOCAL, age, canvas.light());
            } else if (move == Move.ANIMAL_SOUL_CAT) {
                drawArm(canvas, age);
                com.arcaneguilds.magic.client.fx.Step14Shapes.catBody(canvas.pose(torso), LOCAL, age, canvas.light());
            } else if (move == Move.ANIMAL_SOUL_PENGUIN) {
                com.arcaneguilds.magic.client.fx.Step14Shapes.penguinBody(canvas.pose(torso), LOCAL, age, canvas.light());
            } else {
                MoveShapes.demonHorns(canvas, LOCAL, limbs, canvas.light());
                MoveShapes.demonBody(canvas.pose(torso), LOCAL, age, flying, canvas.light());
            }
        }

        void drawArm(FxCanvas canvas, double age) {
            MoveShapes.armPoints(LOCAL, limbs, left, ELBOW, FIST, FRONT);
            for (int axis = 0; axis < 3; axis++) FRONT[axis] -= ELBOW[axis];
            if (move == Move.BEAST_ARM_IRON_BULL) {
                MoveShapes.ironGauntlet(canvas, ELBOW, FIST, FRONT, age, canvas.light());
            } else if (move == Move.BEAST_SOUL_LIZARDMAN) {
                com.arcaneguilds.magic.client.fx.KitShapes.lizardArm(canvas, ELBOW, FIST, FRONT, age, canvas.light());
            } else if (move == Move.ANIMAL_SOUL_CAT) {
                com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(canvas, ELBOW, FIST, FRONT, age, canvas.light());
            } else if (move != Move.ANIMAL_SOUL_PENGUIN) {
                // In first person the claws grow from the knuckles along the forearm.
                MoveShapes.demonHand(canvas, ELBOW, FIST, FRONT, age, canvas.light());
            }
        }
    }

    // Vanilla hides the skin arm for most held items. Their grip matrix still carries the swing,
    // equip and use animations. Maps use the normal visible-arm hook instead.
    private static final double[] GRIP_ELBOW = {0, -.24, .30}, GRIP_FIST = {0, -.10, .04}, GRIP_UP = {0, 1, 0};

    public static void heldItem(net.minecraft.world.entity.LivingEntity entity,
                                net.minecraft.world.item.ItemDisplayContext context, PoseStack stack, int light) {
        if (!(entity instanceof AbstractClientPlayer player) || player.isInvisible()) return;
        var handContext = player.getMainArm() == HumanoidArm.LEFT
                ? net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                : net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        if (context != handContext) return;
        Attachment attachment = LedgerEffects.attachment(player.getId());
        if (attachment == null) return;
        FxCanvas canvas = FxCanvas.begin(stack.last()).light(FxCanvas.magicLight(light));
        if (attachment.move == Move.BEAST_ARM_IRON_BULL)
            MoveShapes.ironGauntlet(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP, player.tickCount, canvas.light());
        else if (attachment.move == Move.BEAST_SOUL_LIZARDMAN)
            com.arcaneguilds.magic.client.fx.KitShapes.lizardArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                    player.tickCount, canvas.light());
        else if (attachment.move == Move.ANIMAL_SOUL_CAT)
            com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                    player.tickCount, canvas.light());
        else if (attachment.move != Move.ANIMAL_SOUL_PENGUIN)
            MoveShapes.demonHand(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP, player.tickCount, canvas.light());
        canvas.end();
    }

    public static void firstPerson(PlayerRenderer renderer, PoseStack stack, AbstractClientPlayer player,
                                   ModelPart drawnArm, int light) {
        var model = renderer.getModel();
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        if (drawnArm != (left ? model.leftArm : model.rightArm) || player.isInvisible()) return;
        Attachment attachment = LedgerEffects.attachment(player.getId());
        if (attachment == null) return;
        attachment.left = left;
        attachment.captureArm(model);
        copyFrame(stack, attachment.root);
        FxCanvas canvas = FxCanvas.begin(attachment.root).light(FxCanvas.magicLight(light));
        attachment.drawArm(canvas, player.tickCount);
        canvas.end();
    }
}
