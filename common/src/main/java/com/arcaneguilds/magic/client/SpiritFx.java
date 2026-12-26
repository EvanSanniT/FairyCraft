package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Evan (Dec 24): "make them look more like the show". Every Celestial spirit is a {@link VoxelModel} with its own
 * body, clothes and weapon, and its own way of moving and striking. Used for the companions that walk beside a mage,
 * for the spirit that leaps out of its gate to use one spell, and for pictures in the K menu.
 */
final class SpiritFx {
    private SpiritFx() {}

    /** How a spirit strikes, which decides what its body does. */
    private enum Style { PUNCH, CHOP, KICK, CUT, BOW, CAST, RAISE, BITE, PECK, TAIL, FLOP, CHARGE }

    private static final Set<RenderType> USED = new LinkedHashSet<>();

    private static Style style(String spirit) {
        return switch (spirit) {
            case "leo", "sculptor" -> Style.PUNCH;
            case "taurus", "perseus", "orion", "horologium", "fornax" -> Style.CHOP;
            case "capricorn" -> Style.KICK;
            case "cancer" -> Style.CUT;
            case "sagittarius" -> Style.BOW;
            case "scorpio" -> Style.TAIL;
            case "ophiuchus", "hydra", "draco", "pisces", "delphinus", "lacerta" -> Style.BITE;
            case "corvus", "columba", "grus", "tucana", "apus", "cygnus", "phoenix", "pyxis" -> Style.PECK;
            case "plue" -> Style.FLOP;
            case "lepus", "ursa_minor", "pegasus", "sagitta", "triangulum", "norma", "caelum", "gemini" -> Style.CHARGE;
            case "libra", "aquarius", "cassiopeia" -> Style.RAISE;
            default -> Style.CAST;
        };
    }

    /** Spirits that fight with their bodies jump to their target; the others cast from where they stand. */
    static boolean leaps(String spirit) {
        return switch (style(spirit)) {
            case PUNCH, CHOP, KICK, CUT, BITE, CHARGE, PECK, FLOP -> true;
            default -> false;
        };
    }

    /** How tall the spirit is drawn compared with its model. */
    static double scale(String spirit) {
        var m = VoxelModel.get("spirit", spirit);
        return m == null ? 1 : m.scale;
    }

    /** Draws one spirit with its feet at {@code feet} (camera relative). {@code attack} runs 0 to 1 through a strike. */
    static void draw(FxCanvas c, String spirit, Vec3 feet, double yawDeg, double age, double walkPos, double walkAmt,
                     double attack, float alpha, boolean hurt, int light, boolean shelter) {
        if (alpha <= .02f) return;
        var model = VoxelModel.get("spirit", spirit);
        if (model == null) return;
        pose(model, spirit, age, walkPos, Math.min(1, walkAmt * 1.3), attack);
        double size = shelter ? 1.6 : model.scale;
        double lift = shelter ? 0 : model.hover * (1 + .22 * Math.sin(age * .09)) / 16 * model.scale;
        var stack = new PoseStack();
        c.copyPose(stack);
        stack.translate(feet.x, feet.y + lift, feet.z);
        stack.mulPose(Axis.YP.rotationDegrees((float) (180 - yawDeg)));
        // A spirit squeezes out of its gate and is drawn back into it: thin and tall at first, then itself.
        float grow = alpha >= .99f ? 1 : .25f + .75f * alpha;
        stack.scale((float) -size * grow, (float) -size * (1.3f - .3f * grow), (float) size * grow);
        stack.translate(0, -1.501, 0);
        if (shelter) model.turn("pendulum", 0, 0, .3 * Math.sin(age * .2));
        draw(model, stack, light, hurt ? 0xFFFF8A80 : 0xFFFFFFFF, alpha * veil, attack > 0);
    }

    /** 1 = solid; less lets the player see through a spirit of their own that stands before their eyes. */
    static float veil = 1;

    /** Draws an already posed model and remembers its buffer for {@link #flush}. */
    static void draw(VoxelModel model, PoseStack stack, int light, int rgb, float alpha, boolean striking) {
        var type = model.type(alpha);
        USED.add(type);
        var out = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(type);
        int a = alpha < .99f ? (int) (Math.clamp(alpha, 0, 1) * 255) : 255;
        model.draw(stack, out, light, a << 24 | rgb & 0xFFFFFF, striking);
    }

    /** Remembers a buffer something else drew a body with. */
    static void used(net.minecraft.client.renderer.RenderType type) { USED.add(type); }

    /** Sends the frame's bodies to the screen, before the glowing parts of the spells are drawn over them. */
    static void flush() {
        if (USED.isEmpty()) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (var type : USED) buffers.endBatch(type);
        USED.clear();
    }

    /** Standing, walking and striking, by the names of the bones each body has. */
    static void pose(VoxelModel m, String spirit, double age, double walk, double amount, double attack) {
        m.reset();
        double breathe = Math.sin(age * .08);
        double step = Math.cos(walk * .6662) * amount;
        m.turn("head", .02 * breathe, .05 * Math.sin(age * .031), 0);
        m.turn("right_arm", step + .03 * breathe, 0, .05 + .02 * breathe);
        m.turn("left_arm", -step - .03 * breathe, 0, -.05 - .02 * breathe);
        m.turn("right_leg", -1.2 * step, 0, 0);
        m.turn("left_leg", 1.2 * step, 0, 0);
        for (int i = 0; i < 4; i++) m.turn("leg" + i, (i == 0 || i == 3 ? 1.1 : -1.1) * step, 0, 0);

        // Long bodies sway link by link; wings beat; clock hands and halos turn.
        for (int i = 0; i < 6; i++) {
            m.turn(i == 0 ? "tail" : "tail" + i, .035 * Math.sin(age * .1 - i * .8), .07 * Math.sin(age * .07 - i * .7), 0);
            if (m.bones.containsKey("tail0")) {
                m.turn("tail0", 0, .04 * Math.sin(age * .06), 0);
            }
            m.turn("crab" + i + "l", 0, .06 * Math.sin(age * .2 + i), .05 * Math.sin(age * .17 + i * 2));
            m.turn("crab" + i + "r", 0, -.06 * Math.sin(age * .2 + i), -.05 * Math.sin(age * .17 + i * 2));
        }
        for (int h = 0; h < 3; h++) for (int i = 0; i < 4; i++)
            m.turn("tail" + h + i, .05 * Math.sin(age * .09 - i * .7 + h * 2), .06 * Math.sin(age * .06 - i + h), 0);
        boolean flies = m.hover > 0 || amount > .3 || attack > 0;
        double flap = flies ? .55 * Math.sin(age * .45) : .06 * breathe;
        if (style(spirit) == Style.PECK && !flies) flap = 1.05;    // folded wings while it stands
        m.turn("wing_r", 0, 0, -flap);
        m.turn("wing_l", 0, 0, flap);
        m.turn("spin", 0, spirit.equals("triangulum") || spirit.equals("caelum") ? age * .05 : spirit.equals("pyxis")
                ? .9 * Math.sin(age * .06) : 0, 0);
        m.turn("pendulum", 0, 0, .22 * Math.sin(age * .157));
        m.turn("minute", 0, 0, age * .02);
        m.turn("hour", 0, 0, age * .02 / 12);
        if (spirit.equals("gemini")) {
            for (int s = -1; s <= 1; s += 2) {
                String n = s < 0 ? "gemi" : "mini";
                m.move(n, 0, 1.4 * Math.sin(age * .12 + s), s * .8 * Math.cos(age * .07));
                m.turn(n, 0, 0, .06 * Math.sin(age * .1 + s));
            }
        }
        if (spirit.equals("pisces")) {
            for (int i = 0; i < 2; i++) {                             // two fish that circle each other
                double a = age * .045 + i * Math.PI;
                var b = m.bones.get("fish" + i);
                if (b == null) continue;
                b.part.x = (float) (Math.cos(a) * 11);
                b.part.z = (float) (Math.sin(a) * 9 - 10 * Math.sin(attack * Math.PI));
                b.part.y = (float) (8 + 2.5 * Math.sin(age * .08 + i * 2));
                b.part.yRot = (float) (attack > 0 ? 0 : -a);
                m.turn("fish" + i + "a", 0, .25 * Math.sin(age * .25 + i), 0);
                m.turn("fish" + i + "b", 0, .4 * Math.sin(age * .25 + i - .8), 0);
            }
        }
        if (spirit.equals("plue")) m.move("body", .25 * Math.sin(age * 2.1), 0, 0);   // he never stops shivering
        if (attack > 0) strike(m, style(spirit), attack, spirit);
    }

    private static void strike(VoxelModel m, Style style, double t, String spirit) {
        double hit = Math.sin(Math.min(1, t * 1.25) * Math.PI), wind = t < .3 ? t / .3 : 1 - (t - .3) / .7;
        switch (style) {
            case PUNCH -> {                                       // a flurry: right, left, right
                double beat = t * 3 % 1, out = Math.sin(beat * Math.PI);
                boolean right = (int) (t * 3) % 2 == 0;
                m.turn(right ? "right_arm" : "left_arm", -1.75 * out - .25, right ? -.3 * out : .3 * out, 0);
                m.turn(right ? "left_arm" : "right_arm", -.9, 0, 0);
                m.turn("body", 0, (right ? -.35 : .35) * out, 0);
                m.turn("left_leg", -.5 * hit, 0, 0);
                m.turn("right_leg", .45 * hit, 0, 0);
            }
            case CHOP -> {
                double arm = t < .35 ? -2.9 * (t / .35) : -2.9 + 2.4 * Math.min(1, (t - .35) / .25);
                m.turn("right_arm", arm, 0, 0);
                m.turn("left_arm", arm * .8, .35, 0);
                m.turn("body", t > .4 ? .3 * hit : -.15, 0, 0);
            }
            case KICK -> {
                m.turn("right_leg", -1.9 * hit, 0, 0);
                m.turn("body", -.25 * hit, 0, 0);
                m.turn("right_arm", .6 * hit, 0, .5 * hit);
                m.turn("left_arm", -.8 * hit, 0, -.5 * hit);
            }
            case CUT -> {
                double snip = Math.sin(t * Math.PI * 6);
                m.turn("right_arm", -1.4 * hit, -.4 * snip, 0);
                m.turn("left_arm", -1.4 * hit, .4 * snip, 0);
                m.turn("body", .15 * hit, .25 * snip, 0);
            }
            case BOW -> {
                m.turn("left_arm", -1.57 * Math.min(1, wind * 2), -.1, 0);
                m.turn("right_arm", -1.5 * Math.min(1, wind * 2), -.5 + .5 * wind, 0);
                m.turn("body", 0, .4 * wind, 0);
                m.turn("head", 0, -.4 * wind, 0);
            }
            case TAIL -> {                                        // Antares: he leans in and the tail fires over his head
                m.turn("body", .35 * hit, 0, 0);
                m.turn("tail1", .25 * hit, 0, 0);
                m.turn("right_arm", -.7 * hit, 0, .7 * hit);
                m.turn("left_arm", -.7 * hit, 0, -.7 * hit);
            }
            case RAISE -> {
                m.turn("right_arm", -2.2 * hit, 0, .3 * hit);
                m.turn("left_arm", spirit.equals("aquarius") ? -.6 * hit : -2.2 * hit, 0, -.3 * hit);
                m.turn("body", -.1 * hit, 0, 0);
            }
            case BITE -> {
                m.turn("head", .35 * hit, 0, 0);
                m.turn("jaw", .5 * hit, 0, 0);
                m.move("body", 0, 0, -6 * hit);
                for (int i = 1; i < 5; i++) if (!spirit.equals("draco") && !spirit.equals("lacerta")) m.turn("tail" + i, .16 * hit, 0, 0);
                for (int h = 0; h < 3; h++) m.turn("tail" + h + "1", .6 * Math.max(0, Math.sin((t * 1.4 - h * .2) * Math.PI)), 0, 0);
            }
            case PECK -> {
                m.turn("body", .5 * hit, 0, 0);
                m.move("body", 0, -4 * hit, -9 * hit);
                m.turn("head", -.3 * hit, 0, 0);
            }
            case CHARGE -> {
                m.move("body", 0, -2 * hit, -10 * hit);
                m.turn("body", -.12 * hit, 0, spirit.equals("sagitta") ? t * Math.PI * 4 : 0);
                m.move("gemi", 3 * hit, 0, -9 * hit);
                m.move("mini", -3 * hit, 0, -9 * hit);
            }
            case FLOP -> {
                m.turn("right_arm", -2.6 * hit, 0, 0);
                m.turn("left_arm", -2.6 * hit, 0, 0);
                m.move("body", 0, -3 * Math.abs(Math.sin(t * Math.PI * 2)), 0);
            }
            case CAST -> {
                m.turn("right_arm", -1.6 * hit, -.25 * hit, 0);
                m.turn("left_arm", -1.6 * hit, .25 * hit, 0);
                m.turn("head", -.08 * hit, 0, 0);
            }
        }
    }
}
