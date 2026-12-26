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
 * The magic four-wheeler ({@code /drive}): a free lift to where the tracked quest leads. It stops wherever quests happen
 * (the Quest Village, every landmark), so nobody has to walk two thousand blocks for the first job of the story, while
 * the wild between the landmarks still has to be crossed on foot. Chat offers it once for each step that is far away.
 */
public final class Rides {
    private Rides() {}

    /** Nearer than this it isn't worth getting in. */
    static final int FAR = 160;
    /** How near a quest spot counts as a stop. */
    private static final int STOP = 72;

    public static final String NO_QUEST = "Track a quest first: the ride goes where it leads.";
    public static final String NO_PLACE = "This step can happen anywhere, so there's nowhere to ride to.";
    public static final String OTHER_WORLD = "Your quest leads to another world. The ride only crosses Earth Land.";
    public static final String NEAR = "It's close by. Follow the arrow.";
    public static final String NO_STOP = "The ride stops at the Quest Village and at quest landmarks. /warp quests takes you to one.";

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
        return atStop(p) ? null : NO_STOP;
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    private static boolean atStop(ServerPlayer p) {
        if (WildLands.standing(p.serverLevel(), p.blockPosition()) != null) return true;
        for (var place : QuestPlaces.of(p.server).all().values())
            if (place.dimension() == p.level().dimension() && flat(place.pos(), p.blockPosition()) < STOP) return true;
        return false;
    }

    /** The name of what the tracked quest leads to: the landmark round it, or "your quest". */
    public static String title(ServerPlayer p) {
        String id = Quests.trackedSpot(p);
        return id == null ? "your quest" : titles(p.server).getOrDefault(id, "your quest");
    }

    private static Map<String, String> titles(MinecraftServer server) {
        var known = titles;
        if (known != null) return known;
        var out = new HashMap<String, String>();
        try {
            for (var site : QuestSite.sites(QuestSite.json(server.getResourceManager(), "sites")).values())
                for (String spot : site.spots()) if (!spot.contains(QuestPlaces.COPY)) out.put(spot, site.title());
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

    /** Once a second: offers the ride to a mage at a stop whose next step is far away, once a step. */
    static void tick(MinecraftServer server) {
        OFFERED.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (var p : server.getPlayerList().getPlayers()) {
            String step = Quests.trackedStep(p);
            if (step == null || step.equals(OFFERED.get(p.getUUID())) || refusal(p) != null) continue;
            OFFERED.put(p.getUUID(), step);
            var to = Quests.trackedPlace(p);
            String title = title(p);
            int blocks = (int) Math.round(flat(p.blockPosition(), to.pos()) / 50) * 50;
            p.sendSystemMessage(Component.literal(("your quest".equals(title) ? "Your quest leads" : title + " is") + " " + blocks
                            + " blocks away. Follow the arrow, or ").withStyle(ChatFormatting.AQUA)
                    .append(Welcome.button(Component.literal("Take the magic four-wheeler"), "/drive").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        }
    }
}
