package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Step33Shapes;
import com.arcaneguilds.magic.kit.Elements;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 3.11 Part B: compact two-element reaction bursts rendered with {@link Step33Shapes#risingPuff}
 * at the reaction target in both triggering elements' colours.
 */
final class ReactionFx {
    private record Burst(String id, String first, String second, Vec3 at, double born) {}

    static final int DURATION = 22;
    private static final List<Burst> BURSTS = new ArrayList<>();

    private ReactionFx() {}

    static void start(String id, String first, String second, Vec3 at) {
        start(id, first, second, at, 0);
    }

    static void start(String id, String first, String second, Vec3 at, int aged) {
        var level = Minecraft.getInstance().level;
        if (level == null || at == null) return;
        double now = ImpactFx.now(0);
        BURSTS.removeIf(b -> now - b.born > DURATION);
        if (BURSTS.size() >= 16) BURSTS.removeFirst();
        BURSTS.add(new Burst(id, palette(first), palette(second), at, now - aged));
        CastFx.reaction("callout.arcaneguilds.reaction." + id, calloutFallback(id), at,
                reactionColor(id, first, second), aged);
    }

    static void clear() {
        BURSTS.clear();
    }

    private static String calloutFallback(String id) {
        for (var r : Elements.Reaction.values()) {
            if (r.id.equals(id)) return r.callout;
        }
        return "Reaction!";
    }

    private static int reactionColor(String id, String first, String second) {
        return switch (id) {
            case "firestorm" -> 0xFFFF9345;
            case "shock" -> 0xFF7CE8FF;
            case "freeze" -> 0xFF9DEFFF;
            case "steam" -> 0xFFE9EBF2;
            case "eclipse" -> 0xFFD9C7FF;
            default -> tintFor(palette(first), palette(second));
        };
    }

    private static int tintFor(String a, String b) {
        int ca = tintOf(a);
        int cb = tintOf(b);
        return ca != 0 ? ca : cb;
    }

    private static int tintOf(String palette) {
        return switch (palette) {
            case "wind" -> SchoolFx.WIND.primary;
            case "water" -> SchoolFx.WATER.primary;
            case "ice" -> SchoolFx.ICE_MAKE.primary;
            case "lightning" -> SchoolFx.LIGHTNING.primary;
            case "fire" -> SchoolFx.FIRE.primary;
            case "white" -> 0xFFF4ECFF;
            case "dark" -> 0xFF7D48B8;
            default -> 0xFFFFFF;
        };
    }

    private static String palette(String element) {
        return switch (Elements.normalize(element)) {
            case "light" -> "white";
            case "lightning", "iron", "dark", "fire", "ice", "poison", "wind", "water" -> Elements.normalize(element);
            default -> "fire";
        };
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial, boolean low) {
        if (BURSTS.isEmpty()) return;
        double now = ImpactFx.now(partial);
        BURSTS.removeIf(b -> now - b.born > DURATION);
        int n = low ? 6 : 12;
        for (var b : BURSTS) {
            double age = Math.max(0, now - b.born);
            double u = Math.clamp(age / DURATION, 0, 1);
            float alpha = (float) Math.clamp(Math.min(u / 0.14, (1 - u) / 0.4), 0, 1);
            if (alpha <= 0.01f) continue;
            for (int i = 0; i < n; i++) {
                String el = (i & 1) == 0 ? b.first : b.second;
                int tint = tintOf(el);
                double angle = i * (Math.PI * 2 / n) + u * 1.4;
                double radius = 0.22 + 0.85 * Math.sqrt(u) + (i % 3) * 0.08;
                double y = 0.05 + u * 0.65 + (i % 2) * 0.16;
                Vec3 p = b.at.add(Math.cos(angle) * radius, y, Math.sin(angle) * radius).subtract(camera);
                double size = 0.22 + 0.12 * Math.sin(Math.PI * u);
                double tilt = Math.PI + ((i % 3) - 1) * 0.22;
                Step33Shapes.risingPuff(canvas, el, tint, (i % 3) == 0, p.x, p.y, p.z, size, tilt, alpha * 0.92f);
            }
        }
    }
}
