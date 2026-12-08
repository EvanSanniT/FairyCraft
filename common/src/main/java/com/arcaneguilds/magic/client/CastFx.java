package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.LabelStack;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Poses;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.kit.MoveDef;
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
import java.util.Locale;
import java.util.Map;

/**
 * L5: caster poses, glow silhouettes, and overhead callouts driven by {@link MoveDef} and {@link FxPresets}.
 */
public final class CastFx {
    private CastFx() {}

    private static final class State {
        MoveDef move;
        Poses.Pose pose;
        double windup = Double.NaN, release = Double.NaN;
    }

    private record Callout(MoveDef move, double born) {}

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static final Map<Integer, Callout> CALLOUTS = new HashMap<>();
    private static final double CALLOUT_TICKS = 30, CALLOUT_RANGE = 24, AURA_AFTER = 4;
    private static boolean callouts = true;

    static Poses.Pose pose(MoveDef m) {
        if (m != null && m.fx().pose() != null && !m.fx().pose().isBlank()) {
            try {
                return Poses.Pose.valueOf(m.fx().pose().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {}
        }
        return FxPresets.get(m).pose();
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

    static void tell(int owner, MoveDef m, int aged) {
        if (m == null) return;
        State s = STATES.computeIfAbsent(owner, k -> new State());
        s.move = m;
        s.pose = pose(m);
        s.windup = ImpactFx.now() - aged;
        s.release = Double.NaN;
    }

    static void release(int owner, MoveDef m, int aged) {
        if (m == null) return;
        double now = ImpactFx.now() - aged;
        State s = STATES.computeIfAbsent(owner, k -> new State());
        s.move = m;
        s.pose = pose(m);
        if (Double.isNaN(s.windup)) s.windup = now - Math.max(1, m.windupTicks());
        s.release = now;
        var mc = Minecraft.getInstance();
        boolean self = mc.player != null && mc.player.getId() == owner;
        if (!callouts) return;
        Component title = Component.translatableWithFallback(m.translationKey(), m.title());
        if (self) {
            if (mc.player != null) mc.player.displayClientMessage(
                    title.copy().withStyle(st -> st.withColor(TextColor.fromRgb(MagicFx.tint(m, (long) now)))), true);
            return;
        }
        CALLOUTS.put(owner, new Callout(m, now));
    }

    static void cancel(int owner) {
        STATES.remove(owner);
    }

    static void noMana(int owner, MoveDef m, Vec3 hand) {
        cancel(owner);
        SoundStacks.play(SoundStacks.FIZZLE, hand);
        var school = MagicFx.school(m);
        var mc = Minecraft.getInstance();
        boolean mine = mc.player != null && mc.player.getId() == owner;
        long tick = mc.level == null ? 0 : mc.level.getGameTime();
        for (int k = 0; k < 4; k++)
            MagicFx.PARTICLES.burst(FIZZLE_PUFF, 1, hand.x, hand.y, hand.z, (RANDOM.nextDouble() - .5) * .3,
                    .15 + RANDOM.nextDouble() * .2, (RANDOM.nextDouble() - .5) * .3,
                    mc.gameRenderer.getMainCamera().getPosition().distanceTo(hand), owner, tick, mine, false,
                    Materials.desaturate(school.edge, .7f));
    }

    private static final com.arcaneguilds.magic.client.fx.FxParticles.Style FIZZLE_PUFF =
            new com.arcaneguilds.magic.client.fx.FxParticles.Style(SchoolFx.ICE_MAKE, .04, 1, .15, 0, .88f, .16f, 8, 12,
                    com.arcaneguilds.magic.client.fx.FxParticles.Sprite.PUFF, 0x808080);
    private static final java.util.Random RANDOM = new java.util.Random();

    static boolean idle() {
        return STATES.isEmpty() && CALLOUTS.isEmpty();
    }

    static void tick() {
        double now = ImpactFx.now();
        STATES.values().removeIf(s -> !Double.isNaN(s.release) && now - s.release > Poses.RELEASE_TICKS + Poses.OUT_TICKS);
        CALLOUTS.values().removeIf(c -> now - c.born > CALLOUT_TICKS);
    }

    public static void pose(LivingEntity entity, HumanoidModel<?> model) {
        State s = STATES.get(entity.getId());
        if (s == null || s.move == null) return;
        double now = ImpactFx.now(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        if (!Poses.angles(s.pose, s.move.windupTicks(), now - s.windup,
                Double.isNaN(s.release) ? Double.NaN : now - s.release, ANGLES)) return;
        boolean left = entity.getMainArm() == HumanoidArm.LEFT;
        var main = left ? model.leftArm : model.rightArm;
        var off = left ? model.rightArm : model.leftArm;
        double sign = left ? -1 : 1;
        main.xRot += (float) ANGLES[0];
        main.yRot += (float) (ANGLES[1] * sign);
        main.zRot += (float) (ANGLES[2] * sign);
        off.xRot += (float) ANGLES[3];
        off.yRot += (float) (ANGLES[4] * sign);
        off.zRot += (float) (ANGLES[5] * sign);
    }

    private static final double[] ANGLES = new double[6];
    private static final FxPose POSE = new FxPose();
    private static final com.arcaneguilds.magic.client.fx.FxMesh COLUMN = Primitives.cylinder(12, 1, 1);

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (STATES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        double now = ImpactFx.now(partial);
        for (var e : STATES.entrySet()) {
            double alpha = auraAlpha(e.getValue(), now);
            if (alpha <= 0) continue;
            Entity entity = level.getEntity(e.getKey());
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            if (e.getKey() == mc.player.getId()) alpha *= .5;
            AABB box = living.getBoundingBox();
            double rx = living.getBbWidth() * .58, h = living.getBbHeight() * 1.04;
            Vec3 base = living.getPosition(partial).subtract(camera);
            POSE.origin(base.x, base.y + h * .5, base.z).identity().scale(rx, h * .5, rx);
            int rgb = MagicFx.tint(e.getValue().move, (long) now);
            int color = Materials.argb((float) alpha, rgb);
            MeshFx.body(COLUMN, POSE, Materials.SILHOUETTE.tile(), color, color, LightTexture.FULL_BRIGHT,
                    canvas.additive());
            double glow = alpha * .35;
            if (glow > .02) {
                POSE.origin(base.x, base.y + h * .5, base.z).identity().scale(rx * 1.15, h * .53, rx * 1.15);
                int gColor = Materials.argb((float) glow, MagicFx.school(e.getValue().move).core);
                MeshFx.body(COLUMN, POSE, Materials.SILHOUETTE.tile(), gColor, gColor, LightTexture.FULL_BRIGHT,
                        canvas.additive());
            }
            if (box.getSize() < 0) break;
        }
    }

    private static double auraAlpha(State s, double now) {
        if (Double.isNaN(s.release)) return .25 * Math.min(1, (now - s.windup) / 4);
        double after = now - s.release;
        return after > AURA_AFTER ? 0 : .32 * (1 - after / AURA_AFTER);
    }

    static void renderCallouts(PoseStack pose, Vec3 camera, float partial) {
        if (!callouts || CALLOUTS.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var font = mc.font;
        var buffers = mc.renderBuffers().bufferSource();
        double now = ImpactFx.now(partial);
        var entries = CALLOUTS.entrySet().stream()
                .map(e -> new CalloutItem(e.getKey(), e.getValue(), level.getEntity(e.getKey())))
                .filter(item -> item.entity instanceof LivingEntity living && living.isAlive())
                .map(item -> new StackRow(item, camera.distanceTo(item.entity.getPosition(partial))))
                .filter(row -> row.distance <= CALLOUT_RANGE)
                .toList();
        var stacks = new LabelStack();
        for (StackRow row : entries) {
            Entity entity = row.item.entity;
            Callout c = row.item.callout;
            double age = now - c.born;
            double alpha = LabelStack.alpha(age, CALLOUT_TICKS);
            if (alpha <= .02) continue;
            Vec3 feet = entity.getPosition(partial).subtract(camera);
            double worldHeight = entity.getBbHeight() + .55 + stacks.liftFor(entity.getId(), feet.x, feet.z, .55, row.distance);
            double scale = LabelStack.scale(age, .025f);
            Component title = Component.translatableWithFallback(c.move.translationKey(), c.move.title());
            int fg = Materials.argb((float) alpha, MagicFx.tint(c.move, (long) now));
            int outline = Materials.argb((float) alpha, 0x1A1026);
            pose.pushPose();
            pose.translate(feet.x, feet.y + worldHeight, feet.z);
            pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
            pose.scale((float) scale, (float) -scale, (float) scale);
            float x = -font.width(title) / 2f;
            font.drawInBatch8xOutline(title.getVisualOrderText(), x, 0, fg, outline, pose.last().pose(), buffers,
                    LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private record CalloutItem(int owner, Callout callout, Entity entity) {}

    private record StackRow(CalloutItem item, double distance) {}
}
