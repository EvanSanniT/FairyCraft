package com.arcaneguilds.quest;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.magic.PracticeArena;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The magic four-wheeler ({@code /drive}): a free lift to where the tracked quest leads. It comes wherever a
 * mage is in Earth Land, so every quest is one click away (Evan, Dec 26 2026). Chat offers it once for each step that is far away.
 */
public final class Rides {
    private Rides() {}

    /** Nearer than this it isn't worth getting in. */
    public static final int FAR = 160;

    public static final String NO_QUEST = "Pick a quest first: open your Quest Book and click one.";
    public static final String NO_PLACE = "This step can happen anywhere, so there's nowhere to ride to.";
    public static final String OTHER_WORLD = "Your quest leads to another world. The ride can't take you there.";
    public static final String NEAR = "It's close by. Follow the arrow.";

    /** The step each player was last offered a ride for. */
    private static final Map<UUID, String> OFFERED = new HashMap<>();
    private static volatile @Nullable Map<String, String> titles;

    /** Why {@code /drive} can't go anywhere from here, or null if it can. Warm-up, fights and spam are the warps' own checks. */
    public static @Nullable String refusal(ServerPlayer p) {
        if (Quests.trackedStep(p) == null) return NO_QUEST;
        if (PracticeArena.active(p)) return com.arcaneguilds.world.edolas.warp.WarpRules.PRACTICING;
        var to = Quests.trackedPlace(p);
        if (to == null) return NO_PLACE;
        if (p.level().dimension() != Level.OVERWORLD || to.dimension() != Level.OVERWORLD) return OTHER_WORLD;
        if (flat(p.blockPosition(), to.pos()) < FAR) return NEAR;
        return null;
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    /** The name of what the tracked quest leads to: the landmark round it, or "your quest". */
    public static String title(ServerPlayer p) {
        String id = Quests.trackedSpot(p), name = id == null ? "" : name(p.server, id);
        if (name.isEmpty()) name = Quests.trackedField(p);
        return name.isEmpty() ? "your quest" : name;
    }

    /** What the landmark round a spot is called, or "" when it has no name. */
    static String name(MinecraftServer server, String spot) {
        return titles(server).getOrDefault(spot, "");
    }

    /** A landmark's own name by its id, or "". */
    static String site(MinecraftServer server, String id) {
        return titles(server).getOrDefault("site:" + id, "");
    }

    public static net.minecraft.network.chat.MutableComponent button() {
        return Welcome.button(Component.literal("Take me there"), "/drive").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    private static Map<String, String> titles(MinecraftServer server) {
        var known = titles;
        if (known != null) return known;
        var out = new HashMap<String, String>();
        try {
            for (var e : QuestSite.sites(QuestSite.json(server.getResourceManager(), "sites")).entrySet()) {
                var site = e.getValue();
                out.put("site:" + e.getKey(), site.title());
                for (String spot : site.spots()) if (!spot.contains(QuestPlaces.COPY)) out.put(spot, site.title());
            }
        } catch (IOException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("The landmarks' names can't be read, so rides don't name them", e);
        }
        return titles = out;
    }

    /** Sets the player down a little way from where the quest leads, on open ground. */
    public static void arrive(ServerPlayer p) {
        var to = Quests.trackedPlace(p);
        var level = to == null ? null : p.server.getLevel(to.dimension());
        if (level == null) return;
        String title = title(p);
        var at = ground(level, to.pos());
        float yaw = (float) Math.toDegrees(Math.atan2(at.getX() - to.pos().getX(), to.pos().getZ() - at.getZ()));
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
        p.resetFallDistance();
        level.playSound(null, at, SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, .5f, 1.4f);
        com.arcaneguilds.magic.progress.Mastery.banner(p, "your quest".equals(title) ? "You're here" : title);
        Quests.changed(p);
    }

    /** Where {@code /drive} would go, or null. */
    public static @Nullable BlockPos goal(ServerPlayer p) {
        var to = Quests.trackedPlace(p);
        return to == null ? null : to.pos();
    }

    /** Level, dry ground some twenty blocks from {@code to}, or {@code to} itself where there is none. */
    static BlockPos ground(ServerLevel level, BlockPos to) {
        BlockPos best = to;
        double least = 7;
        for (int far = 18; far <= 26; far += 4) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            int x = to.getX() + (int) Math.round(Math.cos(a) * far), z = to.getZ() + (int) Math.round(Math.sin(a) * far);
            level.getChunk(x >> 4, z >> 4);
            var at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
            var under = level.getBlockState(at.below());
            if (!under.isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) || !under.getFluidState().isEmpty()
                    || under.is(net.minecraft.tags.BlockTags.LEAVES)) continue;
            double off = Math.abs(at.getY() - to.getY());
            for (int[] s : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}})
                off += Math.max(0, Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + s[0], z + s[1]) - at.getY()) - 1);
            if (off < least) {
                least = off;
                best = at;
            }
        }
        return best;
    }

    /** Offers the way into the Spirit World, or home from it, once for each step that needs it. */
    private static boolean gate(ServerPlayer p, String step) {
        boolean crosses = SpiritQuests.crosses(p);
        if (!crosses && !SpiritQuests.returns(p)) return false;
        step += crosses ? "@gate" : "@home";
        if (step.equals(OFFERED.put(p.getUUID(), step))) return true;
        p.sendSystemMessage(Component.literal(crosses ? "Your quest leads into the Spirit World. The gate will open for you: " : "Your quest goes on back home: ")
                .withStyle(ChatFormatting.AQUA).append(button()));
        return true;
    }

    /** Once a second: offers the ride to a mage whose next step is far away, once a step. Nobody without a quest is bothered. */
    static void tick(MinecraftServer server) {
        OFFERED.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (var p : server.getPlayerList().getPlayers()) {
            String step = Quests.trackedStep(p);
            if (step != null && gate(p, step)) continue;
            if (step == null || step.endsWith("#" + Quests.TO_GIVER) || step.equals(OFFERED.get(p.getUUID())) || refusal(p) != null) continue;
            OFFERED.put(p.getUUID(), step);
            var to = Quests.trackedPlace(p);
            String title = title(p);
            int blocks = (int) Math.round(flat(p.blockPosition(), to.pos()) / 50) * 50;
            p.sendSystemMessage(Component.literal(("your quest".equals(title) ? "Your quest leads" : title + " is") + " " + blocks
                            + " blocks away. Follow the arrow, or ").withStyle(ChatFormatting.AQUA)
                    .append(button()));
        }
    }
}
