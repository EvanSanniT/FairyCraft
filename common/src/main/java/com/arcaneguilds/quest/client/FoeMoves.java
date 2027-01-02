package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.WildBeast;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.Map;

/** How the monsters in {@link FoeMeshes} move. Every part is at rest when this is called; what is shown may have changed since. */
final class FoeMoves {
    private FoeMoves() {}

    static void pose(WildBeast.Kind kind, WildBeast e, Map<String, ModelPart> p, ModelPart root, float age, float pace, float step, float hit) {
        int mode = e.mode();
        boolean gather = mode == WildBeast.GATHER, strike = mode == WildBeast.STRIKE, hidden = mode == WildBeast.HIDDEN, spent = mode == WildBeast.SPENT;
        float breath = Mth.sin(age * .08f);
        root.y = 0;
        switch (kind) {
            case POWDER_IMP -> {
                arms(p, pace, step, hit, breath);
                if (gather) {                                               // squats, and the keg shakes
                    root.y = 3;
                    p.get("leg_l").xRot = p.get("leg_r").xRot = -1.1f;
                    p.get("arm_l").xRot = p.get("arm_r").xRot = -2.5f;
                    p.get("keg").zRot += Mth.sin(age * 2.2f) * .1f;
                } else if (spent) {
                    p.get("head").xRot += .5f + breath * .05f;
                    p.get("arm_l").xRot = p.get("arm_r").xRot = .2f;
                }
            }
            case HOLLOW_MAIL -> {
                var shield = p.get("arm_l");
                var sword = p.get("arm_r");
                shield.xRot = -.55f + breath * .02f;                        // always held before it
                shield.yRot = .35f;
                sword.xRot = Mth.cos(pace) * step * .5f - hit * 2;
                if (gather) {
                    sword.xRot = -2.9f;
                    p.get("body").xRot -= .12f;
                } else if (spent) {
                    sword.xRot = -.35f + Mth.sin(age * 1.4f) * .05f;        // tugs at the blade
                    p.get("body").xRot += .3f;
                    p.get("head").xRot += .3f;
                    shield.xRot = .5f;
                    shield.yRot = -.5f;
                }
            }
            case BONE_PIPER -> {
                p.get("n0").visible = p.get("n1").visible = gather;
                p.get("n0").y += Mth.sin(age * .2f) * 2;
                p.get("n1").y += Mth.sin(age * .2f + 2) * 2;
                p.get("body/cape").xRot += .08f + step * .4f + breath * .03f;
                float sway = gather ? Mth.sin(age * .25f) * .08f : 0;
                p.get("head").zRot += sway;
                p.get("pipe").zRot += sway;
                if (spent) {                                                // lets the pipe sink
                    p.get("pipe").xRot += .5f;
                    p.get("pipe").y += 2;
                    p.get("head").xRot -= .2f;
                }
                p.get("arm_r").xRot -= hit * 1.2f;
            }
            case LANTERN_LURKER -> {
                var top = p.get("top");
                float open = gather ? .55f : strike ? -.25f : spent ? .3f : breath * .04f + hit * -.3f;
                top.xRot -= open;
                p.get("jaw").xRot += Math.max(0, open) * .4f;
                p.get("top/lure").xRot += Mth.sin(age * .07f) * .12f;
                p.get("top/lure/lure2").zRot += Mth.sin(age * .09f) * .15f;
                p.get("top/lure/lure2/lamp").zRot -= Mth.sin(age * .09f) * .2f;
                if (hidden) root.y = 17;                                    // only the lantern looks out
                p.get("leg_l").xRot += Mth.cos(pace) * step * .3f;
                if (spent) root.zRot = Mth.sin(age * .3f) * .06f;
                else root.zRot = 0;
            }
            case PRISM_SPINNER -> {
                for (int i = 0; i < 4; i++) {
                    float a = pace * 1.4f + i * 1.6f;
                    p.get("leg" + i + "_l").yRot += Mth.cos(a) * step * .4f;
                    p.get("leg" + i + "_r").yRot += Mth.cos(a) * step * .4f;
                    p.get("leg" + i + "_l").zRot -= Math.max(0, Mth.sin(a)) * step * .3f;
                    p.get("leg" + i + "_r").zRot += Math.max(0, -Mth.sin(a)) * step * .3f;
                }
                for (int i = 0; i < 5; i++) {
                    var f = p.get("rear/f" + i);
                    f.visible = !spent;                                     // broken for good
                    f.zRot *= gather ? 1.25f : strike ? .6f : 1 + breath * .05f;
                }
                if (gather) p.get("rear").xRot -= .5f;
                p.get("body/palp_l").xRot -= hit * .8f;
                p.get("body/palp_r").xRot -= hit * .8f;
            }
            case RUNE_SENTRY -> {
                float bob = Mth.sin(age * .06f);
                p.get("core").y += bob;
                p.get("ring").yRot = age * .04f;
                float far = gather ? 1.45f : strike ? 1.6f : 1, turn = gather || strike ? 0 : age * .03f;
                for (int i = 0; i < 4; i++) {
                    var t = p.get("tab" + i);
                    float x = t.x, z = t.z;
                    t.x = (x * Mth.cos(turn) - z * Mth.sin(turn)) * far;
                    t.z = (x * Mth.sin(turn) + z * Mth.cos(turn)) * far;
                    t.yRot -= turn;
                    t.y += Mth.sin(age * .08f + i * 1.5f) * 1.2f - (gather ? 3 : 0);
                }
            }
            case CINDER_WRAITH -> {
                for (int i = 0; i < 6; i++) {
                    var c = p.get("coal" + i);
                    c.visible = i < e.amount();
                    float x = c.x, z = c.z, turn = age * .06f;
                    c.x = x * Mth.cos(turn) - z * Mth.sin(turn);
                    c.z = x * Mth.sin(turn) + z * Mth.cos(turn);
                    c.y += Mth.sin(age * .1f + i) * 1.5f;
                    c.xRot += age * .05f;
                }
                p.get("cloak").xRot += .1f + Mth.sin(age * .12f) * .1f;
                p.get("arm_l").xRot = gather ? -1.9f : spent ? .3f : -.5f + breath * .1f;
                p.get("arm_r").xRot = gather ? -1.9f : spent ? .3f : -.5f - breath * .1f;
                if (spent) p.get("cage").xRot += .35f;
            }
            case FROST_MOTH -> {
                float beat = Mth.sin(age * (gather || strike ? 1 : .6f));
                for (int s = 1; s >= -1; s -= 2) {
                    String side = s > 0 ? "_l" : "_r";
                    p.get("wing" + side).zRot += beat * .7f * s;
                    p.get("wing2" + side).zRot += Mth.sin(age * .6f - .7f) * .5f * s;
                    p.get("head/feel" + side).xRot += breath * .1f;
                }
                root.y = -beat;
                for (int i = 0; i < 5; i++) {
                    var ice = p.get("ice" + i);
                    ice.visible = gather || strike;
                    ice.y += (age * .4f + i * 2.3f) % 8 - 3;
                    ice.yRot += age * .1f;
                }
            }
            case DUST_DJINN -> {
                for (int i = 0; i < 7; i++) {
                    var w = p.get("w" + i);
                    w.yRot += age * (.12f + i * .015f);                     // the whirl it stands on
                    w.x += Mth.sin(age * .1f + i * .7f) * .5f;
                }
                for (int i = 0; i < 4; i++) p.get("g" + i).y += Mth.sin(age * .12f + i * 1.7f) * 1.5f;
                arms(p, pace, step, hit, breath);
                if (gather) p.get("arm_l").xRot = p.get("arm_r").xRot = -2.7f;
                if (strike) p.get("arm_l").xRot = p.get("arm_r").xRot = -.7f;
                root.y = hidden ? 60 : 0;
            }
            case BRAMBLE_STAG -> {
                float s = Mth.cos(pace) * step * .8f;
                p.get("fore_l").xRot += s;
                p.get("hind_r").xRot += s;
                p.get("fore_r").xRot -= s;
                p.get("hind_l").xRot -= s;
                if (gather) {                                               // antlers down, one hoof scraping
                    p.get("head").xRot += .6f;
                    p.get("neck").xRot += .25f;
                    p.get("fore_r").xRot = Mth.sin(age * .8f) * .7f;
                } else if (strike) {
                    p.get("head").xRot += .7f;
                    p.get("neck").xRot += .3f;
                } else if (spent) {
                    p.get("head").xRot += .4f;
                    p.get("head").zRot = Mth.sin(age * .25f) * .2f;
                } else p.get("head").xRot -= hit * .5f;
            }
            case MANA_LEECH -> {
                String at = "s0";
                for (int i = 0; i < 5; i++) {
                    p.get(at).yRot += Mth.sin(age * .25f - i * .8f) * .12f * (1 + step);
                    at += "/s" + (i + 1);
                }
                if (gather) p.get("s0/s1/s2").xRot -= .5f;                  // draws itself up
                float fat = 1 + e.amount() * .09f + (strike ? Mth.sin(age * .8f) * .05f : 0);
                p.get("s0/s1").xScale = p.get("s0/s1").yScale = fat;
                p.get("fin_l").zRot += Mth.sin(age * .3f) * .2f;
                p.get("fin_r").zRot -= Mth.sin(age * .3f) * .2f;
                p.get("tail").yRot += Mth.sin(age * .25f + 1) * .25f;
            }
            case VEIL_STRIDER -> {
                arms(p, pace, step, hit, breath);
                p.get("body/cape").xRot += step * .35f + breath * .04f;
                for (int i = 0; i < 4; i++) {
                    var v = p.get("v" + i);
                    v.visible = !spent;
                    v.y += Mth.sin(age * .1f + i * 1.6f) * 1.4f;
                    v.yRot += age * (gather ? .35f : .05f);
                }
                if (gather) {
                    p.get("arm_l").xRot = p.get("arm_r").xRot = -1.3f;
                    p.get("arm_l").zRot = -.5f;
                    p.get("arm_r").zRot = .5f;
                } else if (strike) p.get("arm_l").xRot = p.get("arm_r").xRot = -2;
                else if (spent) p.get("head").xRot += .4f;
            }
            default -> {}
        }
    }

    private static void arms(Map<String, ModelPart> p, float pace, float step, float hit, float breath) {
        p.get("arm_l").xRot += -Mth.cos(pace) * step * .7f + breath * .04f - hit * 1.4f;
        p.get("arm_r").xRot += Mth.cos(pace) * step * .7f - breath * .04f - hit * 1.9f;
        p.get("arm_l").zRot -= .06f;
        p.get("arm_r").zRot += .06f;
    }
}
