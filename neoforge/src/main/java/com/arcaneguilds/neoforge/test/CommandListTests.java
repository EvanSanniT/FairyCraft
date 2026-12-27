package com.arcaneguilds.neoforge.test;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The Edolas command list in docs/edolas/COMMANDS.md must name every command path the mod registers.
 * Writes the live tree to build/gametest/edolas-commands.txt and fails on any path the doc is missing.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CommandListTests {
    static final List<String> ROOTS = List.of("edolas", "warp", "spawn", "journey", "parkour", "rep", "wanted", "counterpart");

    /** Every root the mod registers on the server (the client-only settings under /fc are listed by hand). */
    static final List<String> MOD_ROOTS = List.of("guild", "ledger", "fc", "port", "spiritworld", "tartaros",
            "edolas", "warp", "spawn", "journey", "parkour", "rep", "wanted", "counterpart", "firsts", "bounty", "guide",
            "zone", "party", "duel", "dual", "duelevent", "duelround", "bet", "skybank", "quests", "trial", "top", "stats", "titles", "season", "cup",
            "request", "saints", "ah", "crate", "vote", "pet", "shop", "gems", "home", "sethome", "delhome", "guildhall", "staff", "report");

    /** The whole mod's list, docs/COMMANDS.md, names every server command path too. */
    @GameTest(template = "empty", batch = "commands", timeoutTicks = 40)
    public static void fullCommandListIsComplete(GameTestHelper h) throws Exception {
        var server = h.getLevel().getServer();
        var dispatcher = server.getCommands().getDispatcher();
        var source = server.createCommandSourceStack();
        List<String> paths = new ArrayList<>();
        for (String root : MOD_ROOTS) {
            var node = dispatcher.getRoot().getChild(root);
            h.assertTrue(node != null, "/" + root + " is registered");
            if (node.getCommand() != null) paths.add("/" + root);
            for (String u : dispatcher.getAllUsage(node, source, false))
                if (!u.isBlank()) paths.add("/" + root + " " + u.trim());
        }
        Path out = Path.of("build/gametest/all-commands.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, paths);
        Path doc = null;
        for (Path dir = Path.of("").toAbsolutePath(); dir != null && doc == null; dir = dir.getParent())
            if (Files.exists(dir.resolve("docs/COMMANDS.md"))) doc = dir.resolve("docs/COMMANDS.md");
        h.assertTrue(doc != null, "docs/COMMANDS.md exists");
        String text = Files.readString(doc);
        List<String> missing = paths.stream().filter(p -> !text.contains("`" + p + "`")).toList();
        h.assertTrue(missing.isEmpty(), missing.size() + " command paths missing from docs/COMMANDS.md, e.g. " + missing.stream().limit(5).toList());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "commands", timeoutTicks = 40)
    public static void commandListIsComplete(GameTestHelper h) throws Exception {
        var server = h.getLevel().getServer();
        var dispatcher = server.getCommands().getDispatcher();
        var source = server.createCommandSourceStack();
        List<String> paths = new ArrayList<>();
        for (String root : ROOTS) {
            var node = dispatcher.getRoot().getChild(root);
            h.assertTrue(node != null, "/" + root + " is registered");
            if (node.getCommand() != null) paths.add("/" + root);
            for (String u : dispatcher.getAllUsage(node, source, false))
                if (!u.isBlank()) paths.add("/" + root + " " + u.trim());
        }
        Path out = Path.of("build/gametest/edolas-commands.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, paths);
        Path doc = null;
        for (Path dir = Path.of("").toAbsolutePath(); dir != null && doc == null; dir = dir.getParent())
            if (Files.exists(dir.resolve("docs/edolas/COMMANDS.md"))) doc = dir.resolve("docs/edolas/COMMANDS.md");
        h.assertTrue(doc != null, "docs/edolas/COMMANDS.md exists (looked from " + Path.of("").toAbsolutePath() + ")");
        String text = Files.readString(doc);
        List<String> missing = paths.stream().filter(p -> !text.contains("`" + p + "`")).toList();
        h.assertTrue(missing.isEmpty(), missing.size() + " command paths missing from COMMANDS.md, e.g. " + missing.stream().limit(5).toList());
        h.succeed();
    }
}
