package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;

/** Captures the final player pose for active form attachments using FX preset IDs. */
public final class PlayerFormLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static long frame;
    private static boolean inWorld;
    private static final MoveShapes.Frame LOCAL = new MoveShapes.Frame().set(0, 0, 0,
            new double[]{-1, 0, 0}, new double[]{0, 1, 0}, new double[]{0, 0, 1});
    private static final double[] ELBOW = new double[3], FIST = new double[3], FRONT = new double[3];

    /** Set while a menu draws the player: the look to show. */
    private static com.arcaneguilds.magic.cosmetic.Wardrobe.Look preview;

    /** Draws the player into a menu wearing {@code look}. */
    static void preview(com.arcaneguilds.magic.cosmetic.Wardrobe.Look look, Runnable draw) {
        preview = look;
        try {
            draw.run();
        } finally {
            preview = null;
        }
    }

    static final class ExceedPose {
        final PoseStack.Pose root = new PoseStack().last(), torso = new PoseStack().last();
        String slug = "";
        com.arcaneguilds.magic.cosmetic.ExceedLook look = com.arcaneguilds.magic.cosmetic.ExceedLook.DEFAULT;
        final com.arcaneguilds.magic.client.fx.ExceedMotion motion;
        final com.arcaneguilds.magic.client.fx.ExceedMotion.Input in = new com.arcaneguilds.magic.client.fx.ExceedMotion.Input();
        private int hurtWas;
        long frameSeen = -1;

        ExceedPose(long seed) {
            motion = new com.arcaneguilds.magic.client.fx.ExceedMotion(seed);
        }

        /** What its Slayer is doing this tick. */
        void watch(AbstractClientPlayer player, boolean carry, double now) {
            in.carry = carry;
            in.flying = WingsClient.flying(player);
            in.ground = player.onGround();
            in.asleep = player.isSleeping();
            in.calm = LedgerEffects.low();
            // Position change, not delta movement: other players' velocity isn't synced to this client.
            in.speed = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
            in.rise = player.getY() - player.yo;
            in.turn = net.minecraft.util.Mth.wrapDegrees(player.getYRot() - player.yRotO);
            if (player.hurtTime > hurtWas) motion.flinch(now);
            hurtWas = player.hurtTime;
        }

        void draw(FxCanvas canvas, double age, int light) {
            if (LookBench.active() && !LookScenes.exceedShow.isEmpty()) motion.show(slug, LookScenes.exceedShow, LookScenes.exceedAge());
            else motion.step(slug, in, age);
            canvas.pose(in.carry ? torso : root);
            com.arcaneguilds.magic.client.fx.ExceedShapes.draw(canvas, LOCAL, slug, look, motion, age, light);
        }
    }

    private static final java.util.Map<Integer, ExceedPose> EXCEED_POSES = new java.util.HashMap<>();

    static void clearExceedPoses() { EXCEED_POSES.clear(); }

    /** The moves of the Exceed with this player, or null while none is shown. */
    static com.arcaneguilds.magic.client.fx.ExceedMotion exceedMotion(int owner) {
        ExceedPose pose = EXCEED_POSES.get(owner);
        return pose == null || frame - pose.frameSeen > 2 ? null : pose.motion;
    }

    static java.util.Collection<java.util.Map.Entry<Integer, ExceedPose>> visibleExceedPoses() {
        var out = new java.util.ArrayList<java.util.Map.Entry<Integer, ExceedPose>>();
        for (var e : EXCEED_POSES.entrySet()) {
            if (e.getValue().frameSeen == frame) out.add(e);
        }
        return out;
    }

    public PlayerFormLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    public static void beginWorld() {
        frame++;
        inWorld = true;
    }

    static boolean inWorld() { return inWorld; }

    /** The My Look page is drawing its picture of the mage. */
    static boolean previewing() { return preview != null; }

    public static void endWorld() {
        inWorld = false;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float stride, float speed, float partial, float age, float yaw, float pitch) {
        if (preview != null) {
            // The My Look page: the player as others see them, without the magic around them.
            WardrobeClient.previewing(player.getId(), preview, () -> {
                if (RequipWorn.render(stack, buffers, light, player, getParentModel())) return;
                ArmourWorn.render(stack, buffers, light, player, getParentModel());
                WardrobeWorn.render(stack, buffers, light, player, getParentModel());
            });
            return;
        }
        if (player.isInvisible() || player.isSpectator()) return;
        var model = getParentModel();
        // The creature's body shows in the inventory too: the mage's own is hidden there as well.
        boolean creature = TakeOverWorn.render(stack, buffers, light, player, model, player.getSkin().texture(), partial);
        if (!creature) creature = CastWorn.render(stack, buffers, light, player, model, partial);
        if (!creature) HeldItems.render(stack, buffers, light, player, model, partial);
        if (!inWorld) return;
        if (!creature && !RequipWorn.render(stack, buffers, light, player, model)) {
            ArmourWorn.render(stack, buffers, light, player, model);  // Evan (Dec 20): FairyCraft armour looks
            WardrobeWorn.render(stack, buffers, light, player, model);  // Step 4.13: Wardrobe outfits, capes & marks
        }
        captureExceed(stack, model, player);
        Attachment attachment = LedgerEffects.attachment(player.getId());
        Attachment power = LedgerEffects.powerUpAttachment(player.getId());
        seals(stack, buffers, player, model, power != null && !com.arcaneguilds.magic.StarDress.is(power.move.id()), partial);
        if (attachment == null && power == null) return;
        long t0 = System.nanoTime();
        if (attachment != null) capture(stack, model, player, attachment);
        if (power != null) {
            capture(stack, model, player, power);
            // Round 3 (Evan, Dec 13): the body itself changes: skin marks and an aura flowing over the model.
            var level = net.minecraft.client.Minecraft.getInstance().level;
            double erupt = level == null ? 1e9 : level.getGameTime() + partial - power.eruptAt;
            if (!com.arcaneguilds.magic.StarDress.is(power.move.id()))    // a Star Dress shows its outfit instead
                PowerUpSkin.render(stack, buffers, light, player, model, power.preset, power.move.school(),
                    WardrobeClient.auraTint(player.getId(), power.move.fx().resolvedTint((long) (player.tickCount + partial), MagicFx.school(power.move).primary)),
                    player.tickCount + partial, erupt);
        }
        LedgerEffects.layerNanos += System.nanoTime() - t0;
    }

    /**
     * Step 4.8: Second Origin seal marks in the school's colour, through the release (spreading in over its first
     * half second) and over a prestiged mage's held power-up.
     */
    private static void seals(PoseStack stack, MultiBufferSource buffers, AbstractClientPlayer player,
                              net.minecraft.client.model.PlayerModel<AbstractClientPlayer> model, boolean powered,
                              float partial) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        double now = level.getGameTime() + partial;
        double age = SecondOriginFx.releaseAge(player.getId(), now);
        float strength;
        String school;
        if (age >= 0) {
            strength = (float) Math.min(1, age / 10.0) * (float) Math.min(1, (30 - age) / 8.0 + .2);
            school = SecondOriginFx.school(player.getId());
        } else {
            var rank = ClientPayloads.ranks().get(player.getId());
            if (!powered || rank == null || rank.prestige() < 1) return;
            strength = .55f + .1f * (float) Math.sin((player.tickCount + partial) * .15);
            school = rank.school();
        }
        PowerUpSkin.renderSeals(stack, buffers, player, model, WardrobeClient.auraTint(player.getId(), MagicFx.school(school).primary), strength);
    }

    private static void captureExceed(PoseStack stack, PlayerModel<?> model, AbstractClientPlayer player) {
        var display = LedgerEffects.exceedDisplay(player);
        if (display == null) return;
        ExceedPose pose = EXCEED_POSES.computeIfAbsent(player.getId(), ignored -> new ExceedPose(player.getUUID().getLeastSignificantBits() >>> 44));
        pose.slug = display.slug();
        pose.look = ExceedClient.look(player.getId());
        pose.watch(player, display.carry(), player.level().getGameTime());
        copyFrame(stack, pose.root);
        stack.pushPose();
        model.body.translateAndRotate(stack);
        copyFrame(stack, pose.torso);
        stack.popPose();
        pose.frameSeen = frame;
    }

    private static void capture(PoseStack stack, PlayerModel<?> model, AbstractClientPlayer player, Attachment attachment) {
        attachment.left = player.getMainArm() == HumanoidArm.LEFT;
        attachment.flying = WingsClient.flying(player);
        attachment.captureArm(model);
        if (attachment.powerUp) {
            capturePart(attachment.limbs, MoveShapes.LEFT_ARM, model.leftArm);
            capturePart(attachment.limbs, MoveShapes.RIGHT_ARM, model.rightArm);
            // Evan's pick 2 (Dec 13): the aura's flames bend back against the way the mage moves. Body frame:
            // +x is the mage's right, +z forward.
            // Position change, not delta movement: other players' velocity isn't synced to this client.
            double vx = player.getX() - player.xo, vz = player.getZ() - player.zo;
            double yaw = Math.toRadians(player.yBodyRot);
            double forward = -vx * Math.sin(yaw) + vz * Math.cos(yaw), right = -vx * Math.cos(yaw) - vz * Math.sin(yaw);
            attachment.windX += (-right - attachment.windX) * .25;
            attachment.windZ += (-forward - attachment.windZ) * .25;
        }
        capturePart(attachment.limbs, MoveShapes.HEAD, model.head);
        copyFrame(stack, attachment.root);
        if (attachment.hasTorso()) {
            stack.pushPose();
            model.body.translateAndRotate(stack);
            copyFrame(stack, attachment.torso);
            stack.popPose();
        }
        attachment.frameSeen = frame;
    }

    /**
     * Evan (Dec 12): the Mirror Demon wears your full form too. Its renderer captures the same body frames a player
     * layer does, so the form track keyed to the demon draws on it.
     */
    static void captureMob(PoseStack stack, MultiBufferSource buffers, int light, net.minecraft.world.entity.LivingEntity mob,
                           PlayerModel<?> model, net.minecraft.resources.ResourceLocation skin, float partial) {
        if (!inWorld || mob.isInvisible()) return;
        TakeOverWorn.render(stack, buffers, light, mob, model, skin, partial);
        Attachment attachment = LedgerEffects.attachment(mob.getId());
        if (attachment == null) return;
        attachment.left = mob.getMainArm() == HumanoidArm.LEFT;
        attachment.flying = false;
        attachment.captureArm(model);
        capturePart(attachment.limbs, MoveShapes.HEAD, model.head);
        copyFrame(stack, attachment.root);
        if (attachment.hasTorso()) {
            stack.pushPose();
            model.body.translateAndRotate(stack);
            copyFrame(stack, attachment.torso);
            stack.popPose();
        }
        attachment.frameSeen = frame;
    }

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

    /** Full transformations with their own whole-body look (Evan, Dec 11). */
    static final String SATAN_FULL = "arcaneguilds:satan_soul_full", HARPY = "arcaneguilds:harpy",
            DARKNESS = "arcaneguilds:dark_ecriture_darkness", ASTRAL_BODY = "arcaneguilds:astral_body";

    static final class Attachment {
        final MoveDef move;
        final String preset;
        final boolean powerUp;
        final PoseStack.Pose root = new PoseStack().last(), torso = new PoseStack().last();
        final float[] limbs = new float[MoveShapes.LIMB_FLOATS];
        long frameSeen = -1;
        /** Power-ups: the smoothed body-frame wind the flames bend with, and when the last eruption began. */
        double windX, windZ;
        long eruptAt = Long.MIN_VALUE / 4;
        boolean left, flying;

        /** Step 2.18: an attachment drawn by its own look id (Animal Soul: Bird's wings). */
        Attachment(MoveDef move, String preset) {
            this(move, preset, false);
        }

        Attachment(MoveDef move, String preset, boolean powerUp) {
            this.move = move;
            this.preset = preset;
            this.powerUp = powerUp;
        }

        Attachment(MoveDef move) {
            this.move = move;
            this.powerUp = false;
            // Step 2.10 pick 3: a full form can name its own look ("look": "beast_soul") over its fx preset.
            String look = move.behavior().text("look", "");
            this.preset = look.isEmpty() ? FxPresets.presetId(move) : "arcaneguilds:" + look;
        }

        boolean hasTorso() {
            return "arcaneguilds:satan_soul".equals(preset)
                    || SATAN_FULL.equals(preset)
                    || DARKNESS.equals(preset)
                    || ASTRAL_BODY.equals(preset)
                    || com.arcaneguilds.magic.client.fx.SoulShapes.is(preset)
                    || HARPY.equals(preset)
                    || LedgerEffects.BIRD.equals(preset)
                    || "arcaneguilds:lizardman".equals(preset)
                    || "arcaneguilds:beast_soul_lizardman".equals(preset)
                    || "arcaneguilds:beast_soul".equals(preset)
                    || "arcaneguilds:animal_soul_cat".equals(preset)
                    || "arcaneguilds:animal_soul_penguin".equals(preset);
        }

        boolean visibleThisFrame() {
            return frameSeen == frame;
        }

        void captureArm(PlayerModel<?> model) {
            capturePart(limbs, left ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM, left ? model.leftArm : model.rightArm);
        }

        void draw(FxCanvas canvas, double age) {
            canvas.pose(root);
            if (powerUp) {
                var level = net.minecraft.client.Minecraft.getInstance().level;
                double erupt = level == null ? 1e9 : level.getGameTime() - eruptAt;
                com.arcaneguilds.magic.client.fx.Step37Shapes.motion(windX, windZ, erupt);
                // A Dragon Slayer's form is drawn round them in the world (DragonForms); only the eyes sit on the face.
                if (com.arcaneguilds.magic.client.fx.DragonForms.is(preset)) {
                    com.arcaneguilds.magic.client.fx.DragonForms.eyes(canvas, LOCAL, limbs, preset, move.school(), age);
                    return;
                }
                if (com.arcaneguilds.magic.client.fx.Step38Shapes.draw(canvas, LOCAL, limbs, preset, age, LedgerEffects.low())) return;
                com.arcaneguilds.magic.client.fx.Step37Shapes.draw(canvas, LOCAL, limbs, preset, move.school(), age,
                        move.fx().resolvedTint((long) age, MagicFx.school(move).primary), LedgerEffects.low());
                return;
            }
            if (TakeOverWorn.ofForm(move, preset) != null) return;    // the creature's own body is drawn with the player
            // Step 3.9c (Evan, Dec 14): every soul has a body of its own; its partial form wears the arm and head.
            if (com.arcaneguilds.magic.client.fx.SoulShapes.is(preset)) {
                drawArm(canvas, age);
                com.arcaneguilds.magic.client.fx.SoulShapes.head(canvas, LOCAL, limbs, preset, age, canvas.light());
                if (!com.arcaneguilds.magic.client.fx.SoulShapes.partial(preset))
                    com.arcaneguilds.magic.client.fx.SoulShapes.body(canvas.pose(torso), LOCAL, preset, age, flying,
                            canvas.light());
                return;
            }
            switch (preset) {
                case "arcaneguilds:beast_arm", "arcaneguilds:beast_takeover", "arcaneguilds:beast_arm_iron_bull",
                        "arcaneguilds:animal_soul_takeover", "arcaneguilds:demon_takeover" -> drawArm(canvas, age);
                case "arcaneguilds:beast_soul" -> {
                    drawArm(canvas, age);
                    MoveShapes.demonHorns(canvas, LOCAL, limbs, canvas.light(),
                            com.arcaneguilds.magic.client.fx.Materials.BONE);
                    com.arcaneguilds.magic.client.fx.KitShapes.beastSoulBody(canvas.pose(torso), LOCAL, age, canvas.light());
                }
                case "arcaneguilds:lizardman", "arcaneguilds:beast_soul_lizardman" -> {
                    drawArm(canvas, age);
                    com.arcaneguilds.magic.client.fx.KitShapes.lizardBody(canvas.pose(torso), LOCAL, age, canvas.light());
                }
                case "arcaneguilds:animal_soul_cat" -> {
                    drawArm(canvas, age);
                    com.arcaneguilds.magic.client.fx.Step14Shapes.catBody(canvas.pose(torso), LOCAL, age, canvas.light());
                }
                case LedgerEffects.BIRD -> com.arcaneguilds.magic.client.fx.Step218Shapes.birdWings(
                        canvas.pose(torso), LOCAL, age, flying, canvas.light());
                case "arcaneguilds:animal_soul_penguin" ->
                        com.arcaneguilds.magic.client.fx.Step14Shapes.penguinBody(canvas.pose(torso), LOCAL, age, canvas.light());
                case SATAN_FULL -> {
                    drawArm(canvas, age);
                    com.arcaneguilds.magic.client.fx.FullFormShapes.satanSoulFull(canvas.pose(torso), LOCAL, limbs, age,
                            flying, canvas.light());
                }
                case HARPY -> {
                    drawArm(canvas, age);
                    com.arcaneguilds.magic.client.fx.FullFormShapes.harpy(canvas.pose(torso), LOCAL, limbs, age, flying,
                            canvas.light());
                }
                case DARKNESS -> {
                    drawArm(canvas, age);
                    com.arcaneguilds.magic.client.fx.FullFormShapes.darkness(canvas.pose(torso), LOCAL, limbs, age, flying,
                            canvas.light());
                }
                case ASTRAL_BODY -> {
                    drawArm(canvas, age);
                    com.arcaneguilds.magic.client.fx.FullFormShapes.astralBody(canvas.pose(torso), LOCAL, limbs, age, flying,
                            canvas.light());
                }
                default -> {
                    MoveShapes.demonHorns(canvas, LOCAL, limbs, canvas.light());
                    MoveShapes.demonBody(canvas.pose(torso), LOCAL, age, flying, canvas.light());
                }
            }
        }

        void drawArm(FxCanvas canvas, double age) {
            MoveShapes.armPoints(LOCAL, limbs, left, ELBOW, FIST, FRONT);
            for (int axis = 0; axis < 3; axis++) FRONT[axis] -= ELBOW[axis];
            if (com.arcaneguilds.magic.client.fx.SoulShapes.is(preset)) {
                com.arcaneguilds.magic.client.fx.SoulShapes.arm(canvas, ELBOW, FIST, FRONT, preset, age, canvas.light());
                return;
            }
            switch (preset) {
                case "arcaneguilds:beast_arm", "arcaneguilds:beast_takeover", "arcaneguilds:beast_arm_iron_bull",
                        "arcaneguilds:animal_soul_takeover", "arcaneguilds:demon_takeover" ->
                        MoveShapes.ironGauntlet(canvas, ELBOW, FIST, FRONT, age, canvas.light());
                case "arcaneguilds:beast_soul" ->
                        com.arcaneguilds.magic.client.fx.KitShapes.beastSoulArm(canvas, ELBOW, FIST, FRONT, age, canvas.light());
                case "arcaneguilds:lizardman", "arcaneguilds:beast_soul_lizardman" ->
                        com.arcaneguilds.magic.client.fx.KitShapes.lizardArm(canvas, ELBOW, FIST, FRONT, age, canvas.light());
                case "arcaneguilds:animal_soul_cat" ->
                        com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(canvas, ELBOW, FIST, FRONT, age, canvas.light());
                // Evan (Dec 11): Animal Soul: Bird is wings only, never the demon's claws.
                case "arcaneguilds:animal_soul_penguin", LedgerEffects.BIRD -> {}
                case HARPY -> com.arcaneguilds.magic.client.fx.FullFormShapes.harpyArm(canvas, ELBOW, FIST, FRONT, age,
                        canvas.light());
                case DARKNESS -> com.arcaneguilds.magic.client.fx.FullFormShapes.darknessArm(canvas, ELBOW, FIST, FRONT, age,
                        canvas.light());
                case ASTRAL_BODY -> com.arcaneguilds.magic.client.fx.FullFormShapes.astralBodyArm(canvas, ELBOW, FIST, FRONT, age,
                        canvas.light());
                default -> MoveShapes.demonHand(canvas, ELBOW, FIST, FRONT, age, canvas.light());
            }
        }
    }

    private static final double[] GRIP_ELBOW = {0, -.24, .30}, GRIP_FIST = {0, -.10, .04}, GRIP_UP = {0, 1, 0};

    public static void heldItem(net.minecraft.world.entity.LivingEntity entity,
                                net.minecraft.world.item.ItemDisplayContext context, PoseStack stack, int light) {
        if (!(entity instanceof AbstractClientPlayer player) || player.isInvisible()) return;
        var handContext = player.getMainArm() == HumanoidArm.LEFT
                ? net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                : net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        if (context != handContext) return;
        Attachment attachment = LedgerEffects.attachment(player.getId());
        if (attachment == null || TakeOverWorn.ofForm(attachment.move, attachment.preset) != null) return;
        FxCanvas canvas = FxCanvas.begin(stack.last()).light(FxCanvas.magicLight(light));
        if (com.arcaneguilds.magic.client.fx.SoulShapes.is(attachment.preset)) {
            com.arcaneguilds.magic.client.fx.SoulShapes.arm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP, attachment.preset,
                    player.tickCount, canvas.light());
            canvas.end();
            return;
        }
        switch (attachment.preset) {
            case "arcaneguilds:beast_arm", "arcaneguilds:beast_takeover", "arcaneguilds:beast_arm_iron_bull",
                    "arcaneguilds:animal_soul_takeover", "arcaneguilds:demon_takeover" ->
                    MoveShapes.ironGauntlet(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP, player.tickCount, canvas.light());
            case "arcaneguilds:beast_soul" ->
                    com.arcaneguilds.magic.client.fx.KitShapes.beastSoulArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                            player.tickCount, canvas.light());
            case "arcaneguilds:lizardman", "arcaneguilds:beast_soul_lizardman" ->
                    com.arcaneguilds.magic.client.fx.KitShapes.lizardArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                            player.tickCount, canvas.light());
            case "arcaneguilds:animal_soul_cat" ->
                    com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                            player.tickCount, canvas.light());
            case "arcaneguilds:animal_soul_penguin", LedgerEffects.BIRD -> {}
            case HARPY -> com.arcaneguilds.magic.client.fx.FullFormShapes.harpyArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                    player.tickCount, canvas.light());
            case DARKNESS -> com.arcaneguilds.magic.client.fx.FullFormShapes.darknessArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                    player.tickCount, canvas.light());
            case ASTRAL_BODY -> com.arcaneguilds.magic.client.fx.FullFormShapes.astralBodyArm(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP,
                    player.tickCount, canvas.light());
            default -> MoveShapes.demonHand(canvas, GRIP_ELBOW, GRIP_FIST, GRIP_UP, player.tickCount, canvas.light());
        }
        canvas.end();
    }

    public static void firstPerson(PlayerRenderer renderer, PoseStack stack, MultiBufferSource buffers,
                                   AbstractClientPlayer player, ModelPart drawnArm, int light) {
        var model = renderer.getModel();
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        if (player.isInvisible()) return;
        if (TakeOverWorn.firstPersonArm(stack, buffers, light, player, drawnArm, drawnArm == model.leftArm)) return;
        if (drawnArm != (left ? model.leftArm : model.rightArm)) return;
        CastWorn.firstPersonArm(stack, buffers, light, player, drawnArm, left);
        RequipWorn.renderFirstPersonArm(stack, buffers, light, player, drawnArm, left);
        HeldItems.firstPersonArm(stack, buffers, light, player, drawnArm, left);
        Attachment attachment = LedgerEffects.attachment(player.getId());
        if (attachment == null || TakeOverWorn.ofForm(attachment.move, attachment.preset) != null) return;
        attachment.left = left;
        attachment.captureArm(model);
        copyFrame(stack, attachment.root);
        FxCanvas canvas = FxCanvas.begin(attachment.root).light(FxCanvas.magicLight(light));
        attachment.drawArm(canvas, player.tickCount);
        canvas.end();
    }
}
