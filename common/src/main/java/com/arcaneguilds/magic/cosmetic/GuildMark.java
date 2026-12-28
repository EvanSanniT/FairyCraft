package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.core.network.ModNetwork;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Guild marks (Evan, Dec 24): the leader picks an emblem or draws one mark for the guild on a 32 x 32 grid, and each
 * member picks where on the body it sits, how big it is and its ink. A drawing travels as 256 hex characters, four cells
 * each, row by row; an emblem as {@code @} and its name.
 */
public final class GuildMark {
    private GuildMark() {}

    public static final int SIZE = 32, HEX = SIZE * SIZE / 4;
    /** Half pixels a member may push the mark from the middle of its spot. */
    public static final int NUDGE = 4;
    private static final int SAVE_WAIT_TICKS = 60;
    private static final Map<UUID, Integer> LAST_SAVE = new HashMap<>();

    // ---- the drawing ----

    /** The emblems a leader can pick ({@code tools/art/wardrobe/make_marks.py}). The shield is what a guild starts with. */
    public static final List<String> EMBLEMS = List.of("phoenix", "dragon", "wolf", "winged", "moon", "flame", "rose", "swords",
            "crown", "scales", "spark", "fox");

    /** The emblem {@code art} stands for, or null when it is a drawing or nothing. */
    public static String emblem(String art) {
        return art != null && art.startsWith("@") && EMBLEMS.contains(art.substring(1)) ? art.substring(1) : null;
    }

    public static boolean valid(String art) {
        if (emblem(art) != null) return true;
        if (art == null || art.length() != HEX) return false;
        for (int i = 0; i < HEX; i++) if (Character.digit(art.charAt(i), 16) < 0 || art.charAt(i) > 'f') return false;
        return true;
    }

    /** What is kept for {@code art}: lower case, or "" for one that is broken or has no ink on it. */
    public static String clean(String art) {
        if (!valid(art)) return "";
        String s = art.toLowerCase(java.util.Locale.ROOT);
        return s.chars().allMatch(c -> c == '0') ? "" : s;
    }

    public static boolean[] decode(String art) {
        var cells = new boolean[SIZE * SIZE];
        if (!valid(art) || emblem(art) != null) return cells;
        for (int i = 0; i < cells.length; i++)
            cells[i] = (Character.digit(art.charAt(i / 4), 16) & (8 >> (i % 4))) != 0;
        return cells;
    }

    public static String encode(boolean[] cells) {
        var out = new StringBuilder(HEX);
        for (int i = 0; i < cells.length; i += 4) {
            int v = 0;
            for (int b = 0; b < 4; b++) if (cells[i + b]) v |= 8 >> b;
            out.append(Character.forDigit(v, 16));
        }
        return out.toString();
    }

    // ---- where it sits ----

    public enum Part { HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG }

    /** The side of the body part, as the wearer has it. */
    public enum Face { FRONT, BACK, RIGHT, LEFT }

    /**
     * Middle, size and the room around it, in model pixels. {@code u} runs along x on the front and back and along z on
     * the sides; {@code v} runs down.
     */
    private record Spot(Part part, Face face, double u, double v, double size, double depth,
                        double u0, double u1, double v0, double v1) {}

    private static final Map<String, Spot> SPOTS = new LinkedHashMap<>();

    static {
        arm("right_shoulder", Part.RIGHT_ARM, .2);
        arm("left_shoulder", Part.LEFT_ARM, .2);
        arm("right_forearm", Part.RIGHT_ARM, 4.6);
        arm("left_forearm", Part.LEFT_ARM, 4.6);
        arm("right_hand", Part.RIGHT_ARM, 8.3);
        arm("left_hand", Part.LEFT_ARM, 8.3);
        body("chest", Face.FRONT, 1.9, 3, 4.2);
        body("neck", Face.FRONT, -1.95, 1.3, 2.4);
        body("stomach", Face.FRONT, 0, 8.3, 5);
        body("back", Face.BACK, 0, 3.8, 5.6);
        body("lower_back", Face.BACK, 0, 9, 4.6);
        SPOTS.put("cheek", new Spot(Part.HEAD, Face.FRONT, 2.6, -1.9, 2.2, 4, -4, 4, -8, 0));
        leg("thigh", Part.RIGHT_LEG, 3);
        leg("left_thigh", Part.LEFT_LEG, 3);
        leg("right_calf", Part.RIGHT_LEG, 8.4);
        leg("left_calf", Part.LEFT_LEG, 8.4);
    }

    private static void arm(String id, Part part, double v) {
        SPOTS.put(id, new Spot(part, part == Part.RIGHT_ARM ? Face.RIGHT : Face.LEFT, 0, v, 3.5, 3, -2, 2, -2, 10));
    }

    private static void body(String id, Face face, double u, double v, double size) {
        SPOTS.put(id, new Spot(Part.BODY, face, u, v, size, 2, -4, 4, 0, 12));
    }

    private static void leg(String id, Part part, double v) {
        SPOTS.put(id, new Spot(part, part == Part.RIGHT_LEG ? Face.RIGHT : Face.LEFT, 0, v, 3.5, 2, -2, 2, 0, 12));
    }

    /** The mark's four corners in model pixels, seen upright from outside: top left, top right, bottom right, bottom left. */
    public record Quad(Part part, Face face, float[][] corner) {}

    /** Skin has a second layer a quarter pixel out; the mark lies just above it. */
    private static final double SKIN = .3;

    /** The side of the body {@code id} is on, or null. */
    public static Face face(String id) {
        Spot s = SPOTS.get(id);
        return s == null ? null : s.face;
    }

    /** Null when {@code id} is not a place on the body. Never larger than, or hanging over, the side it sits on. */
    public static Quad place(String id, boolean slim, int size, int dx, int dy) {
        Spot s = SPOTS.get(id);
        if (s == null) return null;
        double scale = size <= 0 ? .7 : size == 1 ? 1 : 1.35;
        double half = Math.min(s.size * scale, Math.min(s.u1 - s.u0, s.v1 - s.v0)) / 2;
        // The way the viewer's right runs along u on this side.
        int right = s.face == Face.FRONT || s.face == Face.LEFT ? 1 : -1;
        double u = Math.clamp(s.u + right * clampNudge(dx) * .5, s.u0 + half, s.u1 - half);
        double v = Math.clamp(s.v + clampNudge(dy) * .5, s.v0 + half, s.v1 - half);
        boolean arm = s.part == Part.RIGHT_ARM || s.part == Part.LEFT_ARM;
        double out = s.depth - (slim && arm ? 1 : 0) + SKIN;
        if (s.face == Face.FRONT || s.face == Face.RIGHT) out = -out;
        double l = u - right * half, r = u + right * half;
        return new Quad(s.part, s.face, new float[][] {
                point(s.face, l, v - half, out), point(s.face, r, v - half, out),
                point(s.face, r, v + half, out), point(s.face, l, v + half, out)});
    }

    private static float[] point(Face face, double u, double v, double out) {
        return face == Face.FRONT || face == Face.BACK
                ? new float[] {(float) u, (float) v, (float) out} : new float[] {(float) out, (float) v, (float) u};
    }

    public static int clampNudge(int n) {
        return Math.clamp(n, -NUDGE, NUDGE);
    }

    public static List<String> spots() {
        return List.copyOf(SPOTS.keySet());
    }

    // ---- the leader's drawing on the server ----

    /** Saves the guild's drawing ("" goes back to the plain crest). Tells the leader how it went. */
    public static boolean save(ServerPlayer leader, String art) {
        var data = GuildData.get(leader.server);
        var guild = data.of(leader.getUUID());
        String no = null;
        if (guild == null || !guild.leader.equals(leader.getUUID())) no = "not_leader";
        else if (guild.markBlocked) no = "blocked";
        else if (!art.isEmpty() && !valid(art)) no = "broken";
        else {
            int now = leader.server.getTickCount();
            Integer last = LAST_SAVE.get(leader.getUUID());
            if (last != null && now >= last && now - last < SAVE_WAIT_TICKS) no = "wait";
            else {
                LAST_SAVE.values().removeIf(at -> now < at || now - at >= SAVE_WAIT_TICKS);
                LAST_SAVE.put(leader.getUUID(), now);
            }
        }
        if (no != null) {
            leader.sendSystemMessage(Component.translatable("guild_mark.arcaneguilds." + no).withStyle(ChatFormatting.RED));
            return false;
        }
        guild.mark = clean(art);
        data.changed();
        refresh(leader.server, guild);
        leader.sendSystemMessage(Component.translatable("guild_mark.arcaneguilds." + (guild.mark.isEmpty() ? "plain" : "saved"))
                .withStyle(ChatFormatting.GREEN));
        return true;
    }

    /** Staff: "clear" removes the drawing, "block" also stops new ones, "allow" lets the leader draw again. */
    public static void moderate(MinecraftServer server, GuildData.Guild guild, String how) {
        if (how.equals("allow")) guild.markBlocked = false;
        else {
            guild.mark = "";
            if (how.equals("block")) guild.markBlocked = true;
        }
        GuildData.get(server).changed();
        refresh(server, guild);
    }

    /** Everyone sees the guild's mark change on its members at once. */
    public static void refresh(MinecraftServer server, GuildData.Guild guild) {
        for (UUID id : guild.members) {
            var member = server.getPlayerList().getPlayer(id);
            if (member == null) continue;
            ModNetwork.sync(member);
            ModNetwork.broadcastRank(member, false);
        }
    }
}
