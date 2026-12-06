package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.MoveShapes;

import com.arcaneguilds.magic.Move;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Poses;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * L5: what other players see before a spell fires. The caster's arms take the move's cast pose
 * (third person, both loaders), a school-coloured silhouette glows around them while they cast,
 * and the move's name pops up above them as it fires (your own goes to the action bar). Running
 * out of Ethernano makes the seal sputter out with grey smoke and a dull sound. All client side,
 * timed on the fx clock so the hit pause freezes poses too.
 */
public final class CastFx {
    private CastFx() {}

    private static final class State {
        Move move;
        Poses.Pose pose;
        double windup = Double.NaN, release = Double.NaN;
    }

    private record Callout(Move move, double born) {}

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static final Map<Integer, Callout> CALLOUTS = new HashMap<>();
    private static final double CALLOUT_TICKS = 30, CALLOUT_RANGE = 24, AURA_AFTER = 4;
    private static boolean callouts = true;

    static Poses.Pose pose(Move m) {
        return switch (m) {
            case ICE_MAKE_SHIELD -> Poses.Pose.FIST_ON_PALM;
            case WATER_SLICER, YURI_LIGHTNING_MAGIC, TORNADO_SHOT, HOMING_SHOT -> Poses.Pose.PALM_THRUST;
            case PURPLE_RAIN, IRON_ROCK_SPIKES, THUNDERBOLTS_FATE -> Poses.Pose.OVERHEAD;
            case STORM_SHRED, SATAN_SOUL, SOUL_EXTINCTOR -> Poses.Pose.TWO_HAND_CHARGE;
            case HEAVENS_WHEEL_BLUMENBLATT, BEAST_ARM_IRON_BULL -> Poses.Pose.SWORD_SLASH;
        };
    }

    private static Path calloutSetting() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-no-callouts");
    }

    static void init() {
        callouts = !Files.isRegularFile(calloutSetting());
    }

    static void callouts(boolean on) {
        callouts = on;
        try {
            if (on) Files.deleteIfExists(calloutSetting());
            else {
                Files.createDirectories(calloutSetting().getParent());
                Files.writeString(calloutSetting(), "off");
            }
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to save FairyCraft callout setting", e);
        }
        var player = Minecraft.getInstance().player;
        if (player != null)
            player.displayClientMessage(Component.translatable(on ? "arcaneguilds.callouts.on" : "arcaneguilds.callouts.off"), true);
    }

    static void clear() {
        STATES.clear();
        CALLOUTS.clear();
    }

    /** A cast's tell began {@code aged} fx ticks ago. */
    static void tell(int owner, Move m, int aged) {
        var s = STATES.computeIfAbsent(owner, k -> new State());
        s.move = m;
        s.pose = pose(m);
        s.windup = ImpactFx.now(0) - aged;
        s.release = Double.NaN;
    }

    /** The spell fired {@code aged} fx ticks ago: snap to the release pose and call out its name. */
    static void release(int owner, Move m, int aged) {
        var s = STATES.computeIfAbsent(owner, k -> new State());
        if (s.move != m || Double.isNaN(s.windup)) {
            s.move = m;
            s.pose = pose(m);
            s.windup = ImpactFx.now(0) - aged - 1;
        }
        s.release = ImpactFx.now(0) - aged;
        if (!callouts) return;
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == owner) {
            if (aged == 0)
                mc.player.displayClientMessage(Component.empty().append(m.display())
                        .withStyle(st -> st.withColor(TextColor.fromRgb(MagicFx.school(m).primary)).withBold(true)), true);
            if (mc.options.getCameraType().isFirstPerson()) return;
        }
        CALLOUTS.put(owner, new Callout(m, ImpactFx.now(0) - aged));
    }

    /** The cast ended before it fired. */
    static void cancel(int owner) {
        STATES.remove(owner);
    }

    private static final FxParticles.Style SMOKE = new FxParticles.Style(SchoolFx.EARTH, .03, .5, .8, -.002f, .9f,
            .22f, 14, 20, FxParticles.Sprite.PUFF, 0x8C8A90);

    /** Out of Ethernano: grey smoke at the hand and a dull fizzle (the seal sputter is drawn by LedgerEffects). */
    static void noMana(int owner, Move m, Vec3 hand) {
        STATES.remove(owner);
        SoundStacks.play(SoundStacks.FIZZLE, hand);
        MagicFx.PARTICLES.burst(SMOKE, 8, hand.x, hand.y, hand.z, 0, 1, 0,
                Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(hand), owner, -2,
                Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == owner, false);
    }

    static void tick() {
        double now = ImpactFx.now(0);
        STATES.values().removeIf(s -> !Double.isNaN(s.release) && now - s.release > Poses.HOLD + Poses.EASE_OUT
                || Double.isNaN(s.release) && now - s.windup > 200);
        CALLOUTS.values().removeIf(c -> now - c.born > CALLOUT_TICKS);
    }

    static boolean idle() {
        return STATES.isEmpty() && CALLOUTS.isEmpty();
    }

    private static final float[] OUT = new float[6];

    /** Called at the end of {@code HumanoidModel.setupAnim} on both loaders. */
    public static void apply(HumanoidModel<?> model, LivingEntity e, float ageInTicks) {
        pose(model, e, ageInTicks);
        limbs(model, e);
    }

    /** Final limb angles and pivots of casters wearing a form, per entity id, so form parts can follow the arms and head. */
    private static final Map<Integer, float[]> LIMBS = new HashMap<>();

    /** The limbs captured this frame for {@code id}, or null. Layout: see {@link MoveShapes#limbPoint}. */
    static float[] limbs(int id) {
        return LIMBS.get(id);
    }

    private static void limbs(HumanoidModel<?> model, LivingEntity e) {
        if (!LedgerEffects.wearsForm(e.getId())) {
            if (!LIMBS.isEmpty()) LIMBS.remove(e.getId());
            return;
        }
        float[] l = LIMBS.computeIfAbsent(e.getId(), k -> new float[MoveShapes.LIMB_FLOATS]);
        put(l, MoveShapes.RIGHT_ARM, model.rightArm);
        put(l, MoveShapes.LEFT_ARM, model.leftArm);
        put(l, MoveShapes.HEAD, model.head);
        put(l, MoveShapes.BODY, model.body);
    }

    private static void put(float[] l, int at, net.minecraft.client.model.geom.ModelPart part) {
        l[at] = part.x;
        l[at + 1] = part.y;
        l[at + 2] = part.z;
        l[at + 3] = part.xRot;
        l[at + 4] = part.yRot;
        l[at + 5] = part.zRot;
    }

    private static void pose(HumanoidModel<?> model, LivingEntity e, float ageInTicks) {
        if (STATES.isEmpty()) return;
        var s = STATES.get(e.getId());
        if (s == null) return;
        float partial = ageInTicks - (float) Math.floor(ageInTicks);
        double w = Poses.angles(s.pose, ImpactFx.now(partial), s.windup, s.release, OUT);
        if (w <= 0) return;
        boolean left = e.getMainArm() == HumanoidArm.LEFT;
        // Left-handed casters mirror the pose: arms swap and turn the other way.
        var main = left ? model.leftArm : model.rightArm;
        var off = left ? model.rightArm : model.leftArm;
        float m = left ? -1 : 1;
        main.xRot = Poses.blend(main.xRot, OUT[0], w);
        main.yRot = Poses.blend(main.yRot, OUT[1] * m, w);
        main.zRot = Poses.blend(main.zRot, OUT[2] * m, w);
        off.xRot = Poses.blend(off.xRot, OUT[3], w);
        off.yRot = Poses.blend(off.yRot, OUT[4] * m, w);
        off.zRot = Poses.blend(off.zRot, OUT[5] * m, w);
    }

    /** Silhouette strength while casting: pulsing during the tell, fading just after it fires. */
    static float aura(double now, double windup, double release) {
        if (Double.isNaN(windup) || now < windup) return 0;
        double base = .2 + .06 * Math.sin((now - windup) * .8);
        double rise = Math.min(1, (now - windup) / 3);
        if (!Double.isNaN(release) && now >= release) {
            double t = now - release;
            return t >= AURA_AFTER ? 0 : (float) (base * (1 - t / AURA_AFTER));
        }
        return (float) (base * rise);
    }

    private static final FxPose POSE = new FxPose();
    private static final double[] R = {1, 0, 0}, U = {0, 1, 0}, F = {0, 0, 1};

    /** School-coloured silhouettes around casters, in the additive glow pass. */
    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || STATES.isEmpty()) return;
        double now = ImpactFx.now(partial);
        var sphere = Primitives.sphere(1, 1);
        for (var entry : STATES.entrySet()) {
            var s = entry.getValue();
            float a = aura(now, s.windup, s.release);
            if (a <= 0) continue;
            Entity e = mc.level.getEntity(entry.getKey());
            if (e == null) continue;
            if (e == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            AABB box = e.getBoundingBox();
            Vec3 c = box.getCenter().add(e.getPosition(partial).subtract(e.position())).subtract(camera);
            SchoolFx school = MagicFx.school(s.move);
            POSE.origin(c.x, c.y, c.z).axes(R, U, F).scale(box.getXsize() * .78, box.getYsize() * .6, box.getZsize() * .78);
            MeshFx.glow(sphere, POSE, Materials.argb(a, school.primary), canvas.glow());
            POSE.scale(box.getXsize() * .95, box.getYsize() * .68, box.getZsize() * .95);
            MeshFx.glow(sphere, POSE, Materials.argb(a * .45f, school.edge), canvas.glow());
        }
    }

    /** Move names above other casters, ink-outlined in the school colour, popping in then fading. */
    static void renderCallouts(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || CALLOUTS.isEmpty()) return;
        double now = ImpactFx.now(partial);
        var buffers = mc.renderBuffers().bufferSource();
        for (var entry : CALLOUTS.entrySet()) {
            Entity e = mc.level.getEntity(entry.getKey());
            if (e == null) continue;
            var c = entry.getValue();
            double t = now - c.born;
            float alpha = calloutAlpha(t);
            if (alpha <= 0) continue;
            Vec3 p = e.getPosition(partial).add(0, e.getBbHeight() + .95, 0).subtract(camera);
            if (p.length() > CALLOUT_RANGE) continue;
            float scale = .03f * (float) calloutScale(t);
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(scale, -scale, scale);
            var text = c.move.display().getVisualOrderText();
            int a = Math.max(5, (int) (alpha * 255)) << 24;
            mc.font.drawInBatch8xOutline(text, -mc.font.width(text) / 2f, 0, a | MagicFx.school(c.move).primary,
                    a | (Materials.INK & 0xFFFFFF), pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }

    /** Pops in with a small overshoot over 4 ticks. */
    static double calloutScale(double t) {
        double u = Math.clamp(t / 4, 0, 1) - 1;
        return 1 + 2.2 * u * u * u + 1.2 * u * u;
    }

    static float calloutAlpha(double t) {
        if (t < 0 || t >= CALLOUT_TICKS) return 0;
        return t < CALLOUT_TICKS - 8 ? 1 : (float) ((CALLOUT_TICKS - t) / 8);
    }
}
