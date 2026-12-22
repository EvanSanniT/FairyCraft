package com.arcaneguilds.core.platform;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Predicate;

/**
 * Permission nodes for FairyCraft's staff commands, so a permissions mod such as LuckPerms can grant them to a rank
 * without making those players operators. Every node defaults to operator level 2, as before: with no permissions
 * mod, or for a node nobody has set, nothing changes.
 *
 * <p>Nodes only add: operator level 2 still passes every check, so ops, the console, command blocks and functions
 * work as before. Each loader supplies how a node is checked (NeoForge: its permission API; Fabric: the
 * fabric-permissions-api that LuckPerms ships, when present).
 */
public interface Permissions {
    /** Operator level every node falls back to. */
    int DEFAULT_LEVEL = 2;

    /** True if this player has the node (or, with no permissions mod, the operator level). */
    boolean check(ServerPlayer player, String node, int opLevel);

    /** The loader's checker, found on first use (a holder, so loading it can't race the node lists below). */
    static Permissions get() {
        return Holder.INSTANCE;
    }

    final class Holder {
        private Holder() {}

        static final Permissions INSTANCE = ServiceLoader.load(Permissions.class, Permissions.class.getClassLoader())
                .findFirst()
                .orElse((player, node, level) -> player.hasPermissions(level));
    }

    // ---- the nodes ----

    String PREFIX = "arcaneguilds.command.";
    /** /ledger recover and /ledger reset. */
    String LEDGER_RECOVER = PREFIX + "ledger.recover", LEDGER_RESET = PREFIX + "ledger.reset";
    /** /fc and each of its subcommands, by name. */
    List<String> FC = List.of("rank", "xp", "prestige", "move", "scroll", "arsenal", "mastery", "loadout", "lost",
            "teacher", "magic", "devmode", "balance", "stats", "cosmetic", "top");

    /** /staff and its menu. */
    String STAFF = PREFIX + "staff";

    static String fc(String sub) {
        return PREFIX + "fc." + sub;
    }

    /** Every node, for loaders that must register them up front. */
    static List<String> all() {
        var out = new java.util.ArrayList<String>();
        out.add(LEDGER_RECOVER);
        out.add(LEDGER_RESET);
        out.add(STAFF);
        for (String s : FC) out.add(fc(s));
        return List.copyOf(out);
    }

    // ---- for command trees ----

    /**
     * A command requirement: operator level 2 passes as before (operators, the console, command blocks, functions);
     * below that, a player passes if they have the node.
     */
    static Predicate<CommandSourceStack> require(String node) {
        return source -> source.hasPermission(DEFAULT_LEVEL)
                || source.getPlayer() != null && get().check(source.getPlayer(), node, DEFAULT_LEVEL);
    }

    /** For a command's root: true if the source may use at least one of its subcommands. */
    static Predicate<CommandSourceStack> requireAny(List<String> nodes) {
        return source -> {
            if (source.hasPermission(DEFAULT_LEVEL)) return true;
            if (source.getPlayer() == null) return false;
            for (String node : nodes) if (get().check(source.getPlayer(), node, DEFAULT_LEVEL)) return true;
            return false;
        };
    }
}
