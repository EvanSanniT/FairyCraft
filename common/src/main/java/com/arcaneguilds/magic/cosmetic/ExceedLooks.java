package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Exceeds;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Keeps each player's {@link ExceedLook}, one for each Exceed, so changing magic and back loses nothing. */
public final class ExceedLooks {
    private ExceedLooks() {}

    private static final Logger LOG = LoggerFactory.getLogger("FairyCraft/ExceedLooks");
    private static final String SAVE_KEY = "arcaneguilds.exceeds", NO_NAME = "no_name";

    private static CompoundTag saved(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY);
    }

    public static ExceedLook of(ServerPlayer p, Exceeds.ExceedDef exceed) {
        return exceed == null ? ExceedLook.DEFAULT : ExceedLook.fromTag(saved(p).getCompound(exceed.slug()));
    }

    /** What the player's Exceed is called: the name they gave it, or its own. */
    public static String name(ServerPlayer p, Exceeds.ExceedDef exceed) {
        return of(p, exceed).nameOr(exceed.name());
    }

    private static void save(ServerPlayer p, String key, CompoundTag look) {
        CompoundTag all = saved(p).copy();
        all.put(key, look);
        PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, all);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
    }

    /** One change from the My Look page. */
    public static boolean set(ServerPlayer p, String wish) {
        var d = PlayerStore.INSTANCE.magic(p);
        var exceed = Exceeds.forSchool(d.schoolId());
        if (exceed == null) return false;
        ExceedLook before = of(p, exceed), after = before.wish(wish, d.prestige());
        if (after == null || after.equals(before)) return false;
        after = after.showing(wish, java.util.Set.of("carla", "pantherlily", "lector").contains(exceed.slug()));
        if (!after.name().equals(before.name())) {
            if (!after.name().isEmpty() && saved(p).getBoolean(NO_NAME)) {
                p.displayClientMessage(Component.literal("Staff turned off names for your Exstallian."), false);
                return false;
            }
            LOG.info("{} named their Exstallian {}", p.getScoreboardName(), after.nameOr(exceed.name()));
        }
        save(p, exceed.slug(), after.toTag());
        return true;
    }

    public static void writeState(ServerPlayer p, Exceeds.ExceedDef exceed, CompoundTag out) {
        if (exceed != null) out.put("exceed_look", of(p, exceed).toTag());
    }

    /** Staff take away every name a player gave; {@code block} also stops new ones. */
    static void moderate(ServerPlayer p, boolean block) {
        CompoundTag all = saved(p).copy();
        for (var e : Exceeds.ALL) if (all.contains(e.slug())) all.getCompound(e.slug()).remove("name");
        all.putBoolean(NO_NAME, block);
        PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, all);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
    }

    /** {@code /staff names exceed}. */
    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> staffNames() {
        return Commands.literal("exceed").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.literal("clear").executes(c -> admin(c.getSource(), EntityArgument.getPlayer(c, "player"), "clear")))
                        .then(Commands.literal("block").executes(c -> admin(c.getSource(), EntityArgument.getPlayer(c, "player"), "block")))
                        .then(Commands.literal("allow").executes(c -> admin(c.getSource(), EntityArgument.getPlayer(c, "player"), "allow"))));
    }

    private static int admin(CommandSourceStack src, ServerPlayer p, String how) {
        String who = p.getScoreboardName();
        if (how.equals("allow")) {
            CompoundTag all = saved(p).copy();
            all.remove(NO_NAME);
            PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, all);
        } else moderate(p, how.equals("block"));
        LOG.info("Exstallian name {} for {} by {}", how, who, src.getTextName());
        src.sendSuccess(() -> Component.literal(switch (how) {
            case "allow" -> who + " may name their Exstallian again.";
            case "block" -> "Removed the names " + who + " gave their Exstallians. They can't give new ones.";
            default -> "Removed the names " + who + " gave their Exstallians.";
        }), true);
        return 1;
    }
}
