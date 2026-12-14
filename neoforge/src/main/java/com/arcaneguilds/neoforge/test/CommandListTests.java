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
