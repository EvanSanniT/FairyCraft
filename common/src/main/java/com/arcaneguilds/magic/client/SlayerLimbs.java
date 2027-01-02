package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Step33Shapes;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A Slayer fights with a dragon's (or god's) body: the Iron Fist burns on the fist, the Claw on the kicking foot, a
 * Wing Attack along both arms, a Roar gathers in the mouth and a Sword Horn wraps the mage from the head down. While a
 * Slayer casts, that part of them is wrapped in their element.
 *
 * <p>Evan (Dec 22): Slayer magic is made of packed pixel flames, never bare 3D shapes. The player layer notes where the
 * limb is this frame and the flames are drawn there with the rest of the world's effects.
 */
final class SlayerLimbs {
    private SlayerLimbs() {}

    enum Part { FIST, ARMS, FEET, MOUTH, ALL }

    private record Spot(Vector3f at, float size) {}

    private record Wrap(MoveDef move, List<Spot> spots, double weight, int frame) {}

    private static final Map<Integer, Wrap> WRAPS = new HashMap<>();
    private static int frame;

    static boolean slayer(MoveDef m) { return m != null && m.school().endsWith("_slayer"); }

    /** Which part of the body a spell fights with, told by its name. */
    static Part part(String move, boolean bothHands) {
        String id = move.substring(move.indexOf(':') + 1);
        if (has(id, "roar", "breath", "scream", "bellow")) return Part.MOUTH;
        if (has(id, "horn", "rush", "pounce", "dive", "phoenix", "charge", "jet", "dash", "step", "slip", "vault", "blink", "flicker"))
            return Part.ALL;
        if (has(id, "dragons_claw", "kick", "heel", "foot", "talon", "leap")) return Part.FEET;
        if (has(id, "wing", "brilliant", "twin", "cross", "dual", "burst", "nova")) return Part.ARMS;
        return bothHands ? Part.ARMS : Part.FIST;
    }

    private static boolean has(String id, String... words) {
        for (String w : words) if (id.contains(w)) return true;
        return false;
    }

    /** The flames a school is made of; two for the dual modes. */
    static String[] flames(MoveDef m) {
        String id = m.id(), school = m.school().substring(m.school().indexOf(':') + 1);
        if (id.contains("lightning_flame")) return new String[] {"dragon_fire", "lightning"};
        if (id.contains("white_shadow")) return new String[] {"white", "dark"};
        if (id.contains("iron_shadow")) return new String[] {"iron", "dark"};
        return switch (school) {
            case "fire_dragon_slayer" -> new String[] {"dragon_fire"};
            case "lightning_dragon_slayer" -> new String[] {"lightning"};
            case "iron_dragon_slayer" -> new String[] {"iron"};
            case "shadow_dragon_slayer" -> new String[] {"dark"};
            case "white_dragon_slayer" -> new String[] {"white", "gold"};
            case "poison_dragon_slayer" -> new String[] {"poison"};
            case "fire_god_slayer" -> new String[] {"god_fire"};
            case "lightning_god_slayer" -> new String[] {"god_lightning"};
            case "sky_god_slayer" -> new String[] {"god_wind"};
            case "ice_devil_slayer" -> new String[] {"ice"};
            default -> new String[] {"wind"};
        };
    }

    /** Notes where the burning limb is this frame, from the posed model. {@code stack} is the mage's, in the world. */
    static void capture(PoseStack stack, LivingEntity e, PlayerModel<?> model, MoveDef move, double w, boolean bothHands, boolean left) {
        capture(stack, e, model, move, w, part(move.id(), bothHands), left);
    }

    /** Both fists, and while the spell itself is cast ({@code casting}) the limb it fights with too. */
    static void captureFists(PoseStack stack, LivingEntity e, PlayerModel<?> model, MoveDef move, double w, boolean casting) {
        Part part = casting ? part(move.id(), true) : Part.ARMS;
        capture(stack, e, model, move, w, part, false);
        if (part == Part.ALL) return;
        var spots = WRAPS.get(e.getId()).spots;
        fist(stack, model.rightArm, -1, spots);
        fist(stack, model.leftArm, 1, spots);
    }

    /** A fist burning hard enough to see across a fight, with tongues licking back to the elbow. */
    private static void fist(PoseStack stack, ModelPart part, int side, List<Spot> out) {
        spot(stack, part, side, 10.5f, 0, .78f, out);
        spot(stack, part, side, 7.5f, 0, .58f, out);
        spot(stack, part, side, 4.5f, 0, .4f, out);
    }

    /** The whole mage, for a body that became the element. */
    static void captureAll(PoseStack stack, LivingEntity e, PlayerModel<?> model, MoveDef move, double w) {
        capture(stack, e, model, move, w, Part.ALL, false);
    }

    private static void capture(PoseStack stack, LivingEntity e, PlayerModel<?> model, MoveDef move, double w, Part part, boolean left) {
        var spots = new ArrayList<Spot>();
        switch (part) {
            case FIST -> arm(stack, left ? model.leftArm : model.rightArm, left ? 1 : -1, spots);
            case ARMS -> {
                arm(stack, model.rightArm, -1, spots);
                arm(stack, model.leftArm, 1, spots);
            }
            case FEET -> {
                leg(stack, model.rightLeg, spots);
                leg(stack, model.leftLeg, spots);
            }
            case MOUTH -> {
                spot(stack, model.head, 0, -2, -6, .3f, spots);
                spot(stack, model.head, -2.5f, -1.5f, -5, .2f, spots);
                spot(stack, model.head, 2.5f, -1.5f, -5, .2f, spots);
            }
            case ALL -> {
                spot(stack, model.head, 0, -6, -2, .5f, spots);
                spot(stack, model.body, -4, 3, 0, .5f, spots);
                spot(stack, model.body, 4, 3, 0, .5f, spots);
                spot(stack, model.body, 0, 10, 2, .5f, spots);
                arm(stack, model.rightArm, -1, spots);
                arm(stack, model.leftArm, 1, spots);
            }
        }
        WRAPS.put(e.getId(), new Wrap(move, spots, w, frame));
    }

    private static void arm(PoseStack stack, ModelPart part, int side, List<Spot> out) {
        spot(stack, part, side, 10, 0, .46f, out);
        spot(stack, part, side, 7, 0, .34f, out);
        spot(stack, part, side, 4, 0, .24f, out);
    }

    private static void leg(PoseStack stack, ModelPart part, List<Spot> out) {
        spot(stack, part, 0, 11, -1, .46f, out);
        spot(stack, part, 0, 7, 0, .3f, out);
    }

    private static void spot(PoseStack stack, ModelPart part, float x, float y, float z, float size, List<Spot> out) {
        stack.pushPose();
        part.translateAndRotate(stack);
        out.add(new Spot(stack.last().pose().transformPosition(x / 16, y / 16, z / 16, new Vector3f()), size));
        stack.popPose();
    }

    /** Draws the flames of everyone seen this frame, then starts the next. Points are already relative to the camera. */
    static void render(FxCanvas canvas, float partial, boolean low) {
        var level = Minecraft.getInstance().level;
        if (level != null)
            for (var e : WRAPS.entrySet()) {
                var wrap = e.getValue();
                if (wrap.frame != frame || LedgerEffects.ownFirstPerson(level.getEntity(e.getKey()))) continue;
                wrap(canvas, wrap.move, wrap.spots, wrap.weight, level.getGameTime() + partial, 1, low);
            }
        WRAPS.values().removeIf(w -> w.frame < frame - 2);
        frame++;
    }

    /** The fist in the mage's own view, over the drawn hand. */
    static void firstPerson(PoseStack stack, ModelPart hand, MoveDef move, double w, double age, boolean left, int light) {
        var spots = new ArrayList<Spot>();
        fist(stack, hand, left ? 1 : -1, spots);
        var canvas = FxCanvas.begin(new PoseStack().last()).light(FxCanvas.magicLight(light));
        wrap(canvas, move, spots, w, age, .5, false);
        canvas.end();
    }

    /** The hand of a mage who holds a Dragon Slayer's form, in their own view. */
    static void formHand(PoseStack stack, ModelPart hand, PlayerFormLayer.Attachment form, double age, boolean left, int light) {
        var spots = new ArrayList<Spot>();
        fist(stack, hand, left ? 1 : -1, spots);
        var canvas = FxCanvas.begin(new PoseStack().last()).light(FxCanvas.magicLight(light));
        com.arcaneguilds.magic.client.fx.DragonForms.hand(canvas, spots.stream().map(Spot::at).toList(), form.preset, form.move.school(), left, age);
        canvas.end();
    }

    private static void wrap(FxCanvas canvas, MoveDef move, List<Spot> spots, double w, double age, double scale, boolean low) {
        String[] flames = flames(move);
        int tint = MagicFx.tint(move, (int) age, 0);
        com.arcaneguilds.magic.client.fx.DragonBlaze.clock(age);
        // Right before the eye the flames stay on the hand: drifting as far as they do in the world, they'd hang in the sky.
        double hold = scale < 1 ? .38 : 1;
        int each = low ? 2 : spots.size() > 8 ? 3 : 5;
        for (int s = 0; s < spots.size(); s++) {
            var spot = spots.get(s);
            for (int i = 0; i < each; i++) {
                int seed = s * 7 + i;
                double t = (age * .085 + MoveShapes.hash(seed, 5)) % 1, a = seed * 2.39996 + age * .11;
                double r = i == 0 ? 0 : spot.size * .42 * hold;
                // The first one sits on the limb, the rest rise off it and burn out.
                double rise = i == 0 ? 0 : t * spot.size * 1.25 * hold;
                double size = spot.size * scale * (i == 0 ? 1.15 : 1.05 - .75 * t) * (.45 + .55 * w);
                float alpha = (float) Math.clamp(w * 1.4 * (i == 0 ? .85 : Math.min(t / .12, (1 - t) / .3)), 0, 1);
                if (alpha < .05) continue;
                Step33Shapes.risingPuff(canvas, flames[seed % flames.length], tint, i % 3 != 1, spot.at.x + Math.cos(a) * r,
                        spot.at.y + rise, spot.at.z + Math.sin(a) * r, size, (MoveShapes.hash(seed, 9) - .5) * .5, alpha);
            }
        }
    }
}
