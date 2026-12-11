package com.arcaneguilds.fabric;

import com.arcaneguilds.core.platform.Permissions;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * FairyCraft's command nodes on Fabric. LuckPerms for Fabric ships the fabric-permissions-api; when it's installed
 * the nodes are asked there, otherwise (and for nodes nobody has set) operator level 2 decides, as before.
 * It's looked up at run time, so FairyCraft doesn't need it to start.
 */
public final class FabricPermissions implements Permissions {
    private static final MethodHandle CHECK = find();

    private static MethodHandle find() {
        try {
            Class<?> api = Class.forName("me.lucko.fabric.api.permissions.v0.Permissions");
            return MethodHandles.publicLookup().findStatic(api, "check",
                    MethodType.methodType(boolean.class, Entity.class, String.class, int.class));
        } catch (ReflectiveOperationException | LinkageError absent) {
            return null;
        }
    }

    @Override
    public boolean check(ServerPlayer player, String node, int opLevel) {
        if (CHECK == null) return player.hasPermissions(opLevel);
        try {
            return (boolean) CHECK.invokeExact((Entity) player, node, opLevel);
        } catch (Throwable t) {
            return player.hasPermissions(opLevel);
        }
    }
}
