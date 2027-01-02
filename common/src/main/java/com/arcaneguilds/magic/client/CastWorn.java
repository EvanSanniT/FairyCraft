package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Evan (Dec 24): magic should come from the mage, as in the show. While a spell is cast its element wraps the casting
 * arms (burning fists, water sleeves, rock gauntlets, rimed hands), and spells that turn the mage into the element or
 * dress them in it (Water Body, Lightning Body, Storm Mail) change the whole body. Models: {@code tools/art/voxel/cast_body.py}.
 */
public final class CastWorn {
    private CastWorn() {}

    /** The arms each magic gives its caster. */
    private static final Map<String, String> ARMS = Map.ofEntries(
            Map.entry("fire", "fire"), Map.entry("water", "water"), Map.entry("earth", "earth"), Map.entry("ice_make", "ice_make"),
            Map.entry("wind", "wind"), Map.entry("lightning", "lightning"), Map.entry("poison_dragon_slayer", "poison"),
            Map.entry("iron_dragon_slayer", "iron"), Map.entry("ice_devil_slayer", "ice_devil"), Map.entry("arc_of_time", "arc_of_time"),
            Map.entry("arc_of_embodiment", "arc_of_embodiment"), Map.entry("memory_make", "memory_make"), Map.entry("crash", "crash"),
            Map.entry("heavenly_body", "heavenly_body"), Map.entry("high_speed", "high_speed"), Map.entry("script_magic", "script_magic"),
            Map.entry("sensory_link", "sensory_link"), Map.entry("solid_script", "solid_script"), Map.entry("teleport", "teleport"),
            Map.entry("seith_magic", "seith_magic"), Map.entry("card_magic", "card_magic"), Map.entry("gravity_sword", "gravity_sword"),
            Map.entry("edolas_staves", "edolas_staves"), Map.entry("guns_magic", "guns_magic"));

    private record Body(String model, int ticks) {}

    /** Spells that change the whole body: for a moment (ticks), or for as long as their aura lasts (0). */
    private static final Map<String, Body> BODIES = Map.ofEntries(
            Map.entry("water_body", new Body("water_body", 18)), Map.entry("water_slip", new Body("water_body", 14)),
            Map.entry("sierra", new Body("water_body", 16)), Map.entry("water_ray", new Body("water_body", 14)),
            Map.entry("lightning_body", new Body("lightning_body", 16)), Map.entry("volt_blink", new Body("lightning_body", 10)),
            Map.entry("pool_b_forked_flash", new Body("lightning_body", 12)), Map.entry("spark_lance", new Body("lightning_body", 10)),
            Map.entry("pool_b_conductor_line", new Body("lightning_body", 12)),
            Map.entry("pool_b_thunderhead_mantle", new Body("thunder_mantle", 40)),
            Map.entry("storm_mail", new Body("storm_mail", 0)), Map.entry("tailwind_veil", new Body("wind_veil", 0)),
            Map.entry("pool_b_water_mantle", new Body("water_mantle", 0)),
            Map.entry("pool_p8_ice_make_hedgehog", new Body("ice_hedgehog", 0)),
            // Rogue melts into his own shadow, Laxus travels as lightning, Sting as light, Gajeel's skin turns to steel.
            Map.entry("shadow_sink", new Body("shadow_body", 16)), Map.entry("shadow_slip", new Body("shadow_body", 14)),
            Map.entry("shadow_step", new Body("shadow_body", 12)), Map.entry("waxwing_flash", new Body("shadow_body", 12)),
            Map.entry("shadow_dragons_umbra_dive", new Body("shadow_body", 16)),
            Map.entry("item_shadow_dragon_slayer_eclipse_step", new Body("shadow_body", 14)),
            Map.entry("item_shadow_dragon_slayer_fade_step", new Body("shadow_body", 14)),
            Map.entry("pool_b_shadow_dragons_veiled_strike", new Body("shadow_body", 12)),
            Map.entry("pool_b_shadow_dragons_double_silhouette", new Body("shadow_body", 12)),
            Map.entry("pool_b_shadow_dragons_blackout_mantle", new Body("shadow_body", 24)),
            Map.entry("thunder_flicker", new Body("lightning_body", 12)), Map.entry("tempest_arc", new Body("lightning_body", 12)),
            Map.entry("pool_b_lightning_dragons_arc_step", new Body("lightning_body", 12)),
            Map.entry("gleam_step", new Body("light_body", 12)), Map.entry("white_beam_shift", new Body("light_body", 12)),
            Map.entry("pool_b_white_dragons_gleam_step", new Body("light_body", 12)),
            Map.entry("item_white_dragon_slayer_white_afterimage", new Body("light_body", 12)),
            Map.entry("white_dragons_dawn_dive", new Body("light_body", 14)),
            // Jellal's Meteor, Jet's afterimage, and Doranbolt half way down a Direct Line.
            Map.entry("meteor", new Body("meteor_body", 0)), Map.entry("starlight_skim", new Body("meteor_body", 14)),
            Map.entry("comet_veil", new Body("meteor_body", 14)),
            Map.entry("quickstep", new Body("after_image", 8)), Map.entry("mirage_blitz", new Body("after_image", 12)),
            Map.entry("pool_b_high_speed_vanishing_lap", new Body("after_image", 10)),
            Map.entry("item_high_speed_relay_feint", new Body("after_image", 8)),
            Map.entry("high_speed_cross_dash", new Body("after_image", 8)), Map.entry("high_speed_rush", new Body("after_image", 8)),
            Map.entry("item_high_speed_photo_finish", new Body("after_image", 10)),
            Map.entry("direct_line", new Body("path_body", 9)), Map.entry("direct_line_ambush", new Body("path_body", 9)),
            Map.entry("direct_line_blink_strike", new Body("path_body", 9)), Map.entry("direct_line_drop", new Body("path_body", 9)),
            Map.entry("direct_line_escape", new Body("path_body", 9)), Map.entry("direct_line_recall", new Body("path_body", 9)),
            Map.entry("direct_line_swap", new Body("path_body", 9)), Map.entry("item_teleport_marker_step", new Body("path_body", 9)),
            Map.entry("item_teleport_short_detour", new Body("path_body", 9)), Map.entry("item_teleport_waystone_recall", new Body("path_body", 9)),
            Map.entry("item_teleport_waystone_flank", new Body("path_body", 9)), Map.entry("phase_step", new Body("path_body", 9)),
            Map.entry("spatial_swap", new Body("path_body", 9)), Map.entry("pool_b_direct_line_blink", new Body("path_body", 9)),
            Map.entry("pool_b_direct_line_false_exit", new Body("path_body", 9)), Map.entry("pool_b_direct_line_far_side", new Body("path_body", 9)),
            Map.entry("pool_b_direct_line_intercept", new Body("path_body", 9)), Map.entry("pool_b_direct_line_jump_cut", new Body("path_body", 9)),
            Map.entry("second_skip", new Body("after_image", 10)), Map.entry("temporal_slip", new Body("after_image", 10)),
            Map.entry("iron_dragons_scales", new Body("iron_scales", 0)),
            Map.entry("pool_b_iron_dragons_ironclad_guard", new Body("iron_scales", 0)),
            Map.entry("item_iron_dragon_slayer_rivet_guard", new Body("iron_scales", 0)));

    private record Flash(Body body, MoveDef move, long until) {}

    private static final Map<Integer, Flash> FLASHES = new HashMap<>();

    /** Whether this aura is worn on the body, so that nothing needs to stand round it. */
    static boolean dresses(String move) {
        var body = BODIES.get(slug(move));
        return body != null && body.ticks == 0;
    }

    static java.util.Set<String> spells() { return BODIES.keySet(); }

    /** A spell left {@code owner}'s hands {@code aged} ticks ago. */
    static void cast(int owner, MoveDef m, long now) {
        var body = BODIES.get(slug(m.id()));
        if (body != null && body.ticks > 0) FLASHES.put(owner, new Flash(body, m, now + body.ticks));
    }

    static void clear() { FLASHES.clear(); }

    private static String slug(String id) { return id.substring(id.indexOf(':') + 1); }

    private static Flash body(int id) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        var f = FLASHES.get(id);
        if (f != null) {
            long left = f.until - level.getGameTime();
            if (left > 0 && left <= f.body.ticks) return f;
            FLASHES.remove(id);
        }
        var aura = LedgerEffects.aura(id);
        var body = aura == null ? null : BODIES.get(slug(aura.id()));
        return body == null || body.ticks > 0 ? null : new Flash(body, aura, Long.MAX_VALUE);
    }

    private static VoxelModel model(String name) { return VoxelModel.get("cast", name); }

    /** True while the element stands in for the mage's whole body. */
    static boolean replaces(int id) {
        var f = body(id);
        if (f == null) return false;
        var m = model(f.body.model);
        return m != null && m.flags.contains("body");
    }

    /** Draws what the mage's body wears. Returns true when it stood in for the body. */
    static boolean render(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity e, PlayerModel<?> parent, float partial) {
        double age = e.tickCount + partial;
        var f = body(e.getId());
        boolean whole = false;
        if (f != null) {
            var m = model(f.body.model);
            if (m != null) {
                whole = m.flags.contains("body");
                m.reset();
                for (String bone : new String[] {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) follow(m, bone, parent);
                stir(m, age);
                draw(m, stack, buffers, light, e, f.move, 1, m.roots);
                if (whole && SlayerLimbs.slayer(f.move) && PlayerFormLayer.inWorld()) SlayerLimbs.captureAll(stack, e, parent, f.move, .8);
            }
        }
        if (whole) return true;
        double w = CastFx.weight(e.getId(), partial);
        var move = CastFx.casting(e.getId());
        double burning = CastFx.kindled(e.getId(), partial);
        if (burning > w || move == null) {
            w = burning;
            move = CastFx.kindling(e.getId());
        }
        if (w <= .02 || move == null) return false;
        boolean fists = burnsOn(move);
        if (fists && PlayerFormLayer.inWorld()) SlayerLimbs.captureFists(stack, e, parent, move, w, w > burning);
        else if (SlayerLimbs.slayer(move) && PlayerFormLayer.inWorld())
            SlayerLimbs.capture(stack, e, parent, move, w, CastFx.bothHands(e.getId()), e.getMainArm() == HumanoidArm.LEFT);
        String arms = ARMS.get(slug(move.school()));
        var m = arms == null ? null : model(arms);
        if (m == null) return false;
        m.reset();
        stir(m, age);
        boolean left = e.getMainArm() == HumanoidArm.LEFT, both = fists || CastFx.bothHands(e.getId());
        for (String bone : new String[] {"right_arm", "left_arm"}) {
            follow(m, bone, parent);
            var b = m.bones.get(bone);
            b.visible = both || bone.startsWith(left ? "left" : "right");
            swell(b.part, w);
        }
        for (String bone : new String[] {"head", "body", "right_leg", "left_leg"}) follow(m, bone, parent);
        draw(m, stack, buffers, light, e, move, w, m.roots);
        return false;
    }

    /** The same arm in the mage's own view, over the drawn hand. */
    static void firstPersonArm(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity player, ModelPart drawnArm, boolean left) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        double w = CastFx.weight(player.getId(), partial);
        var move = CastFx.casting(player.getId());
        double burning = CastFx.kindled(player.getId(), partial);
        if (burning > w || move == null) {
            w = burning;
            move = CastFx.kindling(player.getId());
        }
        // A Dragon Slayer's form keeps the hands burning, in both of its elements if it has two.
        var form = LedgerEffects.powerUpAttachment(player.getId());
        if (form != null && w < .6 && com.arcaneguilds.magic.client.fx.DragonForms.is(form.preset)) {
            SlayerLimbs.formHand(stack, drawnArm, form, player.tickCount + partial, left, light);
            return;
        }
        if (w <= .02 || move == null) return;
        if (SlayerLimbs.slayer(move)) SlayerLimbs.firstPerson(stack, drawnArm, move, w, player.tickCount + partial, left, light);
        String arms = ARMS.get(slug(move.school()));
        var m = arms == null ? null : model(arms);
        if (m == null) return;
        m.reset();
        stir(m, player.tickCount + partial);
        var b = m.bones.get(left ? "left_arm" : "right_arm");
        b.part.copyFrom(drawnArm);
        swell(b.part, w);
        draw(m, stack, buffers, light, player, move, w, java.util.List.of(b));
    }

    /** Evan (Jan 1 and 2): a Slayer's fists burn, spark or freeze whatever they cast, and stay so for a while after. */
    private static boolean burnsOn(MoveDef move) {
        return SlayerLimbs.slayer(move);
    }

    private static void swell(ModelPart part, double w) {
        part.xScale = part.zScale = (float) (.75 + .25 * w);
    }

    private static void draw(VoxelModel m, PoseStack stack, MultiBufferSource buffers, int light, LivingEntity e, MoveDef move,
                             double w, Iterable<VoxelModel.Bone> bones) {
        float alpha = (float) ((m.flags.contains("clear") ? .82 : 1) * Math.min(1, w * 1.6));
        int rgb = m.flags.contains("tint") ? Materials.lighten(MagicFx.tint(move, e.tickCount, e.getId()), .12f) & 0xFFFFFF : 0xFFFFFF;
        int argb = (int) (alpha * 255) << 24 | rgb;
        var out = buffers.getBuffer(m.type(alpha));
        for (var b : bones) b.draw(stack, out, light, overlay(e), argb, true);
    }

    private static int overlay(LivingEntity e) {
        return e.hurtTime > 0 ? LivingEntityRenderer.getOverlayCoords(e, 0) : OverlayTexture.NO_OVERLAY;
    }

    private static void follow(VoxelModel m, String bone, PlayerModel<?> p) {
        var b = m.bones.get(bone);
        if (b != null) b.part.copyFrom(switch (bone) {
            case "head" -> p.head;
            case "body" -> p.body;
            case "right_arm" -> p.rightArm;
            case "left_arm" -> p.leftArm;
            case "right_leg" -> p.rightLeg;
            default -> p.leftLeg;
        });
    }

    /** Hoops spin, flames and bolts jump, cloaks and locks sway. */
    static void stir(VoxelModel m, double age) {
        int i = 0;
        for (var b : m.bones.values()) {
            if (!b.own) continue;
            if (b.name.startsWith("spin_")) {
                b.part.yRot += (float) (age * (i % 2 == 0 ? .42 : -.34) + i);
                i++;
            } else if (b.name.startsWith("flick_")) {
                double n = Math.sin(age * 1.7 + i * 2.3) + Math.sin(age * 2.9 + i * 1.1);
                b.part.yScale = (float) (1 + .16 * n);
                b.part.yRot += (float) (.12 * Math.sin(age * .9 + i));
                if (b.name.endsWith("hot") && (int) (age * .7 + i * 1.7) % 4 == 0) b.visible = false;
                i++;
            } else if (b.name.startsWith("drift_")) {
                b.part.xRot += (float) (.07 * Math.sin(age * .13 + i));
                b.part.zRot += (float) (.05 * Math.sin(age * .1 + i * 1.7));
                i++;
            }
        }
    }
}
