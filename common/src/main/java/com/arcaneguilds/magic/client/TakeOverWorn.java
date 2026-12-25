package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Evan (Dec 24): Take Over magic that looks and moves like the show. A full transformation replaces the mage's body
 * with the creature's own ({@code tools/art/voxel/take_over.py}); a partial one changes the casting arm and brings the
 * creature's ears or horns; a spell cast without a form shows its creature for a moment, as Elfman's bull arm does.
 *
 * <p>Satan Soul's four demons and the Animal Souls keep the mage's own face (the {@code face} flag). Beasts with the
 * {@code fours} flag run on all fours, and {@code mermaid} bodies swim with a tail.
 */
public final class TakeOverWorn {
    private TakeOverWorn() {}

    enum Part { FULL, ARM, WINGS }

    record Look(String slug, Part part) {
        VoxelModel model() { return VoxelModel.get("take_over", slug); }
    }

    private record Flash(Look look, long until) {}

    private static final Look NONE = new Look("", Part.FULL);
    private static final Map<String, Look> FORMS = new HashMap<>();
    private static final Map<Integer, Flash> FLASHES = new HashMap<>();
    /** How far into the four-legged run each mage is, 0 to 1, eased between frames. */
    private static final Map<Integer, double[]> RUNS = new HashMap<>();

    /** Spells whose creature isn't in their name. A star before the creature means the whole body, a tilde its wings. */
    private static final Map<String, String> SPELL_CREATURES = Map.ofEntries(
            Map.entry("beast_arm_iron_bull", "iron_bull"), Map.entry("beast_arm_black_bull", "black_bull"),
            Map.entry("beast_arm_bear", "bear_arm"), Map.entry("beast_arm_claw", "weretiger"),
            Map.entry("beast_arm_horn_charge", "bison"), Map.entry("beast_arm_pounce", "lynx"),
            Map.entry("beast_arm_scale_bull", "lizardman"), Map.entry("beast_arm_stone_bull", "sand_beast"),
            Map.entry("beast_arm_jet_black_sword", "black_bull"), Map.entry("beast_arm_shell", "rhino"),
            Map.entry("beast_arm_tail_sweep", "*lizardman"), Map.entry("beast_pounce", "lynx"),
            Map.entry("feral_vault", "weretiger"),
            Map.entry("pool_b_beast_arm_barbed_claw", "badger"), Map.entry("pool_b_beast_arm_battering_ram", "goat"),
            Map.entry("pool_b_beast_arm_behemoth_slam", "beast_soul"), Map.entry("pool_b_beast_arm_hammer_horn", "bison"),
            Map.entry("pool_b_beast_arm_pincer_throw", "croc"), Map.entry("pool_b_beast_arm_scale_mantle", "*lizardman"),
            Map.entry("pool_b_beast_arm_tusk_parry", "boar"), Map.entry("pool_b_beast_arm_twin_antlers", "deer"),
            Map.entry("abyssal_wingburst", "~satan_soul"), Map.entry("eclipse_dive", "~satan_soul"),
            Map.entry("pool_b_nightwing_shear", "~satan_soul"),
            Map.entry("animal_soul_cat_claw", "*cat"), Map.entry("pool_b_animal_soul_prowling_leap", "*cat"),
            Map.entry("animal_soul_burrow", "*rabbit"), Map.entry("pool_b_animal_soul_burrow_feint", "*rabbit"),
            Map.entry("animal_soul_rabbit", "*rabbit"), Map.entry("animal_soul_rabbit_kick", "*rabbit"),
            Map.entry("pool_b_animal_soul_spring_heel", "*rabbit"),
            Map.entry("animal_soul_penguin", "*penguin"), Map.entry("animal_soul_penguin_slide", "*penguin"),
            Map.entry("animal_soul_bird", "~bird"), Map.entry("animal_soul_bird_dive", "~bird"),
            Map.entry("animal_soul_feather_shot", "~bird"), Map.entry("pool_b_animal_soul_feather_screen", "~bird"),
            Map.entry("pool_b_animal_soul_migratory_flight", "~bird"), Map.entry("pool_b_animal_soul_quill_flick", "~bird"),
            Map.entry("peregrine_swoop", "~hawk"), Map.entry("animal_soul_fur_guard", "*fox"),
            Map.entry("pool_b_animal_soul_shell_curl", "*turtle"), Map.entry("pool_b_animal_soul_webbed_sprint", "*duck"),
            Map.entry("stag_hop", "*deer"));

    /** The body a held form wears, from the look the form names; null when it has none of its own. */
    static Look ofForm(MoveDef move, String preset) {
        var look = FORMS.computeIfAbsent(preset + "|" + move.id(), k -> formLook(slug(move.id()), slug(preset)));
        return look == NONE || look.model() == null ? null : look;
    }

    static Look formLook(String move, String look) {
        if (look.startsWith("soul_")) return look.endsWith("_partial")
                ? new Look(look.substring(5, look.length() - 8), Part.ARM) : new Look(look.substring(5), Part.FULL);
        return switch (look) {
            case "beast_soul" -> new Look("beast_soul", Part.FULL);
            case "lizardman", "beast_soul_lizardman" -> new Look("lizardman", Part.FULL);
            case "satan_soul_full" -> new Look("satan_soul", Part.FULL);
            case "satan_soul" -> new Look("satan_soul", Part.ARM);
            case "harpy" -> new Look("harpy", Part.FULL);
            case "animal_soul_cat" -> new Look("cat", Part.FULL);
            case "animal_soul_penguin" -> new Look("penguin", Part.FULL);
            case "animal_soul_rabbit" -> new Look("rabbit", Part.FULL);
            case "animal_soul_bird" -> new Look("bird", Part.WINGS);
            case "beast_arm", "beast_takeover", "beast_arm_iron_bull" ->
                    new Look(move.equals("beast_arm_black_bull") ? "black_bull" : "iron_bull", Part.ARM);
            default -> NONE;
        };
    }

    private static String slug(String id) { return id.substring(id.indexOf(':') + 1); }

    /** The creature a spell of the three Take Over magics shows for a moment, or null. */
    static Look ofSpell(MoveDef m) {
        String school = slug(m.school()), id = slug(m.id());
        boolean demon = school.equals("demon");
        if (!demon && !school.equals("beast") && !school.equals("animal_soul")) return null;
        String own = SPELL_CREATURES.get(id);
        if (own != null) return switch (own.charAt(0)) {
            case '*' -> new Look(own.substring(1), Part.FULL);
            case '~' -> new Look(own.substring(1), Part.WINGS);
            default -> new Look(own, Part.ARM);
        };
        for (int cut = id.lastIndexOf('_'); cut > 0; cut = id.lastIndexOf('_', cut - 1)) {
            var look = new Look(id.substring(0, cut), Part.ARM);
            if (look.model() != null) return look;
        }
        return demon ? new Look("satan_soul", Part.ARM) : null;
    }

    /** A spell left {@code owner}'s hands: its creature shows for a moment, unless a form is already worn. */
    static void cast(int owner, MoveDef m, long now) {
        var look = ofSpell(m);
        if (look == null || look.model() == null) return;
        FLASHES.put(owner, new Flash(look, now + (look.part == Part.ARM ? 14 : 18)));
    }

    static void clear() {
        FLASHES.clear();
        RUNS.clear();
    }

    /** What {@code id} wears right now, or null. */
    static Look worn(int id) {
        var form = LedgerEffects.attachment(id);
        if (form != null) {
            var look = ofForm(form.move, form.preset);
            if (look != null && look.part != Part.WINGS) return look;
            if (look == null) return null;
            var flash = flash(id);
            return flash == null ? look : flash;
        }
        return flash(id);
    }

    private static Look flash(int id) {
        var f = FLASHES.get(id);
        if (f == null) return null;
        var level = Minecraft.getInstance().level;
        if (level == null || level.getGameTime() >= f.until || level.getGameTime() < f.until - 40) {
            FLASHES.remove(id);
            return null;
        }
        return f.look;
    }

    /** True when the creature's body stands in for the whole mage (armour and outfits stay off). */
    static boolean replacesBody(int id) {
        if (PlayerFormLayer.previewing()) return false;
        var look = worn(id);
        return look != null && look.part == Part.FULL || CastWorn.replaces(id);
    }

    /** Hides the parts of the mage the creature replaces; called while the player model gets its visible parts. */
    public static void hideBody(PlayerModel<?> model, LivingEntity entity) {
        if (PlayerFormLayer.previewing()) return;                               // the My Look page shows the mage
        if (CastWorn.replaces(entity.getId()) && !entity.isInvisible() && !entity.isSpectator()) {
            model.setAllVisible(false);
            return;
        }
        var look = worn(entity.getId());
        if (look == null || entity.isInvisible() || entity.isSpectator() || look.part == Part.WINGS) return;
        if (look.part == Part.FULL) {
            model.setAllVisible(false);
            return;
        }
        boolean left = entity.getMainArm() == HumanoidArm.LEFT;
        (left ? model.leftArm : model.rightArm).visible = false;
        (left ? model.leftSleeve : model.rightSleeve).visible = false;
    }

    /** Draws the creature over (or instead of) the mage. Returns true when it replaced the whole body. */
    static boolean render(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity entity,
                          PlayerModel<?> parent, ResourceLocation skin, float partial) {
        var look = worn(entity.getId());
        if (look == null) return false;
        var model = look.model();
        model.reset();
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        follow(model, "head", parent.head);
        follow(model, "body", parent.body);
        follow(model, "right_arm", parent.rightArm);
        follow(model, "left_arm", parent.leftArm);
        follow(model, "right_leg", parent.rightLeg);
        follow(model, "left_leg", parent.leftLeg);
        double age = entity.tickCount + partial;
        double speed = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        var out = buffers.getBuffer(model.type(1));
        if (look.part == Part.FULL) {
            boolean swims = entity.isInWater() && !entity.onGround();
            if (model.flags.contains("fours")) gallop(model, run(entity, speed, swims), age);
            swim(model, swims && model.flags.contains("mermaid"), speed, age);
            sway(model, age, Math.min(1, speed * 4), !entity.onGround(), entity.getAttackAnim(partial));
            model.draw(stack, out, light, overlay, -1, true);
            if (model.flags.contains("face")) face(stack, buffers, light, overlay, parent, model, skin);
            return true;
        }
        if (look.part == Part.WINGS) {
            sway(model, age, Math.min(1, speed * 4), !entity.onGround(), 0);
            stack.pushPose();
            parent.body.translateAndRotate(stack);
            for (String wing : new String[] {"wing_r", "wing_l"}) {
                var bone = model.bones.get(wing);
                if (bone != null) bone.draw(stack, out, light, overlay, -1, true);
            }
            stack.popPose();
            return false;
        }
        sway(model, age, 0, false, 0);
        var arm = model.bones.get(entity.getMainArm() == HumanoidArm.LEFT ? "left_arm" : "right_arm");
        if (arm != null) arm.draw(stack, out, light, overlay, -1, true);
        var crest = model.bones.get("crest");
        if (crest != null) {
            stack.pushPose();
            parent.head.translateAndRotate(stack);
            crest.draw(stack, out, light, overlay, -1, true);
            stack.popPose();
        }
        return false;
    }

    /** The mage's own face, looking out of the demon or animal, wherever the creature carries its head. */
    private static void face(PoseStack stack, MultiBufferSource buffers, int light, int overlay, PlayerModel<?> parent,
                             VoxelModel model, ResourceLocation skin) {
        var head = parent.head;
        var bone = model.bones.get("head").part;
        float x = head.x, y = head.y, z = head.z;
        head.setPos(bone.x, bone.y, bone.z);
        head.visible = true;
        head.render(stack, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, overlay);
        head.visible = false;
        head.setPos(x, y, z);
    }

    private static void follow(VoxelModel model, String bone, ModelPart part) {
        var b = model.bones.get(bone);
        if (b != null) b.part.copyFrom(part);
    }

    /** Bench: everyone runs. */
    static boolean benchRun;

    private static double run(LivingEntity e, double speed, boolean swims) {
        if (benchRun) return 1;
        double want = !swims && e.onGround() && !e.isCrouching() && !e.isPassenger() ? Math.clamp((speed - .17) / .08, 0, 1) : 0;
        if (!e.onGround() && !swims && RUNS.containsKey(e.getId())) want = RUNS.get(e.getId())[0] > .5 ? 1 : 0;   // mid-leap
        if (want == 0 && !RUNS.containsKey(e.getId())) return 0;
        var r = RUNS.computeIfAbsent(e.getId(), k -> new double[] {0, e.tickCount});
        r[0] += Math.clamp(want - r[0], -.09, .09);
        if (r[0] <= 0 && want == 0) RUNS.remove(e.getId());
        return r[0];
    }

    /** Blends the upright pose into a run on all fours: back level, paws reaching out and gathering under the body. */
    private static void gallop(VoxelModel m, double run, double age) {
        if (run <= 0) return;
        double t = age * .95, bob = Math.sin(t) * .8;
        pose(m, "body", run, 0, 8.5 + bob, -8, 1.32 + .1 * Math.sin(t), 0);
        double pitch = m.bones.get("head").part.xRot;
        pose(m, "head", run, 0, 8 + bob, -9, pitch, m.bones.get("head").part.yRot);
        for (int s = -1; s <= 1; s += 2) {
            String side = s < 0 ? "right" : "left";
            pose(m, side + "_arm", run, s * 4.5, 11 + bob, -6.5, -.15 + .95 * Math.sin(t + s * .25), 0);
            pose(m, side + "_leg", run, s * 2.6, 12, 4, .1 + .85 * Math.sin(t + 2.5 + s * .25), 0);
        }
        m.turn("tail", .75 * run, 0, 0);
    }

    private static void pose(VoxelModel m, String bone, double k, double x, double y, double z, double xRot, double yRot) {
        var p = m.bones.get(bone).part;
        float f = (float) k;
        p.x += (x - p.x) * f;
        p.y += (y - p.y) * f;
        p.z += (z - p.z) * f;
        p.xRot += (xRot - p.xRot) * f;
        p.yRot += (yRot - p.yRot) * f;
        p.zRot *= 1 - f;
    }

    private static void swim(VoxelModel m, boolean on, double speed, double age) {
        var tail = m.bones.get("fin_tail");
        if (tail == null) return;
        tail.visible = on;
        if (!on) return;
        m.bones.get("right_leg").visible = m.bones.get("left_leg").visible = false;
        double beat = .12 + Math.min(.3, speed * 1.2);
        for (int i = 0; i < 4; i++) m.turn(i == 0 ? "fin_tail" : "fin_tail" + i, beat * Math.sin(age * .45 - i * .8), 0, 0);
    }

    /** Wings, tails, ears, jaws and snakes that never quite hold still. */
    private static void sway(VoxelModel m, double age, double speed, boolean air, float swing) {
        double beat = air ? .42 * Math.sin(age * .42) - .1 : .05 * Math.sin(age * .07);
        m.turn("wing_r", 0, -beat, 0);
        m.turn("wing_l", 0, beat, 0);
        for (int i = 0; i < 8; i++)
            m.turn(i == 0 ? "tail" : "tail" + i, .03 * Math.sin(age * .1 - i * .6) + (i == 0 ? .35 * speed : 0),
                    0, .07 * Math.sin(age * .08 - i * .5));
        for (int i = 0; i < 9; i++) {
            m.turn("ft" + i, .05 * Math.sin(age * .09 + i), 0, .05 * Math.sin(age * .07 + i * .8));
            for (int k = 1; k < 4; k++) m.turn("sn" + i + k, .12 * Math.sin(age * .12 + i * 1.7 + k), 0, .14 * Math.sin(age * .1 + i + k * .7));
        }
        for (int i = 0; i < 3; i++) {
            m.turn("crab" + i + "l", 0, .06 * Math.sin(age * .2 + i), .05 * Math.sin(age * .17 + i * 2));
            m.turn("crab" + i + "r", 0, -.06 * Math.sin(age * .2 + i), -.05 * Math.sin(age * .17 + i * 2));
        }
        double bite = swing > 0 ? Math.sin(Math.PI * swing) : 0;
        m.turn("jaw", .5 * bite + .03 * Math.sin(age * .1), 0, 0);
    }

    /** The creature of a form's card in the Forms tab, or null. */
    static Look card(MoveDef form) {
        String look = form.behavior().text("look", "");
        return ofForm(form, look.isEmpty() ? FxPresets.presetId(form) : "arcaneguilds:" + look);
    }

    /** A turning picture of a creature in a menu box, with the mage's own face where it keeps one. */
    static void preview(net.minecraft.client.gui.GuiGraphics g, int x0, int y0, int x1, int y1, Look look, float size) {
        var model = look.model().reset();
        swim(model, false, 0, 0);
        if (look.part == Part.ARM)
            for (var b : model.roots) b.visible = b.name.equals("right_arm");
        sway(model, System.currentTimeMillis() % 3_600_000L / 50.0, 0, false, 0);
        var player = Minecraft.getInstance().player;
        Runnable face = null;
        if (look.part == Part.FULL && model.flags.contains("face") && player != null) {
            var skin = player.getSkin().texture();
            var faces = net.minecraft.client.model.geom.builders.LayerDefinition.create(HEAD.get(), 64, 64).bakeRoot().getChild("head");
            face = () -> {
                var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
                faces.render(g.pose(), buffers.getBuffer(RenderType.entityTranslucent(skin)),
                        net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            };
        }
        RequipWorn.preview(g, x0, y0, x1, y1, model, size, face);
    }

    private static final java.util.function.Supplier<net.minecraft.client.model.geom.builders.MeshDefinition> HEAD = () -> {
        var mesh = new net.minecraft.client.model.geom.builders.MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), net.minecraft.client.model.geom.PartPose.ZERO);
        return mesh;
    };

    /** The creature's arm in first person. Returns true when it stands in for the mage's own. */
    static boolean firstPersonArm(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity player,
                                  ModelPart drawnArm, boolean left) {
        var look = worn(player.getId());
        if (look == null || look.part == Part.WINGS) return false;
        if (look.part == Part.ARM && left != (player.getMainArm() == HumanoidArm.LEFT)) return false;
        var model = look.model();
        var bone = model.bones.get(left ? "left_arm" : "right_arm");
        model.reset();
        bone.part.copyFrom(drawnArm);
        bone.draw(stack, buffers.getBuffer(model.type(1)), light, OverlayTexture.NO_OVERLAY, -1, true);
        return true;
    }
}
