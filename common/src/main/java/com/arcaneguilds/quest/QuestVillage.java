package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import com.arcaneguilds.core.launch.Welcome;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Where everybody with a quest lives (landmark {@code quest_village}), outside the city: the place people join stays
 * free of quests (Evan, Dec 23 2026). {@code /warp quests} goes to its gate.
 */
public final class QuestVillage {
    private QuestVillage() {}

    static final String LANDING = "quest_village";
    /** From its gate to its last house. */
    private static final int ACROSS = 125;

    public static boolean stands(MinecraftServer server) {
        return QuestPlaces.of(server).get(LANDING) != null;
    }

    /** True while a quest person stands in the village and this player isn't there. */
    public static boolean leadsTo(ServerPlayer p, String person) {
        var places = QuestPlaces.of(p.server);
        var gate = places.get(LANDING);
        var at = places.get(QuestPlaces.NPC + person);
        return gate != null && at != null && at.dimension() == gate.dimension() && at.pos().closerThan(gate.pos(), ACROSS)
                && !(p.level().dimension() == gate.dimension() && p.blockPosition().closerThan(gate.pos(), ACROSS));
    }

    public static MutableComponent button() {
        return Welcome.button(Component.literal("Go to the Quest Village"), "/warp quests")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /** Where {@code /warp} sets people down, or null while the place doesn't stand. */
    public static BlockPos landing(net.minecraft.server.MinecraftServer server) {
        var at = QuestPlaces.of(server).get(LANDING);
        return at == null ? null : at.pos();
    }

    /** Puts a player just inside the gate, looking down the lane. */
    public static void arrive(ServerPlayer p) {
        var at = QuestPlaces.of(p.server).get(LANDING);
        var level = at == null ? null : p.server.getLevel(at.dimension());
        if (level == null) return;
        p.teleportTo(level, at.pos().getX() + .5, at.pos().getY(), at.pos().getZ() + .5, 0, 0);
        p.resetFallDistance();
        p.sendSystemMessage(Component.literal("Welcome to the Quest Village. Everyone with a ! has a quest for you. ").withStyle(ChatFormatting.GOLD)
                .append(Welcome.button(Component.literal("Back to spawn"), "/spawn")));
    }
}
