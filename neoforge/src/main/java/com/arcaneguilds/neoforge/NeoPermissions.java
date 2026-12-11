package com.arcaneguilds.neoforge;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.Permissions;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * FairyCraft's command nodes on NeoForge's permission API, which LuckPerms (or any permission handler) answers.
 * Each node defaults to operator level 2, so without a permissions mod nothing changes.
 */
public final class NeoPermissions implements Permissions {
    static final Map<String, PermissionNode<Boolean>> NODES = new LinkedHashMap<>();

    static {
        String prefix = ArcaneGuilds.MODID + ".";
        for (String name : Permissions.all())
            NODES.put(name, new PermissionNode<>(ArcaneGuilds.MODID, name.substring(prefix.length()), PermissionTypes.BOOLEAN,
                    (player, uuid, context) -> player != null && player.hasPermissions(Permissions.DEFAULT_LEVEL)));
    }

    /** Hooked to {@link PermissionGatherEvent.Nodes}: tells the permission handler our nodes exist. */
    static void gather(PermissionGatherEvent.Nodes event) {
        event.addNodes(NODES.values().toArray(new PermissionNode<?>[0]));
    }

    @Override
    public boolean check(ServerPlayer player, String node, int opLevel) {
        var n = NODES.get(node);
        if (n == null) return player.hasPermissions(opLevel);
        try {
            return PermissionAPI.getPermission(player, n);
        } catch (RuntimeException notReady) {
            // The handler isn't set up (e.g. before the server has started): fall back to the operator level.
            return player.hasPermissions(opLevel);
        }
    }
}
