package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.quest.OverheadBarRules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bosses' health bars above their heads ({@link com.arcaneguilds.quest.OverheadBar}). The screen's own boss bar list
 * hands them over ({@link #take}) instead of drawing them, so F1 hides these too. The boss's own name tag is left out
 * while its bar shows the name.
 */
public final class OverheadBars {
    private OverheadBars() {}

    private static final int PLATE = 0x100C18, TROUGH = 0x2B2533, EDGE = 0x000000;
    /** What the screen handed over since the last time the world was drawn, by entity. */
    private static final Map<Integer, BossEvent> TAKEN = new LinkedHashMap<>();
    /** How solid each bar is now: a bar behind a wall fades to a hint. */
    private static final Map<Integer, Float> SHOWN = new HashMap<>();

    private record Plate(Entity boss, BossEvent bar, Vec3 at, double far) {}

    /** True if this bar belongs above a boss, so the screen must not draw it. */
    public static boolean take(BossEvent bar) {
        int boss = OverheadBarRules.entity(bar.getId());
        if (boss < 0) return false;
        TAKEN.put(boss, bar);
        return true;
    }

    /** Whether this entity's name is on its bar already, so its name tag can stay away. */
    public static boolean named(Entity e) {
        return !SHOWN.isEmpty() && SHOWN.containsKey(e.getId());
    }

    static void draw(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (TAKEN.isEmpty() || mc.level == null || mc.player == null) {
            TAKEN.clear();
            SHOWN.clear();
            return;
        }
        List<Plate> plates = new ArrayList<>();
        TAKEN.forEach((id, bar) -> {
            var boss = mc.level.getEntity(id);
            if (boss == null || boss.isRemoved() || boss.isInvisibleTo(mc.player)) return;
            Vec3 top = boss.getPosition(partial).add(0, boss.getBbHeight() + OverheadBarRules.GAP, 0);
            plates.add(new Plate(boss, bar, top, top.distanceTo(camera)));
        });
        TAKEN.clear();
        SHOWN.keySet().removeIf(id -> plates.stream().noneMatch(p -> p.boss.getId() == id));
        if (plates.isEmpty()) return;
        plates.sort(Comparator.comparingDouble(Plate::far).reversed());     // the nearest on top
        mc.renderBuffers().bufferSource().endBatch();                       // the bosses first, so they don't cover their bars
        for (var p : plates) {
            boolean hidden = mc.level.clip(new ClipContext(camera, p.at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player))
                    .getType() != HitResult.Type.MISS;
            float want = hidden ? .3f : 1, was = SHOWN.getOrDefault(p.boss.getId(), want);
            float solid = was + Math.clamp(want - was, -.06f, .06f);
            SHOWN.put(p.boss.getId(), solid);
            if (p.far > .5) plate(pose, p, camera, solid);
        }
        mc.renderBuffers().bufferSource().endBatch();
    }

    /** The name, and the bar under it, on a dark plate that stands on the boss's head and grows upward. */
    private static void plate(PoseStack pose, Plate p, Vec3 camera, float solid) {
        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        Vec3 at = p.at.subtract(camera);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float s = (float) OverheadBarRules.scale(p.far, p.boss.getBbHeight());
        pose.scale(s, -s, s);
        var m = pose.last().pose();
        Component name = p.bar.getName();
        int wide = mc.font.width(name);
        float small = OverheadBarRules.nameScale(wide);
        float half = Math.max(OverheadBarRules.WIDTH, wide * small) / 2f + 4, bar = OverheadBarRules.WIDTH / 2f;
        int foot = -3, head = foot - OverheadBarRules.HEIGHT;
        // The plate once more, hardly seen, for its depth: clouds are drawn later and would paint over the bar from behind it.
        layer(buffers, RenderType.textBackground(), m, -half, head - 12, half, 0, argb(.12f, PLATE));
        var see = RenderType.textBackgroundSeeThrough();
        layer(buffers, see, m, -half, head - 12, half, 0, argb(.55f * solid, PLATE));
        layer(buffers, see, m, -bar - 1, head - 1, bar + 1, foot + 1, argb(solid, EDGE));
        layer(buffers, see, m, -bar, head, bar, foot, argb(solid, TROUGH));
        int rgb = OverheadBarRules.colour(p.bar.getColor().name());
        float full = -bar + OverheadBarRules.WIDTH * Math.clamp(p.bar.getProgress(), 0f, 1f);
        if (full > -bar) {
            layer(buffers, see, m, -bar, head, full, foot, argb(solid, rgb));
            layer(buffers, see, m, -bar, head, full, head + 1.5f, argb(.35f * solid, 0xFFFFFF));
        }
        int notches = OverheadBarRules.notches(p.bar.getOverlay().name());
        for (int i = 1; i < notches; i++) {
            float x = -bar + OverheadBarRules.WIDTH * i / (float) notches;
            quad(buffers.getBuffer(see), m, x - .5f, head, x + .5f, foot, argb(.55f * solid, EDGE));
        }
        buffers.endBatch(see);
        pose.translate(0, head - 10, 0);
        pose.scale(small, small, 1);
        mc.font.drawInBatch(name, -wide / 2f, 0, argb(Math.max(.1f, solid), 0xFFFFFF), false, pose.last().pose(), buffers,
                Font.DisplayMode.SEE_THROUGH, 0, MeshFx.FULL_BRIGHT);
        pose.popPose();
    }

    /** Draws one quad at once. In one batch the game sorts them by distance, and the frame could land on top of the health. */
    private static void layer(MultiBufferSource.BufferSource buffers, RenderType type, Matrix4f m, float x0, float y0, float x1, float y1, int argb) {
        quad(buffers.getBuffer(type), m, x0, y0, x1, y1, argb);
        buffers.endBatch(type);
    }

    private static int argb(float alpha, int rgb) {
        return Math.round(alpha * 255) << 24 | rgb;
    }

    private static void quad(VertexConsumer to, Matrix4f m, float x0, float y0, float x1, float y1, int argb) {
        to.addVertex(m, x0, y0, 0).setColor(argb).setLight(MeshFx.FULL_BRIGHT);
        to.addVertex(m, x0, y1, 0).setColor(argb).setLight(MeshFx.FULL_BRIGHT);
        to.addVertex(m, x1, y1, 0).setColor(argb).setLight(MeshFx.FULL_BRIGHT);
        to.addVertex(m, x1, y0, 0).setColor(argb).setLight(MeshFx.FULL_BRIGHT);
    }
}
