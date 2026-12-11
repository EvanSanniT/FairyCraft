package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.Permissions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.server.permission.PermissionAPI;

/** Staff commands use permission nodes (for LuckPerms) that default to operator level 2. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class PermissionTests {
    @GameTest(template = "empty", batch = "permissions")
    public static void nodesAreRegisteredAndDefaultToOperators(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var registered = PermissionAPI.getRegisteredNodes().stream().map(n -> n.getNodeName()).toList();
        for (String node : Permissions.all()) h.assertTrue(registered.contains(node), "registered: " + node);

        var p = MagicTrainingTests.survivalPlayer(h);
        var root = server.getCommands().getDispatcher().getRoot();
        var fc = root.getChild("fc");
        var recover = root.getChild("ledger").getChild("recover");
        h.assertFalse(Permissions.get().check(p, Permissions.fc("rank"), Permissions.DEFAULT_LEVEL), "a player without op lacks the node");
        h.assertFalse(fc.canUse(p.createCommandSourceStack()), "so /fc is hidden from them");
        h.assertFalse(recover.canUse(p.createCommandSourceStack()), "and /ledger recover");
        h.assertTrue(root.getChild("ledger").canUse(p.createCommandSourceStack()), "/ledger itself is for everyone");

        var staff = p.createCommandSourceStack().withPermission(Permissions.DEFAULT_LEVEL);
        h.assertTrue(fc.canUse(staff), "operator level 2 keeps /fc");
        h.assertTrue(fc.getChild("rank").canUse(staff), "and its subcommands");
        h.assertTrue(recover.canUse(staff), "and /ledger recover");
        h.assertTrue(fc.canUse(server.createCommandSourceStack()), "the console keeps /fc");
        h.succeed();
    }
}
