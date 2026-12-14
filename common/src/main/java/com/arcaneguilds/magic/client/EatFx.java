package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Step33Shapes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Evan's pick 2 after step 3.8 (Dec 14): when a Slayer eats another Slayer's attack and earns a dual mode, that
 * element's Roar pixel flames stream in from the attacker, spiral round the eater and sink into them, then burst.
 * Visual only, seen by everyone nearby.
 */
final class EatFx {
    private record Meal(int owner, String element, Vec3 from, long start) {}

    private static final List<Meal> MEALS = new ArrayList<>();
    static final int DURATION = 40;

    private EatFx() {}

    static void start(int owner, String element, Vec3 from) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (MEALS.size() >= 8) MEALS.removeFirst();
        MEALS.add(new Meal(owner, palette(element), from, level.getGameTime()));
    }

    static void clear() { MEALS.clear(); }

    /** Roar palette names: White Dragon's "light" is the white palette. */
    private static String palette(String element) {
        return switch (element) {
            case "light" -> "white";
            case "lightning", "iron", "dark", "fire", "ice", "poison", "wind" -> element;
            default -> "white";
        };
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial, boolean low) {
        var level = Minecraft.getInstance().level;
        if (level == null || MEALS.isEmpty()) return;
        long now = level.getGameTime();
        MEALS.removeIf(m -> now - m.start > DURATION || level.getEntity(m.owner) == null);
        for (var m : MEALS) {
            var who = level.getEntity(m.owner);
            if (who == null) continue;
            double age = now - m.start + partial, u = age / DURATION;
            Vec3 chest = who.getPosition(partial).add(0, who.getBbHeight() * .6, 0);
            Vec3 in = m.from.subtract(chest);
            double startAngle = Math.atan2(in.z, in.x), startRadius = Math.min(in.length(), 6);
            int n = low ? 8 : 18;
            if (u < .8) {
                for (int i = 0; i < n; i++) {
                    // Each puff leaves the attacker a little after the last and spirals inward as it falls into
                    // the eater; the last ones arrive as the burst goes off.
                    double t = Math.clamp((u - i * .025) / .55, 0, 1);
                    if (t <= 0 || t >= 1) continue;
                    double ease = t * t * (3 - 2 * t);
                    double radius = startRadius * (1 - ease) + .25 * Math.sin(Math.PI * t);
                    double angle = startAngle + ease * Math.PI * 2.5 + i * .35;
                    double y = (in.y * (1 - ease)) + Math.sin(t * Math.PI * 2 + i) * .25;
                    Vec3 p = chest.add(Math.cos(angle) * radius, y, Math.sin(angle) * radius).subtract(camera);
                    float alpha = (float) Math.min(1, Math.min(t / .1, (1 - t) / .15));
                    Step33Shapes.risingPuff(canvas, m.element, 0xFFFFFF, i % 3 == 0, p.x, p.y, p.z,
                            .3 + .2 * (1 - ease), angle, alpha);
                }
            }
            if (u > .55) {
                // The swallow: a ring of the element's flames bursting out and up from the mage.
                double b = Math.clamp((u - .55) / .45, 0, 1);
                int burst = low ? 6 : 12;
                for (int i = 0; i < burst; i++) {
                    double angle = i * Math.PI * 2 / burst;
                    double r = .3 + 1.4 * b;
                    Vec3 p = chest.add(Math.cos(angle) * r, -.4 + b * 1.1 + (i % 2) * .2, Math.sin(angle) * r)
                            .subtract(camera);
                    Step33Shapes.risingPuff(canvas, m.element, 0xFFFFFF, i % 2 == 0, p.x, p.y, p.z,
                            .35 + .2 * Math.sin(Math.PI * b), Math.PI, (float) (1 - b));
                }
            }
        }
    }
}
