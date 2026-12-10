package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step30Tests {
    @GameTest(template = "empty", batch = "step30")
    public static void balanceCommandsWriteTheServerCatalog(GameTestHelper helper) throws IOException {
        var server = helper.getLevel().getServer();
        var commands = server.getCommands();
        var source = server.createCommandSourceStack();
        var settings = MagicKits.balanceBands();
        var rows = BalanceReport.rows(MagicKits.catalog(), settings);
        helper.assertFalse(rows.isEmpty(), "The running server has moves to report");
        commands.performPrefixedCommand(source, "fc balance report");
        commands.performPrefixedCommand(source, "fc balance calibrate");
        var folder = server.getServerDirectory();
        helper.assertTrue(Files.readString(folder.resolve("balance-report.csv")).equals(BalanceReport.csv(rows)),
                "The CSV contains the running server's moves and bands");
        try (var json = Files.newBufferedReader(folder.resolve("balance.json"))) {
            var calibrated = BalanceBands.parse(JsonParser.parseReader(json).getAsJsonObject());
            helper.assertTrue(calibrated.equals(BalanceReport.calibrate(rows, settings)), "Calibration wrote the live medians");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "step30")
    public static void devModeRequiresPermissionAndTogglesThePlayer(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var commands = helper.getLevel().getServer().getCommands();
        var data = PlayerStore.INSTANCE.magic(player);
        var source = player.createCommandSourceStack().withSuppressedOutput();
        helper.assertFalse(data.devMode(), "Operator display defaults to off");
        commands.performPrefixedCommand(source.withPermission(0), "fc devmode");
        helper.assertFalse(data.devMode(), "Players without command permission cannot toggle it");
        commands.performPrefixedCommand(source.withPermission(2), "fc devmode");
        helper.assertTrue(data.devMode(), "A level-two command source can enable it");
        commands.performPrefixedCommand(source.withPermission(2), "fc devmode");
        helper.assertFalse(data.devMode(), "The second toggle disables it");
        helper.succeed();
    }
}
