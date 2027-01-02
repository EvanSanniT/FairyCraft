package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.WildBeast;
import com.arcaneguilds.quest.WildMobs;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Draws the beasts of the wilds on the models in {@link BeastMeshes}. Their size comes from Minecraft's scale attribute. */
final class BeastRenderers {
    private BeastRenderers() {}

    static void register() {
        for (var kind : WildBeast.Kind.values())
            EntityRendererRegistry.register(WildMobs.BEASTS.get(kind), ctx -> new MobRenderer<WildBeast, Model>(ctx, new Model(kind, mesh(kind).bakeRoot()), kind.width * .55f) {
                @Override
                public ResourceLocation getTextureLocation(WildBeast e) {
                    return WildRenderers.tex(kind.id() + "_" + e.coat());
                }
            });
    }

    private static LayerDefinition mesh(WildBeast.Kind kind) {
        return switch (kind) {
            case GOBLIN -> BeastMeshes.goblin();
            case LIZARDMAN -> BeastMeshes.lizardman();
            case WERETIGER -> BeastMeshes.weretiger();
            case SAND_BEAST -> BeastMeshes.sand_beast();
            case ROLLIDILLO -> BeastMeshes.rollidillo();
            case DOSCADON -> BeastMeshes.doscadon();
            case GOLEM -> BeastMeshes.golem();
            case HARPY -> BeastMeshes.harpy();
            case SEA_SERPENT -> BeastMeshes.sea_serpent();
            case WYVERN -> BeastMeshes.wyvern();
            case DIRE_WOLF -> BeastMeshes.dire_wolf();
            case GIANT_SCORPION -> BeastMeshes.giant_scorpion();
            case HORNED_TOAD -> BeastMeshes.horned_toad();
            case REEF_CRAB -> BeastMeshes.reef_crab();
            case MANDRAGORA -> BeastMeshes.mandragora();
            case IRON_BOAR -> BeastMeshes.iron_boar();
            case CRYSTAL_BEETLE -> BeastMeshes.crystal_beetle();
            case OGRE -> BeastMeshes.ogre();
            case POWDER_IMP -> FoeMeshes.powder_imp();
            case HOLLOW_MAIL -> FoeMeshes.hollow_mail();
            case BONE_PIPER -> FoeMeshes.bone_piper();
            case LANTERN_LURKER -> FoeMeshes.lantern_lurker();
            case PRISM_SPINNER -> FoeMeshes.prism_spinner();
            case RUNE_SENTRY -> FoeMeshes.rune_sentry();
            case CINDER_WRAITH -> FoeMeshes.cinder_wraith();
            case FROST_MOTH -> FoeMeshes.frost_moth();
            case DUST_DJINN -> FoeMeshes.dust_djinn();
            case BRAMBLE_STAG -> FoeMeshes.bramble_stag();
            case MANA_LEECH -> FoeMeshes.mana_leech();
            case VEIL_STRIDER -> FoeMeshes.veil_strider();
        };
    }

    /** Moves every kind; the parts carry the same names in each mesh. */
    private static final class Model extends HierarchicalModel<WildBeast> {
        private final WildBeast.Kind kind;
        private final ModelPart root;
        private final Map<String, ModelPart> parts = new HashMap<>();

        Model(WildBeast.Kind kind, ModelPart root) {
            this.kind = kind;
            this.root = root;
            for (var path : new String[]{"head", "body", "neck", "neck/head", "neck/head/jaw", "head/jaw", "head/horns", "head/visor", "head/croc", "head/sprout", "head/crown", "body/spikes", "body/moss", "body/gems", "body/tail", "body/tail/tail2",
                    "body/tail/tail2/tail3", "body/coil", "body/coil/tail", "body/coil/tail/tail2", "body/coil/tail/tail2/tail3", "body/fin_l", "body/fin_r", "body/arm_l", "body/arm_r", "ball", "arm_l", "arm_r", "leg_l", "leg_r", "fore_l", "fore_r", "hind_l", "hind_r", "wing_l", "wing_r", "wing_l/wing2", "wing_r/wing2", "arm_l/wing2", "arm_r/wing2",
                    "leg1_l", "leg1_r", "leg2_l", "leg2_r", "leg3_l", "leg3_r", "leg4_l", "leg4_r", "arm_l/pinch_l", "arm_r/pinch_r", "head/petals", "body/frond_l", "body/frond_r", "body/tail/tail2/tail3/sting",
                    "keg", "arm_l/shield", "arm_r/sword", "pipe", "n0", "n1", "body/cape", "jaw", "top", "top/lure", "top/lure/lure2", "top/lure/lure2/lamp", "rear", "rear/f0", "rear/f1", "rear/f2", "rear/f3", "rear/f4", "body/palp_l", "body/palp_r",
                    "leg0_l", "leg0_r", "core", "ring", "tab0", "tab1", "tab2", "tab3", "cage", "cloak", "coal0", "coal1", "coal2", "coal3", "coal4", "coal5", "wing2_l", "wing2_r", "ice0", "ice1", "ice2", "ice3", "ice4", "head/feel_l", "head/feel_r",
                    "w0", "w1", "w2", "w3", "w4", "w5", "w6", "g0", "g1", "g2", "g3", "s0", "s0/s1", "s0/s1/s2", "s0/s1/s2/s3", "s0/s1/s2/s3/s4", "fin_l", "fin_r", "tail", "v0", "v1", "v2", "v3", "body/mantle"}) {
                var p = root;
                for (var name : path.split("/")) p = p != null && p.hasChild(name) ? p.getChild(name) : null;
                if (p != null) parts.put(path, p);
            }
        }

        @Override
        public ModelPart root() {
            return root;
        }

        private ModelPart part(String name) {
            return parts.get(name);
        }

        private void show(String name, boolean shown) {
            var p = part(name);
            if (p != null) p.visible = shown;
        }

        @Override
        public void setupAnim(WildBeast e, float swing, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = Math.min(1, amount), hit = Mth.sin(attackTime * Mth.PI), breath = Mth.sin(age * .08f), pace = swing * (kind.width > 1.3f ? .5f : .7f);
            boolean gather = e.mode() == WildBeast.GATHER, strike = e.mode() == WildBeast.STRIKE;
            var head = parts.getOrDefault("neck/head", part("head"));
            if (head != null) {
                head.yRot += yaw * Mth.DEG_TO_RAD * .8f;
                head.xRot += pitch * Mth.DEG_TO_RAD * .8f;
            }
            var tail = part("body/tail");
            if (tail != null) {
                tail.yRot += Mth.sin(age * .1f) * .18f + Mth.sin(pace) * .2f * step;
                if (part("body/tail/tail2") != null) part("body/tail/tail2").yRot += Mth.sin(age * .1f - .8f) * .22f;
                if (part("body/tail/tail2/tail3") != null) part("body/tail/tail2/tail3").yRot += Mth.sin(age * .1f - 1.6f) * .25f;
            }
            if (part("leg_l") != null) {
                part("leg_l").xRot += Mth.cos(pace) * step * .9f;
                part("leg_r").xRot -= Mth.cos(pace) * step * .9f;
            }
            show("head/horns", e.coat().equals("horned"));
            show("head/visor", e.coat().equals("spiked"));
            show("body/spikes", e.coat().equals("spiked"));
            show("head/croc", e.coat().equals("crocodile"));
            boolean mossy = e.coat().equals("stone");
            show("head/sprout", mossy);
            show("body/moss", mossy);
            show("head/crown", !mossy);
            show("body/gems", !mossy);
            for (int i = 1; i <= 4; i++) if (part("leg4_l") != null) {      // they scuttle
                float s = Mth.cos(pace * 1.4f + i * 1.6f) * step * .45f, up = Math.max(0, Mth.sin(pace * 1.4f + i * 1.6f)) * step * .35f;
                part("leg" + i + "_l").yRot += s;
                part("leg" + i + "_r").yRot += s;
                part("leg" + i + "_l").zRot -= up;
                part("leg" + i + "_r").zRot += Math.max(0, -Mth.sin(pace * 1.4f + i * 1.6f)) * step * .35f;
            }
            switch (kind) {
                case ROLLIDILLO -> {
                    show("ball", strike);
                    for (var p : new String[]{"head", "body", "fore_l", "fore_r", "hind_l", "hind_r"}) show(p, !strike);
                    part("ball").xRot = age * .9f;
                    float s = Mth.cos(pace) * step * .8f;
                    part("fore_l").xRot = part("hind_r").xRot = s;
                    part("fore_r").xRot = part("hind_l").xRot = -s;
                    part("head/jaw").xRot += hit * .6f + breath * .05f;
                    if (gather) {                                           // tucks its head in and shakes
                        part("head").xRot = .8f;
                        part("body").xRot = .15f;
                        part("body").zRot = Mth.sin(age * 1.8f) * .05f;
                    }
                }
                case DIRE_WOLF, IRON_BOAR, HORNED_TOAD -> {
                    float s = Mth.cos(pace) * step * .8f;
                    part("fore_l").xRot += s;
                    part("hind_r").xRot += s;
                    part("fore_r").xRot -= s;
                    part("hind_l").xRot -= s;
                    boolean leaps = kind != WildBeast.Kind.IRON_BOAR && !e.onGround();
                    if (leaps) {
                        part("fore_l").xRot = part("fore_r").xRot = -1.1f;
                        part("hind_l").xRot = part("hind_r").xRot = .9f;
                    }
                    if (part("head/jaw") != null) part("head/jaw").xRot += hit * .7f + (leaps ? .4f : breath * .04f);
                    if (kind == WildBeast.Kind.IRON_BOAR) {
                        head.xRot += gather || strike ? .45f : -hit * .5f;
                        if (gather) part("fore_r").xRot = Mth.sin(age * .8f) * .7f;
                    }
                }
                case GIANT_SCORPION, REEF_CRAB -> {
                    float open = .12f + Math.max(0, breath) * .12f + hit * .5f;
                    part("arm_l/pinch_l").yRot = -open;
                    part("arm_r/pinch_r").yRot = open;
                    part("arm_l").yRot += .15f + breath * .04f - hit * .3f;
                    part("arm_r").yRot -= .15f + breath * .04f - hit * .3f;
                    if (gather) part("arm_l").xRot = part("arm_r").xRot = -1;
                    if (strike) part("arm_l").xRot = part("arm_r").xRot = .35f;
                    if (part("body/tail") != null) {                        // it holds still, then stabs over its back
                        part("body/tail").yRot *= .3f;
                        part("body/tail").xRot += hit * .5f + breath * .03f;
                        part("body/tail/tail2").xRot += hit * .4f;
                    }
                }
                case CRYSTAL_BEETLE -> {
                    if (gather || strike) head.xRot += .5f;
                    if (gather) part("body").zRot = Mth.sin(age * 1.6f) * .05f;
                }
                case MANDRAGORA -> {
                    part("head/petals").yRot = Mth.sin(age * .05f) * .3f;
                    part("head").zRot = Mth.sin(age * .09f) * .06f;
                    part("body/frond_l").zRot += breath * .12f;
                    part("body/frond_r").zRot -= breath * .12f;
                    float s = Mth.cos(pace) * step * .6f;
                    part("arm_l").xRot = gather ? -.2f : strike ? -2.6f : -s - hit * 1.6f;
                    part("arm_r").xRot = gather ? -.2f : strike ? -2.6f : s - hit * 1.6f;
                    if (gather) {                                           // bent down, hands in the ground
                        part("body").xRot = .5f;
                        part("arm_l").y += 5;
                        part("arm_r").y += 5;
                        part("arm_l").z -= 3;
                        part("arm_r").z -= 3;
                    }
                }
                case DOSCADON -> {
                    head.xRot += gather ? -.35f : strike ? .75f : breath * .03f;
                    if (strike || gather) part("neck").xRot += strike ? .5f : -.2f;
                    head.y += strike ? 6 : 0;
                    part("head/jaw").xRot = strike ? .05f : .2f + hit * .5f + (gather ? .4f : 0) + breath * .06f;
                    part("body/arm_l").xRot = part("body/arm_r").xRot = -.2f + breath * .1f;
                    if (gather) part("leg_r").xRot = Mth.sin(age * .7f) * .4f;
                }
                case SEA_SERPENT -> {                                       // a wave runs down its length
                    int i = 0;
                    for (var p : new String[]{"body/coil", "body/coil/tail", "body/coil/tail/tail2", "body/coil/tail/tail2/tail3"}) part(p).yRot = Mth.sin(age * (strike ? .35f : .16f) - ++i * .95f) * .42f;
                    part("body").yRot = Mth.sin(age * (strike ? .35f : .16f)) * .12f;
                    part("body/fin_l").zRot = .3f + Mth.sin(age * .2f) * .25f;
                    part("body/fin_r").zRot = -part("body/fin_l").zRot;
                    part("head/jaw").xRot = strike ? .6f : .15f + breath * .08f;
                }
                case POWDER_IMP, HOLLOW_MAIL, BONE_PIPER, LANTERN_LURKER, PRISM_SPINNER, RUNE_SENTRY, CINDER_WRAITH, FROST_MOTH, DUST_DJINN, BRAMBLE_STAG, MANA_LEECH, VEIL_STRIDER ->
                        FoeMoves.pose(kind, e, parts, root, age, pace, step, hit);
                case HARPY -> wings(e, "arm_l", "arm_r", age, .5f, gather, false);
                case WYVERN -> {
                    wings(e, "wing_l", "wing_r", age, .32f, gather, strike);
                    part("neck").xRot += strike ? .35f : breath * .04f;
                    part("neck/head/jaw").xRot += gather || strike ? .4f : breath * .05f;
                }
                default -> {
                    var l = part("arm_l");
                    var r = part("arm_r");
                    l.xRot = -Mth.cos(pace) * step * .7f - .06f + breath * .03f;
                    r.xRot = Mth.cos(pace) * step * .7f - .06f - breath * .03f - hit * 1.9f;
                    if (kind == WildBeast.Kind.WERETIGER || kind == WildBeast.Kind.GOLEM || kind == WildBeast.Kind.SAND_BEAST) l.xRot -= hit * 1.9f;
                    l.zRot = -.08f - breath * .02f;
                    r.zRot = .08f + breath * .02f;
                    if (kind == WildBeast.Kind.SAND_BEAST && (gather || strike)) {
                        part("body").xRot += .3f;                           // horns down
                        head.xRot = .7f;
                        l.xRot = r.xRot = strike ? .8f : -.4f;
                        if (gather) part("leg_r").xRot = Mth.sin(age * .8f) * .6f;
                    }
                    if ((kind == WildBeast.Kind.GOLEM || kind == WildBeast.Kind.OGRE) && gather) {
                        l.xRot = r.xRot = -2.8f;
                        l.zRot = .2f;
                        r.zRot = -.2f;
                        part("body").xRot -= .2f;
                    }
                    if ((kind == WildBeast.Kind.GOLEM || kind == WildBeast.Kind.OGRE) && strike) {
                        l.xRot = r.xRot = -.9f;
                        part("body").xRot += .35f;
                    }
                    if (kind == WildBeast.Kind.WERETIGER && !e.onGround()) l.xRot = r.xRot = -2;
                }
            }
        }

        /** Beats them in the air, holds them back in a dive, and folds them on the ground. */
        private void wings(WildBeast e, String left, String right, float age, float fast, boolean gather, boolean dive) {
            boolean down = e.onGround();
            float beat = Mth.sin(age * fast * (gather ? 1.6f : 1)), lag = Mth.sin(age * fast * (gather ? 1.6f : 1) - .9f);
            boolean big = kind == WildBeast.Kind.WYVERN;
            float z = down ? big ? -.55f : 1.15f : dive ? .15f : -.15f + beat * .6f, y = down ? big ? -.75f : -.2f : dive ? -.6f : -.1f;
            float z2 = down ? big ? .5f : .15f : dive ? .1f : lag * .45f, y2 = down ? big ? -.9f : 0 : dive ? -.4f : 0;
            for (int s = 1; s >= -1; s -= 2) {
                var w = part(s > 0 ? left : right);
                var tip = part((s > 0 ? left : right) + "/wing2");
                w.zRot = z * s;
                w.yRot = y * s;
                tip.zRot = z2 * s;
                tip.yRot = y2 * s;
            }
            if (!down) {                                                    // legs trail behind
                part("leg_l").xRot = part("leg_r").xRot = dive ? -.5f : .7f + beat * .08f;
                root.y = -beat * 1.2f;
            } else root.y = 0;
        }
    }
}
