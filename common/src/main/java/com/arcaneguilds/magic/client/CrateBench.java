package com.arcaneguilds.magic.client;

import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.crate.VoteRules;
import com.arcaneguilds.crate.VoteSites;
import com.arcaneguilds.crate.Votes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bench pictures of the crates: standing by day and night, opening beat by beat, and their page; {@code FC_BENCH_CRATES=1}. */
final class CrateBench {
    private CrateBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_CRATES"));

    /** What to do, then how many ticks later to take the picture (null name: none). */
    record Step(Runnable act, int ticks, String name) {}

    private static List<Step> steps;
    private static int at = -1, wait;
    private static BlockPos home;

    /** One client tick; true once every picture is taken. */
    static boolean tick(Minecraft mc, Path dir) {
        if (steps == null) {
            home = BlockPos.containing(LookBench.origin());
            steps = plan(mc);
        }
        if (at >= 0 && --wait > 0) return false;
        if (at >= 0 && steps.get(at).name != null) shoot(mc, dir, steps.get(at).name);
        if (++at >= steps.size()) return true;
        steps.get(at).act.run();
        wait = steps.get(at).ticks;
        return false;
    }

    private static BlockPos place(CrateKind kind) {
        return home.offset(kind.ordinal() * 3 - 8, 0, 6);
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        out.add(new Step(() -> {
            AutoBench.server(mc, "kill @e[type=armor_stand]");
            AutoBench.server(mc, "gamemode creative @a");
            for (var kind : CrateKind.values()) {
                var p = place(kind);
                AutoBench.server(mc, String.format(Locale.ROOT, "setblock %d %d %d arcaneguilds:crate_%s[facing=north]", p.getX(), p.getY(), p.getZ(), kind.id()));
                AutoBench.server(mc, "crate key " + mc.player.getGameProfile().getName() + " " + kind.id() + " 5");
            }
        }, 30, null));
        for (int scale : new int[] {2, 4}) {
            out.add(new Step(() -> {
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                mc.gui.getChat().clearMessages(true);
                vote(mc);
            }, 12, "vote-" + scale));
        }
        out.add(new Step(() -> {
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
            mc.gui.getChat().clearMessages(true);
        }, 5, null));
        out.add(new Step(() -> look(mc, .5, 1, -1.5, 0, 8), 40, "row-day"));
        out.add(new Step(() -> AutoBench.server(mc, "time set 18000"), 30, "row-night"));
        for (var kind : CrateKind.values()) {
            boolean night = kind.ordinal() % 2 == 1;
            out.add(new Step(() -> {
                AutoBench.server(mc, "time set " + (night ? 18000 : 6000));
                var p = place(kind);
                look(mc, p.getX() + .5 - home.getX() + (night ? .9 : -.9), 0, 2.6, night ? 15 : -15, 0);
            }, 25, kind.id() + "-0-idle"));
            out.add(new Step(() -> ClientPayloads.intent("crate", "open|" + kind.id() + "|" + place(kind).asLong()), 9, kind.id() + "-1-key"));
            out.add(new Step(() -> {}, 9, kind.id() + "-2-turn"));
            out.add(new Step(() -> {}, 20, kind.id() + "-3-reel"));
            out.add(new Step(() -> {}, 32, kind.id() + "-4-prize"));
            out.add(new Step(() -> {}, 40, null));
        }
        // three at once, from the best crate and from the one whose prizes never repeat
        for (var kind : List.of(CrateKind.LEGENDARY, CrateKind.COSMETIC)) {
            out.add(new Step(() -> {
                AutoBench.server(mc, "time set 18000");
                var p = place(kind);
                look(mc, p.getX() + .5 - home.getX(), .6, 2.2, 0, 0);
                AutoBench.server(mc, "crate key " + mc.player.getGameProfile().getName() + " " + kind.id() + " 5");
            }, 25, null));
            out.add(new Step(() -> ClientPayloads.intent("crate", "open|" + kind.id() + "|" + place(kind).asLong() + "|3"), 14, kind.id() + "-three-1-shake"));
            out.add(new Step(() -> {}, 26, kind.id() + "-three-2-reels"));
            out.add(new Step(() -> {}, 24, kind.id() + "-three-3-first"));
            out.add(new Step(() -> {}, 26, kind.id() + "-three-4-all"));
            out.add(new Step(() -> {}, 50, null));
        }
        // the same opening as somebody standing next to it sees it, then with reduced motion
        out.add(new Step(() -> other(CrateKind.COSMETIC), 48, "seen-by-another"));
        out.add(new Step(() -> {}, 60, null));
        out.add(new Step(() -> {
            LedgerEffects.setLow(true);
            ClientPayloads.intent("crate", "open|cosmetic|" + place(CrateKind.COSMETIC).asLong());
        }, 48, "reduced-motion"));
        out.add(new Step(() -> LedgerEffects.setLow(false), 60, null));
        int[][] sizes = {{1280, 720, 2}, {1280, 720, 3}, {1280, 720, 4}, {740, 480, 2}};
        for (int[] s : sizes) {
            boolean all = s[2] == 2 && s[0] == 1280;
            out.add(new Step(() -> {
                mc.getWindow().setWindowed(s[0], s[1]);
                mc.options.guiScale().set(s[2]);
                mc.resizeDisplay();
            }, 20, null));
            for (var kind : CrateKind.values()) {
                if (!all && kind != CrateKind.COSMETIC && kind != CrateKind.VOTE) continue;
                String name = "page-" + s[0] + "-" + s[2] + "-" + kind.id();
                out.add(new Step(() -> page(mc, kind), 12, name));
                if (all || kind == CrateKind.COSMETIC)
                    out.add(new Step(() -> mc.screen.mouseScrolled(0, 0, 0, -1), 1, null));
                if (kind == CrateKind.COSMETIC) {
                    out.add(new Step(() -> {
                        for (int i = 0; i < 30; i++) mc.screen.mouseScrolled(0, 0, 0, -1);
                    }, 4, name + "-end"));
                }
            }
        }
        return out;
    }

    /** The seventh day's vote with made-up sites, then what {@code /vote} says. */
    private static void vote(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var who = mc.player.getGameProfile();
        server.execute(() -> {
            var before = VoteSites.all();
            VoteSites.use(List.of(new VoteSites.Site("First Example Site", "https://example.com/vote", ""),
                    new VoteSites.Site("Second Example Site", "https://example.org/vote", "")));
            com.arcaneguilds.crate.CrateData.get(server).votes(who.getId(), new VoteRules.State(Votes.today() - 1, 6, 1, java.util.Set.of()));
            var console = server.createCommandSourceStack();
            server.getCommands().performPrefixedCommand(console, "crate vote " + who.getName() + " First Example Site");
            server.getCommands().performPrefixedCommand(server.getPlayerList().getPlayer(who.getId()).createCommandSourceStack(), "vote");
            VoteSites.use(before);
        });
    }

    private static void page(Minecraft mc, CrateKind kind) {
        var server = mc.getSingleplayerServer();
        var who = mc.player.getUUID();
        server.execute(() -> Crates.show(server.getPlayerList().getPlayer(who), kind, place(kind)));
    }

    private static void other(CrateKind kind) {
        var t = new CompoundTag();
        t.putString("crate", kind.id());
        t.putLong("pos", place(kind).asLong());
        CrateFx.receive(t);
    }

    private static void look(Minecraft mc, double dx, double dy, double dz, float yaw, float pitch) {
        AutoBench.server(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.0f %.0f", home.getX() + dx, home.getY() + dy, home.getZ() + dz, yaw, pitch));
        AutoBench.aim(yaw, pitch);
    }

    static void shoot(Minecraft mc, Path dir, String name) {
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(name + ".png").toFile());
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("[FairyCraft bench] could not save {}: {}", name, e.toString());
        }
    }
}
