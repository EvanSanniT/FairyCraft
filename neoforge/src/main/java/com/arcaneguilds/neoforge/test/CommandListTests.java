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
    static final List<String> ROOTS = List.of("edolas", "warp", "spawn", "journey", "parkour", "counterpart");

    /** Every root the mod registers on the server (the client-only settings under /fc are listed by hand). */
    static final List<String> MOD_ROOTS = List.of("guild", "ledger", "fc", "port", "spiritworld", "tartaros",
            "edolas", "warp", "spawn", "journey", "parkour", "counterpart", "firsts", "bounty", "guide",
            "zone", "party", "duel", "duelevent", "duelround", "bet", "skybank", "quests", "trial", "top", "stats", "titles", "season", "cup",
            "request", "saints", "ah", "crate", "vote", "pet", "shop", "gems", "home", "sethome", "delhome", "guildhall", "staff", "report", "discoveries", "atlas", "bestiary", "civic", "bike");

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

    /** Commands taken away on Dec 26 2026 stay gone, and nothing in the game still tells players to type them. */
    @GameTest(template = "empty", batch = "commands", timeoutTicks = 100)
    public static void oldCommandsAreGoneAndNotRecommended(GameTestHelper h) throws Exception {
        var root = h.getLevel().getServer().getCommands().getDispatcher().getRoot();
        for (String gone : List.of("dual", "create", "invite", "join", "leave", "rep", "wanted", "exceed"))
            h.assertTrue(root.getChild(gone) == null, "/" + gone + " is gone");
        var old = java.util.regex.Pattern.compile("(?<![\\w/>])/(dual|create|invite|join|leave|rep|wanted|party list|warp earthland|parkour quit"
                + "|edolas parkour top|edolas city where|pet names|exceed name|guild admin mark|tartaros (run(?! end)|leave|seals(?! <)))(?![\\w-])");
        Path repo = null;
        for (Path dir = Path.of("").toAbsolutePath(); dir != null && repo == null; dir = dir.getParent())
            if (Files.exists(dir.resolve("docs/COMMANDS.md"))) repo = dir;
        h.assertTrue(repo != null, "the repository is found");
        List<String> found = new ArrayList<>();
        for (String part : List.of("common/src/main", "fabric/src/main", "docs/COMMANDS.md", "docs/PLAYER-GUIDE.md", "docs/edolas/COMMANDS.md", "server/README.md"))
            try (var files = Files.walk(repo.resolve(part))) {
                for (Path f : files.filter(Files::isRegularFile).filter(f -> f.toString().matches(".*\\.(java|json|md)")).toList()) {
                    var m = old.matcher(Files.readString(f));
                    while (m.find()) found.add(f.getFileName() + ": " + m.group());
                }
            }
        h.assertTrue(found.isEmpty(), "old commands still written: " + found);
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
