package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.world.edolas.journey.JourneyRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * E3.8: the journey's quest marker. At the top right: "Journey 4/12", the step and its hint, and when the step has
 * a place, an arrow turned toward it with the distance and a compass word. In the world, a gold pillar of light
 * stands on the target within {@link JourneyRules#MARKER_RANGE} blocks (fainter up close so it doesn't blind).
 * The server decides what to show (phase {@code edolas_journey}); {@code /journey hide} turns it off.
 */
public final class JourneyHud {
    private JourneyHud() {}

    static final int GOLD = 0xFFD94A, GOLD_LIGHT = 0xFFF4C0, PANEL = 0xA0201A14, EDGE = 0xFFB8923A;
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private static boolean show, optional, hasTarget;
    private static int count, total;
    private static String title = "", hint = "";
    private static Vec3 target = Vec3.ZERO;

    static void receive(CompoundTag t) {
        show = t.getBoolean("show");
        if (!show) return;
        count = t.getInt("count");
        total = t.getInt("total");
        title = t.getString("title");
        hint = t.getString("hint");
        optional = t.getBoolean("optional");
        hasTarget = t.getBoolean("target");
        if (hasTarget) target = new Vec3(t.getInt("x") + 0.5, t.getInt("y"), t.getInt("z") + 0.5);
    }

    static boolean idle() {
        return !show || !hasTarget || !ClientPayloads.arrowsVisible();
    }

    static String showing() {
        return show && ClientPayloads.hintsVisible() ? title : null;
    }

    static void clear() {
        show = false;
    }

    /** Step 4.3: where the journey panel ended last frame (0 when hidden), so the quest line sits under it. */
    public static int bottom, left;

    static void draw(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        bottom = 0;
        if (!show || !ClientPayloads.hintsVisible() || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        var font = mc.font;
        int w = g.guiWidth();
        String head = "Journey " + count + "/" + total + (optional ? " · optional" : "");
        int wrapW = HudMath.rightPanelWrapWidth(w, 150);
        var lines = font.split(net.minecraft.network.chat.Component.literal(hint), wrapW);
        String where = null;
        if (hasTarget) {
            Vec3 me = mc.player.position();
            double dx = target.x - me.x, dz = target.z - me.z;
            int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            // The arrow is relative to where the player faces; the word is the absolute compass direction.
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            double rel = Mth.wrapDegrees(bearing - mc.player.getYRot());
            String arrow = ARROWS[Math.floorMod(Math.round(rel / 45), 8)];
            where = (ClientPayloads.arrowsVisible() ? arrow + " " : "") + dist + " m " + JourneyRules.direction(me.x, me.z, target.x, target.z);
        }
        int width = Math.max(font.width(head), font.width(title));
        for (var l : lines) width = Math.max(width, font.width(l));
        if (where != null) width = Math.max(width, font.width(where));
        width += 10;
        int height = 8 + 11 + 11 + lines.size() * 10 + (where != null ? 12 : 0);
        int x = Math.max(2, w - width - 6), y = 6;
        bottom = y + height;
        left = x;
        g.fill(x, y, x + width, y + height, PANEL);
        g.fill(x, y, x + 2, y + height, EDGE);
        int ty = y + 4;
        g.drawString(font, head, x + 6, ty, GOLD);
        ty += 11;
        g.drawString(font, title, x + 6, ty, 0xFFFFFF);
        ty += 11;
        for (var l : lines) {
            g.drawString(font, l, x + 6, ty, 0xC8C0B0);
            ty += 10;
        }
        if (where != null) g.drawString(font, where, x + 6, ty + 2, GOLD_LIGHT);
    }

    /** The pillar of light on the target. */
    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (idle() || mc.level == null || mc.options.hideGui) return;
        double d = target.distanceTo(camera);
        if (d > JourneyRules.MARKER_RANGE) return;
        Vec3 a = target.subtract(camera);
        double fade = Math.clamp((d - 6) / 30, 0.15, 1);
        // Wider with distance so it still reads from far off; a slow shimmer.
        double width = (0.35 + 0.006 * d) * fade + 0.02 * Math.sin((mc.level.getGameTime() + partial) * 0.15);
        canvas.light(com.arcaneguilds.magic.client.fx.MeshFx.FULL_BRIGHT);
        Trails.layeredBeam(a.x, a.y, a.z, a.x, a.y + 48, a.z, width, GOLD_LIGHT, GOLD, false, 0, 8, canvas.glow());
    }
}
